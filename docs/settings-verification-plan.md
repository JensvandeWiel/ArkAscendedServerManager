# Settings verification plan (ASA)

Status: draft plan; no implementation yet.
Goal: prove that each option exposed by AASM is not only written correctly, but is
**read by the ARK server** and **actually used by the server/game logic**.

Key inputs for the reverse-engineering work:

- The ASA server build can ship with a **PDB** (`ArkAscendedServer.pdb` / matching
  symbol file). Use symbols first, not pattern scanning.
- **AsaApi source** (`https://github.com/ArkServerApi/AsaApi`) is open source and
  shows the plugin ABI, loader behavior, hook helpers, UE reflection/API classes,
  command/RCON hooks and plugin examples. Treat it as the primary reference for the
  probe plugin before reverse engineering plugin mechanics ourselves.

This expands the L5 real-server acceptance section in
`docs/server-configuration-parity-plan.md` (§8.6).

## Progress

- **Phase 0 (classification/report contract):** done in Kotlin. Reflection over the real
  `@IniProperty` / `@ArgOption` / `@Unsure` models in `core/src/main/kotlin/verification/`
  generates `docs/settings-verification-matrix.csv` and `.md` via
  `./gradlew :core:generateVerificationMatrix` (293 options: 207 server-effective,
  61 launch-only, 17 client-only, 8 external-service, 0 loaded-only). Kotlin tests assert
  the classification and that the committed matrix is in sync.
- **Phase 1 (probe plugin spike):** live-tested on a disposable server (`ARK Version 102.5`,
  AsaApi `2.11`). `tools/verification/probe-plugin/` is a standalone Gradle project
  (`./gradlew -p tools\verification\probe-plugin build`) that builds
  `AasmVerificationProbe.dll` with MSVC. The plugin loaded through `AsaApiLoader`, wrote
  `plugin_init`, `server_ready`, `reflection_dump` and `probe_dump` JSONL events, and
  answered `aasm.probe <nonce> ping|dump|reflect|invoke` over RCON. A mutation pass changed
  `Game.ini` / `GameUserSettings.ini` values (`BabyMatureSpeedMultiplier=3.5`,
  `EggHatchSpeedMultiplier=2.25`, `MatingIntervalMultiplier=0.5`,
  `DestroyTamesOverLevelClamp=450`, `OverrideOfficialDifficulty=5.0`, and per-level array
  entries), restarted, and observed the exact loaded values plus `DifficultyValue=5.0`
  and `game_state.EggHatchSpeedMultiplier=2.25`. Test server config was restored and the
  plugin was removed afterwards. Command-line passwords are redacted in probe output
  (`***`) before writing/returning snapshots. Observed follow-up: `DoExit` saved the world
  but the server process did not exit within 20 seconds; the test runner must handle
  graceful-stop timeout with a forced cleanup path.
- **Generic verification architecture (no per-option probe code):**
  - `ProbePlugin.cpp` reflects every scalar `UCLASS` UPROPERTY generically through
    `PropertyLinkField` / `ExportText_Direct` / raw field reads (including array
    dimensions and `FBoolProperty` layout). It also reads **native C++ fields** that are
    not UPROPERTYs: `:generateNativeFieldManifest` (in the probe-plugin Gradle build)
    parses all simple fields from the AsaApi `API/ARK/AShooterGameMode.h`,
    `AShooterGameState.h`, `UShooterGameUserSettings.h` and `UPrimalGameSettingsData.h`
    headers into a generated `AasmNativeFields.inc`; at runtime the plugin resolves
    offsets from AsaApi's `cached_offsets.cache`. The latest live reflection dump has **1,749 properties**
    across the three classes (game mode 897 incl. 203 native-only, game state 524 incl.
    23 native-only, user settings 328 incl. 8 native-only). Sensitive-looking names are
    masked and string native fields are not dumped.
  - Hooks are data-driven too: `AASM_VERIFY_PROBE_HOOKS` points to a JSON array of hook
    descriptors (`id`, `symbol`, `signature`, `options`, `capture_fields`,
    `max_events`). The plugin has only generic detour adapters for the signatures
    `object`, `object_float`, `object_int` and `object_bool`; hook events capture
    `fields` by reflection and resolve `options` from the config objects. The previous
    option-specific baby hook/probe code was removed; `tools/verification/hooks/default.json`
    describes the baby maturation hook as data. A live sanity invocation produced
    before/after hook events with `BabyMatureSpeedMultiplier`, `EggHatchSpeedMultiplier`,
    `BabyAgeSpeed`, `ExtraBabyAgeSpeedMultiplier` and `bIsBaby=true`.
  - `SettingsProbeClient` wraps `ArkRconClient` for `ping`/`dump`/`reflect`/`invoke`
    (`./gradlew :core:probeCommand`). `reflect [ClassName ...]` can also resolve and
    reflect instances of arbitrary classes via `Globals::GetObjectsOfClass` (used to inspect
    `UPrimalGameSettingsData`; its live instance held defaults/zeros, so it is not used for
    V1 values). `SettingsProbeRunner` reads the server's `GameUserSettings.ini` /
    `Game.ini`, requests a dump and compares mapped values
    (`./gradlew :core:probeVerify -PserverDir=<install>`); `ProbeSnapshotVerifier`
    performs the runtime-property comparison automatically for every scalar modelled
    option present in the snapshot. Latest live runtime-property run:
    **126/126 checks passing**, including `PerPlatformMaxStructuresMultiplier=1.0` from
    the native `AShooterGameMode` field (the `AShooterGameState` mirror remained `0.0`,
    showing why generic UPROPERTY-only reflection was not sufficient).
  - **Launch-line verification:** `LaunchArgumentVerifier` reflects every `@ArgOption`
    field on `Administration` and `Options` and compares the serialized expected launch
    arguments with the actual process command line captured by the probe; it also verifies
    the `-mods` mirror against `GameUserSettings.ini` `ActiveMods`. Secret-bearing fields
    are verified presence-only and masked (`***`) in reports. Latest live run:
    **189/189 total probe checks passing** (126 runtime properties + 62 launch arguments +
    `ActiveMods`).
  - **Discovery:** `./gradlew :core:discoveryReport -PreflectionFile=<probe.jsonl>` diffs a
    live `reflection_dump` against the verification matrix and `ArkServerOptions.csv`,
    writing `docs/settings-runtime-discovery.md/.csv` (runtime-only new/unmodeled
    candidates, modelled options without a direct runtime property) and
    `docs/settings-usecases.csv` (all modelled + wiki options with runtime fields and wiki
    use-case text). Latest live report from ARK 102.5: 1,749 reflected properties,
    469 matched model/wiki properties, 1,060 runtime-only scalar candidates (review list
    including engine/internal state), 7 server-effective modelled options without a
    direct matching property (`ActiveMapMod`, `ActiveMods`,
    `DestroyTamesOverTheSoftTameLimit`, `DifficultyOffset`, `MultiHome`,
    `NoTributeDownloads`, `OverrideStructurePlatformPrevention` - may map indirectly,
    live on another object, be CLI/session-only, or indicate removal; `ActiveMods` is
    additionally verified through the launch-line `-mods` mirror), and 263 ASA/Unknown
    wiki options not modelled.
- **RCON size handling:** the expanded dump exceeded the 4096-byte Source RCON packet
  budget. The plugin writes the full snapshot/reflection to the JSONL artifact and
  returns `snapshot_file` + `snapshot_event` in the RCON reply (inline `snapshot` only
  when <=3000 bytes); `SettingsProbeClient` reads the latest matching JSONL event
  transparently. The probe is inert unless `AASM_VERIFY_PROBE_NONCE` is set.
- **Phase 3 prioritization (all systems):** `:core:generatePhase3Backlog` generates
  `docs/settings-verification-phase3-backlog.csv/.md` from the matrix, prioritizing 68
  `inASA=Unknown` options (59 server-effective, 8 launch-only, 1 external-service) and
  4 `@Unsure` known-status assumptions first, then 144 known server-effective, 48
  launch-only, 7 external-service, 17 client-only and 5 app-only options across 12 system
  families. The roadmap explicitly treats breeding/baby maturation as one representative
  family, not the focus.
- **Phase 3 P0 triage (`:core:generatePhase3Triage`):** `docs/settings-verification-p0-triage.csv/.md`
  cross-checks the 68 P0 unknown options against the latest live reflection discovery
  snapshot (ARK 102.5). **58** unknown server-effective options already have a direct
  loaded runtime property (V1-loaded evidence; next is V2 consumption + V3 behavior
  evidence across their families). **10** have no direct runtime property: 8 launch-only
  flags (verify engine acceptance/use), 1 external-service URL (`CustomDynamicConfigUrl`;
  mock HTTP service), and `MultiHome` (SessionSettings server-effective option with no
  direct scalar property ? confirm launch/session mapping or removal).
- **Phase 3 multi-family V2 hook wave 1/2:** `tools/verification/hooks/phase3.json`
  carries 33 generic hook descriptors spanning 10 of 11 system families (the remaining
  family, external services/URLs, uses a local mock HTTP service rather than a hook).
  Live ARK 102.5 run: 29/33 hooks observed, resolving **52 runtime options** with V2 hook
  evidence (across breeding/imprinting, taming/food/torpor, dino stats/combat, player
  stats/combat, structures/decay, items/spoiling, world/time, tribes/PvP, progression/XP,
  and server/admin/logging); 4 read-only hooks use `max_events: 0` so RCON return probes
  stay quiet. Probe supports generic `class:<ClassName>` object specs, ignores hooks until
  server Ready (avoids early-load crashes/budget use), and resolves native capture fields.
  Live evidence is reduced by `:core:extractPhase3Evidence` into
  `tools/verification/evidence/ark-102.5-phase3-hooks.json` and published as
  `docs/settings-verification-phase3-evidence.csv/.md` by `:core:generatePhase3Evidence`.
- **Phase 3 V3 probe harness + closures (gate still blocked):**
  - Probe RCON now supports generic `get`/`set` scalar field access (with `field_set` events
    and refusal on sensitive names) and return-value hook signatures
    (`object_return_float`, `object_object_return_float`, `object_int_return_float`,
    `object_object_return_int`, `object_return_int`, `object_float_pointer`, `object_double`,
    `object_class_return_float`, `object_fname_return_float`) and V3 probes can
    observe an engine field after invoking a void setter (`observe_object`/`observe_field`)
    so engine getters/setters can expose actual computed values to V3 checks. Unsafe native methods discovered during live testing
    (status-component stat recalc/mutagen apply, food-rate read hook) were removed rather
    than masked.
  - Added `tools/verification/v3/probes.json` and `:core:runPhase3V3Probes`. Live ARK 102.5
    controlled mutation -> engine value probes: **18 V3 passes**:
    `DayCycleSpeedScale` (GetDayCycleSpeed 0.77 -> 1.54 at 2x),
    `DayTimeSpeedScale` (GetDayCycleSpeed 0.77 -> 1.54 at 2x),
    `DinoDamageMultiplier` (GetDinoDamageMultiplier 1.0 -> 2.0 at 2x),
    `TamedDinoDamageMultiplier` (tamed TargetingTeam + GetDinoDamageMultiplier 1.0 -> 2.0 at 2x),
    `BabyCuddleIntervalMultiplier` (GetBabyCuddleInterval 28800 -> 57600 at 2x),
    `BabyImprintAmountMultiplier` (GetImprintingQualityIncreasePerImprint 0.333 -> 0.667 at 2x),
    `EggHatchSpeedMultiplier` (GetGestationTimeRemaining ratio 0.5 at 2x), and
    `PvEStructureDecayPeriodMultiplier` (GetStructureDemolishTime 345600 -> 691200 at 2x), and
    `ItemStackSizeMultiplier` (GetMaxItemQuantity 100 -> 200 at 2x), and
    `MatingIntervalMultiplier` (UpdateNextAllowedMatingTime observed random-interval range scaled
    at 10x; computed ratio > 3x threshold, exact ratio random), and
    `NightTimeSpeedScale` (day-cycle clock fixture forced night; GetDayCycleSpeed 1.0 -> 2.0
    at 2x), `DinoClassDamageMultipliers`, `TamedDinoClassDamageMultipliers`,
    `DinoClassResistanceMultipliers`, `TamedDinoClassResistanceMultipliers` (matching class
    array entry, live actor class resolved via generic `{{class:<spec>}}` placeholder;
    GetDinoDamage/ResistanceMultiplier 1.0 -> 2.0) and
    `HarvestResourceItemAmountClassMultipliers` (class-argument getter 1.0 -> 2.0), and
    `DinoSpawnWeightMultipliers` (FName-argument GetExtraDinoSpawnWeight with live
    `DinoNameTag` placeholder 1.0 -> 2.0), and `OverrideEngramEntries`
    (`UPrimalEngramEntry.GetRequiredLevel` 48 -> 99 with a controlled index override),
    all restored. Generic `fixture_mutations` apply pre-baseline fixture changes (such as
    day-cycle length or tamed `TargetingTeam`) and restore them after each probe; raw
    `ArrayProperty` text round-trips through `get`/`set` for array options.
  - Added structured closure artifacts `tools/verification/evidence/phase3-closures.json`,
    `docs/verification/client-checklist.md` and `docs/verification/external-service-checklist.md`:
    17 client-only, 8 external-service and 9 app-only options are documented as non-server
    V3 rows instead of being falsely marked effective.
  - The evidence ledger now reads V3 probes and closures and computes a fail-closed
    `Phase 3 gate` line. Current honest status: **BLOCKED** ? 241 P0/P1 blockers (145 V3
    planned, 38 behavior-probe-required after V2 hooks, 56 launch behavior probes, plus open
    findings). V3 verified families: 6/11 (18 options). This is not marked complete until P0/P1 options
    are probed or validly closed.
- **Phase 2/3 behavior start (first V2 hook + V3 attempt):** `APrimalDinoCharacter.ServerUpdateBabyAge(float)`
  is hooked by name through the generic hook manifest (hook install reported in
  `plugin_init`). Live run on ARK 102.5 found `25655` dino actors with `2741` babies;
  hook events confirm the baby path calls `ServerUpdateBabyAge` and expose the resolved
  `BabyMatureSpeedMultiplier` (`1.0`), `ExtraBabyAgeSpeedMultiplier` (`4.4`),
  `BabyAgeSpeed` (`3e-6`) and `is_baby=true` - V2 evidence for
  `BabyMatureSpeedMultiplier` being present on the consumption path. Open V3 finding:
  the probe's direct `ServerUpdateBabyAge(0)` call updated `LastUpdatedBabyAgeAtTime` and
  wrote back the expected-field state but did **not** change `BabyAge` (`delta=0.0` vs
  expected `~5.99e-5`). Restored all modified baby fields after the run. Further native
  analysis (check the virtual/consumer calls inside the function and whether stasis gates
  age advancement) is needed before claiming V3 behavior verification.
- **Semantics finding (open):** with `MaxPersonalTamedDinos=0` ("disables limit" per wiki)
  the engine field `AShooterGameMode.MaxPersonalTamedDinos` is `250`. Direct comparison of
  the 0 value is excluded pending a dedicated V2/V3 semantics probe; non-zero values remain
  checked.
- Tests cover the RCON command protocol, file-backed snapshot fallback, INI/snapshot
  comparison, mismatch reporting, the runner, and the runtime discovery analysis/matching
  rules. The Python verification scripts were removed; all verification tooling and tests
  are Kotlin/Gradle now.
- **AsaApi finding (reduces RE scope):** AsaApi 2.11 already ships generated typed field
  accessors for `AShooterGameMode` / `AShooterGameState` (including the breeding/difficulty/
  tame-limit fields and per-level multiplier arrays) and exposes the PDB-derived field
  offsets in `cached_offsets.cache`. V1 "loaded" checks can read both UPROPERTY and native
  fields generically; PDB/native RE is focused on consumption hooks (`V2`) and behavior
  probes (`V3`) not already exposed by AsaApi.

---

## 1. What we are trying to distinguish

A setting can fail at four different points. The test system must report them separately.

| Level | Meaning | Evidence |
|---|---|---|
| **V0 Written** | AASM serialized the expected key/argument into the fixture | existing unit/golden tests |
| **V1 Loaded** | The running ARK process parsed the setting and holds the resolved value | runtime introspection / parsed config |
| **V2 Consumed** | The game code path that uses the setting read the value | hook/call-site evidence or code-level proof |
| **V3 Effective** | Observable game behavior matches the configured value | controlled in-game probe |

Examples:

- `BabyMatureSpeedMultiplier=10` in `Game.ini`: V1 means the loaded config has `10`;
  V2 means the maturation code reads that field; V3 means a baby matures ~10x faster.
- A client-side visual option (crosshair, HUD, third-person): it can be V1 on a dedicated
  server, but V3 requires a real client. It must be marked `client-only`, not "verified".
- URL/webhook/ban-list options are `external-service`: verify request/log evidence, not
  gameplay behavior.
- Some `inASA=Unknown` options may only reach V1 (or fail to load). That is a useful result.

Never collapse these into one "works" boolean. The audit/UI can later show
`implemented = yes` and `verified = loaded / effective / client-only / failed`.

---

## 2. Architecture

Two complementary layers:

### 2.1 Test probe plugin (AsaApi, preferred for deep verification)

A small C++ AsaApi plugin, compiled only for test/QA builds:

- Loaded only when explicitly enabled by a test flag/runner; never installed by default.
- Exposes a loopback-only control channel (named pipe or localhost HTTP bound to
  `127.0.0.1`, authenticated with a per-run nonce) and writes a structured JSONL/JSON
  report into the server log directory.
- Capabilities:
  1. Read the actual process command line (`FCommandLine`/Win32) and report it.
  2. Query resolved runtime config/engine objects after config load and after world load.
  3. Register lightweight hooks on identified config-access/gameplay functions to record
     "value read + call site hit" evidence (V2).
  4. Run controlled probe actions: spawn a test dino, read stats, advance/simulate time,
     invoke engine console commands / `UWorld::Exec` / UFunction calls, force save,
     reload dynamic config, query actors/settings.
  5. Emit a machine-readable result per option/test case: expected, observed, level,
     evidence, ASA build, timestamps.
- Must not change normal gameplay values or behavior. Hooks are observation-only unless
  a probe explicitly needs an action; all actions are opt-in and logged.
- Use the AsaApi source/API wherever possible: plugin loading, hook registration,
  UObject/property iteration, UFunction calls, console/RCON commands, chat commands and
  lifecycle callbacks. Do not reimplement those mechanisms; only add native hooks for
  things AsaApi does not expose. Review AsaApi's existing hooks/examples for the exact
  classes and callbacks available on the target ASA version.
- Version-pinned offsets/signatures: if the ASA build does not match, fail closed with a
  clear "unsupported ASA build" result instead of guessing.

### 2.2 Overseer test runner (orchestration)

Extend `overseer` (or add a companion harness invoked by it) to act as the test runner
around a disposable server install:

- Accept a test fixture (generated from AASM's real models) and a test-plan file.
- Ensure the probe plugin is present for the run; start the server through the existing
  Overseer -> `AsaApiLoader.exe` path.
- Wait for probe handshake/readiness, execute grouped test cases, collect artifacts,
  stop the server gracefully (`DoExit` via RCON), and enforce timeouts.
- Capture `ark_server.log`/`overseer.log`, parse for `LogConfig`, `Failed to parse`,
  `Warning: Invalid`, startup exceptions, crash dirs, and probe results.
- Never point at a real user profile. Snapshot/restore `ShooterGame/Saved` on the
  disposable VM; use a dedicated test server install.

Why not implement everything in Overseer only? Overseer is the process wrapper; it can
read logs/RCON but cannot inspect in-game objects or prove a call site consumed a value
without injecting into the game process. Conversely, the plugin needs a runner to
generate configs, start/stop, and aggregate results. The two-layer split keeps the
plugin minimal and the orchestration reusable for local runs and CI.

A black-box-only mode (no plugin, no hooks) is still useful as a first pass: boot with
a fixture, check logs/INI acceptance, and run RCON-observable probes. It cannot give
V2 evidence.

### 2.3 Fixture generator and report

- Generate fixtures directly from the Kotlin models (`GameUserSettings`, `Game`,
  `Settings`) and the option registry so tests cannot drift from the app.
- A test-case registry maps each option to:
  - fixture value(s), verification level target, probe kind, runtime symbol/hook,
    expected result, category (`server-effective`, `loaded-only`, `client-only`,
    `external-service`, `launch-only`).
  - The registry is separate from `ArkServerOptions.csv` (generated). A verification
    report is written alongside `docs/option-audit.*` or generated per run.
- One command produces a Markdown/JSON report and exits non-zero on unexpected results.
  Runs are recorded with ASA build, AsaApi version, plugin version, fixture hash.

---

## 3. Reverse-engineering workstream

RE is required to find where ASA parses/stores each option and which code paths read it.
Use REA/binary analysis plus live probing on a disposable server.

### 3.1 Questions to answer

1. Which objects/singletons hold parsed `GameUserSettings.ini` and `Game.ini` values,
   and when are they populated (config load, world init, map load)?
2. Which engine/ShooterGame functions read each option? Identify accessors and call
   sites; record signatures/offsets per ASA build.
3. How are launch arguments parsed and stored (engine command line vs game-specific)?
4. Which options are copied into dynamic config / live tuning, and what is the reload
   path?
5. What are the actual defaults, units, clamping/validation rules, and struct/table
   parsing layouts for ambiguous (`inASA=Unknown`) options?

### 3.2 Method (PDB-first, AsaApi-source-assisted)

1. **Load the matching PDB first.** Match the PDB to the exact `ArkAscendedServer.exe`
   (GUID/age/hash). Begin with named symbols for config loaders, ShooterGame/Primal
   classes, config accessors, stat/multiplier calculations and world/game-mode
   functions. Use REA/IDA/Ghidra symbol imports rather than manual signature hunting.
   Record the server build + PDB identity with every symbol/offset used.
2. **Consult the AsaApi source second.** Check `AsaApi` for already-reversed classes,
   hook declarations, offsets/signatures, UE reflection helpers and plugin examples.
   Prefer existing AsaApi hooks/UObject access; only go to direct native hooks where
   AsaApi has no suitable API. Check whether config objects, RCON commands or world
   callbacks are already exposed.
3. **Confirm at runtime.** Locate config load strings (`GameUserSettings`, `Game.ini`,
   key names), trace writes to runtime objects, and verify against runtime object/memory
   dumps from the test plugin on a live test server.
4. **Fallback only where symbols/source are missing.** For stripped/inlined/renamed
   paths or builds without a usable PDB, fall back to signatures/strings/xrefs and
   version-gate the result. Prefer deriving offsets from PDB symbols/AsaApi source at
   build time where practical instead of hard-coding blind offsets.
5. **Family-level reuse.** For each option family, find the shared accessor/consumer
   function rather than reversing every option in isolation. Keep a reusable symbol
   map + signature/offset table with explicit ASA build gates.
6. Keep all RE notes, PDB identity/build metadata and symbol mappings in the repo (or a
   versioned internal doc) so probe updates after an ASA patch are mechanical.

### 3.3 Priority

Start with families that give the most coverage per RE hour:

1. Config loading/storage root objects + command line + resolved `GameUserSettings` /
   `Game` config (unlocks V1 for nearly all options).
2. Multiplier/boolean consumers: breeding/hatching/maturation/imprinting, wild levels/
   difficulty, dino/player stat multipliers, tame limits, decay, item/stack limits.
3. Tables/structs: per-level stats, spawn weights, overrides.
4. Dynamic config/live tuning reload.
5. Client-only and external-service options: classify, do not spend RE time forcing
   server verification.

---

## 4. Test categories and probes

| Category | V1 | V2 | V3 |
|---|---|---|---|
| Launch arguments | read process cmdline + engine options | hook where consumed if practical | behavior for representative flags (`-mods`, `-NoDinos`, no-save etc.) |
| Numerical multipliers | resolve runtime config | hook read/call site | controlled short probe using engine time/stat inspection, not waiting real hours |
| Booleans/flags | resolve runtime config | hook read/call site | inspect affected engine property/state |
| Tables/structs | dump parsed array/struct entries | hook lookup/consumer | query resulting lookup/stat behavior for a known class |
| Dynamic config | resolve live values | reload hook/call site | change URL file, trigger update, observe changed value/behavior |
| Client-only visuals | loaded on server | n/a | manual/client test; report as not server-verifiable |
| URLs/services | config loaded | n/a | local mock HTTP/webhook server sees expected request |
| Mods/ActiveMods | parsed list + `-mods` mirror | hook mod loading | mod actually appears in server list/ACTIVE state |

Probe techniques to prefer (fast and deterministic):

- Read engine state/objects directly after world load instead of empirical waiting.
- Advance/scale simulated time via probes or console commands for time-based options.
- Spawn/tame or instantiate test actors via engine functions/console commands; inspect
  `UPrimalDinoCharacter` stats and compare formulas.
- For boolean behavior changes, assert the engine property/state or call-site hit; if
  only a visual/client effect exists, classify as client-only.

---

## 5. Phased delivery

### Phase 0 — Taxonomy and harness contract

- Define verification levels/categories, test-case schema, report JSON format, and
  fixture/registry generation.
- Classify all exposed options into server-effective / loaded-only / client-only /
  external-service / launch-only (can start with a script over the model/CSV).
- Add a dry-run/report skeleton that consumes existing V0 tests.
- Gate: every exposed option has a category and planned verification target.

### Phase 1 — Probe spike on a disposable server

- Build the minimal AsaApi test plugin: load, handshake, read cmdline, write JSONL,
  survive clean server start/stop with and without the probe enabled.
- Prove loopback/pipe control from Overseer or a small local CLI.
- Confirm installation path alongside AsaApi plugins and how Overseer/AsaApiLoader
  loads it; keep it out of production installs.
- Gate: plugin loads in a real server without changing startup behavior; start/stop is
  repeatable and artifact contains cmdline + plugin/server versions.

### Phase 2 — RE wave 1 and V1 "loaded" verification

- RE config root objects/loading for `GameUserSettings.ini`, `Game.ini`, launch args.
- Plugin dumps resolved values for every modeled scalar/boolean; runner compares
  kitchen-sink/single-option fixtures against expected values.
- Include dynamic config values in the same report where applicable.
- Gate: full fixture run produces a V1 result for every option, with clear failures for
  rejected/misnamed keys and a check against `inASA=Unknown` assumptions. Any mismatch
  updates the app/wiki/CSV rather than being ignored.

### Phase 3 - RE wave 2 and V2/V3 "used" verification (all systems)

Phase 3 is not a baby-maturation-only spike: it covers every system family, with
prioritization generated from the static matrix into
`docs/settings-verification-phase3-backlog.csv` / `.md` via
`./gradlew :core:generatePhase3Backlog`. P0 runtime presence is triaged into
`docs/settings-verification-p0-triage.csv` / `.md` via
`./gradlew :core:generatePhase3Triage` against the latest live discovery snapshot.
Earliest hooks in each family are just the first representatives.

Priority order (metadata-driven, unknown first):

1. **P0 ? `inASA=Unknown` / `@Unsure` options**: 68 unknown options (59 server-effective,
   8 launch-only, 1 external-service) plus 4 known-status `@Unsure` model assumptions.
   Resolve whether ASA still loads/uses them or whether they were renamed, ignored or
   removed before spending time on deep behavior probes.
2. **P1 ? known `server-effective` / `launch-only` options**: 144 server-effective and
   48 launch-only options; add V2 consumption/call-site evidence and V3 controlled
   behavior probes, grouped by system family.
3. **P2 ? external-service (7 known + 1 unknown) and client-only (17)**: HTTP fetch/log
   evidence against a local mock service for external options; manual client checklist
   for client-only options (never claim server-side V3).
4. **P3 ? app-only (5)**: AASM helper/plumbing options; confirm no server option is
   expected.

All system families tracked by the backlog: breeding/eggs/imprinting, taming/food/torpor,
dino stats/combat/spawns, player stats/combat, structures/building/decay, items/crops/
loot/spoiling, world/time/weather/saving, tribes/PvP/tribute, characters/XP/progression,
server/network/admin/logging, external services/URLs, and launch/process flags.

- Reverse and hook consumer/accessor paths per family; add descriptors to the generic
  hook manifest (`AASM_VERIFY_PROBE_HOOKS`) rather than option-specific plugin code.
  Baby maturation (`APrimalDinoCharacter.ServerUpdateBabyAge`) is the first representative
  hook; next hooks are selected from the P0/P1 backlog across all families.
- Implement generic probe actions for V3 (spawn/stat/time/console-driven checks) and record
  evidence per test case, including "loaded but ignored", "clamped", "renamed" and
  "removed" outcomes.
- Run grouped test cases per server boot; restart only when boot-time config changes
  require it; capture parse warnings as failures.
- Gate: every P0/P1 option has V1 plus V2/V3 evidence or a documented reason it cannot
  (removed/ignored/client-only/external); every family has at least one V2+V3 probe;
  ambiguous options get real findings rather than "assumed working".

### Phase 4 — Runner integration and CI/nightly gate

- Integrate orchestration into a headless runner (Overseer feature or CLI invoked by
  Gradle/Python), with temp profiles, safe stop, artifact archive, and report output.
- Add a self-hosted Windows runner/disposable VM job: nightly smoke subset + release
  full run; PR CI keeps L0-L4 only (no ARK server dependency).
- Optionally add a simple QA status view in the app later; report file is the source of
  truth first.
- Gate: one command reproduces a report on a fresh disposable install; release
  checklist requires a passed/signed report and the report is linked from release notes.

### Phase 5 — Maintenance after ASA updates

- Add an ASA-build compatibility check in the probe: verify signatures/offsets before
  enabling hooks; fail closed with a clear result.
- Keep signature tables + probe updates in the same PR flow as AsaApi/ASA version bumps.
- Re-run nightly; track `verified` status per option and surface regressions.

---

## 6. Safety and constraints

- Probe plugin is QA-only: not copied by normal AsaApi installs, disabled unless an
  explicit test mode/nonce is passed, no network exposure beyond loopback, no secrets in
  logs (redact passwords/webhook URLs/tokens like the fixture helper).
- Never test against a user's live server/saves. Disposable VM or dedicated test
  install; snapshot/restore `ShooterGame/Saved`; manage disk space for server installs
  and backups.
- Do not claim V3 for client-only settings from server-side evidence. Report
  `client-only`/`not server-verifiable` and use a manual/client checklist if needed.
- Avoid unstable hooks/offsets across ASA builds; version-gate and document them.
- Tests must be deterministic and time-bounded: timeout every server start, command,
  and probe; fail with logs and artifact paths on timeout.

---

## 7. Open questions to resolve in the spike

1. Confirm the exact PDB filename/source, GUID/age matching and symbol completeness for
   the target ASA server builds; automate the exe/PDB identity check (fail closed on
   mismatch) and decide whether to cache PDB symbols/tool output in CI.
2. Which AsaApi version/plugin ABI is stable for ASA, and how are plugin DLLs loaded
   next to `AsaApiLoader.exe`? Can the plugin be loaded without the server needing
   mods/extra game changes? What does the current AsaApi source already expose for
   config objects, hooks, UObject reflection, RCON and console commands?
3. Does AsaApi expose enough UObject reflection / RCON hooks to avoid native hooks for
   some checks, reducing RE surface? Which parts still need PDB-level native symbol
   work?
4. Can ASA run a lightweight test world/map (no player, `-nullrhi`, no mods) fast enough
   for grouped probes? What is the startup time and memory/disk budget?
5. What does the server support for world/time/stat manipulation via console/RCON
   without a connected client (admin commands, `UWorld::Exec`, spawn/possess)?
6. Which options are loaded at config parse vs only at world start vs only reloadable
   via dynamic config, and how should the runner group restarts?
7. Do we need a test-only map/game mode or can standard maps be used with
   `-NoDinos`/small settings to keep runs cheap and deterministic?
8. Who runs the disposable server (self-hosted runner vs manual VM), and where are
   reports/artifacts stored? Confirm licensing/ToS constraints for automated runs.
