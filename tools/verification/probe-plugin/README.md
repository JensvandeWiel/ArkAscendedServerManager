# AASM verification probe plugin (QA-only)

Phase 1+ spike for `docs/settings-verification-plan.md`. It is an AsaApi plugin that is
**completely inert unless `AASM_VERIFY_PROBE_NONCE` is set** in the server process
environment. Do not install it on a normal server.

The plugin is data-driven: it has no option-specific dump list or hook code.

When enabled it:

- writes JSONL events to `AASM_VERIFY_PROBE_OUT` (default
  `ShooterGame/Binaries/Win64/logs/aasm_probe.jsonl`), including `plugin_init`,
  `server_ready`, `reflection_dump`, `probe_dump` and `hook` events. Command-line
  passwords are redacted as `***`, and fields whose names look secret/token/password-like
  are masked;
- reflects **every scalar UPROPERTY** generically through `UClass`/`FProperty` for
  `AShooterGameMode`, `AShooterGameState` and `UShooterGameUserSettings`;
- adds **native C++ fields** not present as UPROPERTYs from a build-time generated
  manifest (`AasmNativeFields.inc` parsed from the AsaApi `API/ARK/*.h` headers). Field
  offsets are resolved at runtime from AsaApi's `cached_offsets.cache`, so there is no
  hand-written per-option accessor list. Non-scalar/string native fields are skipped to
  avoid exposing credentials or unsafe `FString` reads;
- loads hook descriptors from `AASM_VERIFY_PROBE_HOOKS` (a JSON array, see
  `tools/verification/hooks/default.json`) and installs generic detours;
- registers the RCON command `aasm.probe`.

## RCON actions

```text
aasm.probe <nonce> ping
aasm.probe <nonce> dump
aasm.probe <nonce> reflect [ClassName ...]
aasm.probe <nonce> invoke <hook-id> <object-spec> [arg]
aasm.probe <nonce> class <object-spec>
aasm.probe <nonce> get <object-spec> <field>
aasm.probe <nonce> set <object-spec> <field> <value>
```

- `dump` writes a `probe_dump` snapshot (resolved config objects) to the JSONL artifact
  and returns `snapshot_file` + `snapshot_event`; the snapshot is included inline only
  when the JSON fits under ~3000 bytes, staying inside the Source RCON 4096-byte packet
  limit.
- `reflect` writes a `reflection_dump` event with per-class property metadata (`name`,
  `type`, `offset`, `array_dim`, `source` = `uproperty`/`native`, current `value`) and
  returns its file reference. It is the input for the Kotlin discovery report. Optional
  class names after `reflect` resolve live instances via `Globals::GetObjectsOfClass` and
  append them under labels such as `class:UPrimalGameSettingsData[0]`.
- `invoke` calls a configured hook symbol with a resolved object spec and argument. The
  hook detour logs `hook` events with `phase` = `before`/`after`, `class`, `fields`
  (captured from the object via reflection/native fallback), `options` (resolved from the
  game mode / state / user settings via reflection or native fields) and `return` for
  return-value hooks.
- `get`/`set` read and mutate one scalar field on a resolved object spec (reflection or
  native field manifest; sensitive names are refused). `set` emits a sanitized `field_set`
  event and returns `old`/`new`; V3 probes restore every mutated value.

Supported `object-spec` values for `invoke`:

- `game_mode`, `game_state`, `game_user_settings`
- `actor:<ClassName>[?<field>=<value>]` (finds a matching actor in the persistent level)
- `component:<object-spec>:<field>` (follows one object pointer field, e.g. a real dino
  `MyCharacterStatusComponent` for status-component probes)

Example:

```powershell
.\gradlew.bat :core:probeCommand -PprobePort=27020 -PprobeAction=invoke `
  -PprobeArgs="baby_age_update actor:APrimalDinoCharacter?bIsBaby=true 0.0"
```

## Hook descriptor manifest

`AASM_VERIFY_PROBE_HOOKS` points to a JSON array of descriptors:

```json
[
  {
    "id": "baby_age_update",
    "symbol": "APrimalDinoCharacter.ServerUpdateBabyAge(float)",
    "signature": "object_float",
    "options": ["BabyMatureSpeedMultiplier", "EggHatchSpeedMultiplier"],
    "capture_fields": ["BabyAge", "LastBabyAge", "LastUpdatedBabyAgeAtTime", "BabyAgeSpeed", "ExtraBabyAgeSpeedMultiplier", "bIsBaby"],
    "max_events": 8
  }
]
```

Supported generic signatures: `object`, `object_float`, `object_double`, `object_int`, `object_bool`,
`object_return_float`, `object_object_return_float`, `object_int_return_float`,
`object_object_return_int`, `object_return_int`, `object_float_pointer`, `object_double`,
`object_class_return_float`, `object_fname_return_float`. Return-value signatures expose the
engine-computed value in both the RCON response and hook events. Hooks only log after
`server_ready`; `max_events: 0` installs a detour (for RCON return probes) without event
logging. Several apparently-safe native methods (e.g. status-component stat recalc/mutagen
application) are not stable to invoke on a headless test server and were removed from the
manifest.
Adding verification hooks means adding a manifest entry and symbol/signature metadata,
not adding plugin C++ per option. `default.json` contains the baby maturation hook example;
`phase3.json` contains the multi-family hook + engine getter set (34 hooks: breeding/imprinting,
taming/food, dino/combat, progression/XP, structures, items/spoiling, world/time, tribes/PvP,
server/admin/logging, plus return-value getter probes for V3 mutation checks) used to collect
`tools/verification/evidence/ark-102.5-phase3-hooks.json` and
`ark-102.5-v3-probes.json`. External-service URL verification still uses a local mock HTTP
service instead of a hook. Hooks only log once the server is ready, so startup-phase calls do
not consume the event budget or reflect partly initialized config objects; `max_events: 0`
keeps noisy getter detours available to RCON return probes without event logging.

## Build

This is a standalone Gradle project. Build it with the repository wrapper:

```powershell
.\gradlew.bat -p tools\verification\probe-plugin build
```

Requires Windows with Visual Studio (Desktop development with C++) installed. On the
first build Gradle downloads the AsaApi source tag and release library (`Lib/AsaApi.lib`)
for the `asaApiVersion` property (default `2.11`) into `.deps/`, generates
`AasmNativeFields.inc` from the AsaApi headers via the
`:generateNativeFieldManifest` task, and builds
`build/plugin/AasmVerificationProbe/AasmVerificationProbe.dll`.

Output: `tools/verification/probe-plugin/build/plugin/AasmVerificationProbe/` containing
`AasmVerificationProbe.dll` and `PluginInfo.json`.

To use a local AsaApi checkout/library:

```powershell
.\gradlew.bat -p tools\verification\probe-plugin build `
  -PasaApiSourceDir=C:\path\to\AsaApi `
  -PasaApiLib=C:\path\to\AsaApi\out_lib\AsaApi.lib
```

Use `-PasaApiVersion=2.12` (for example) to target a different AsaApi release. Native
fields only appear when the generated AsaApi headers match the server build's
`cached_offsets.cache`; unmatched fields are skipped safely.

## Install for a test run

Copy the output directory to:

```text
ShooterGame\Binaries\Win64\ArkApi\Plugins\AasmVerificationProbe\
```

Then launch the server with test environment variables, for example:

```powershell
$env:AASM_VERIFY_PROBE_NONCE = "test-nonce"
$env:AASM_VERIFY_PROBE_OUT = "C:\temp\aasm_probe.jsonl"
$env:AASM_VERIFY_PROBE_HOOKS = "C:\path\to\ArkAscendedServerManager\tools\verification\hooks\default.json"
```

The probe is loaded during `UGameEngine::Init`; `server_ready` is written from the
`AShooterGameMode.BeginPlay` hook. The RCON command is available after the server is
ready. Kotlin commands:

```powershell
$env:AASM_PROBE_PASSWORD = "<admin-password>"
$env:AASM_VERIFY_PROBE_NONCE = "test-nonce"

# Snapshot + V1 comparison (reads the server's INI files)
.\gradlew.bat :core:probeVerify -PserverDir=C:\path\to\serverInstall -PprobePort=27020

# Generic reflection dump and discovery report
.\gradlew.bat :core:probeCommand -PprobePort=27020 -PprobeAction=reflect
.\gradlew.bat :core:probeCommand -PprobePort=27020 -PprobeAction=reflect -PprobeArgs=UPrimalGameSettingsData
.\gradlew.bat :core:discoveryReport -PreflectionFile=C:\temp\aasm_probe.jsonl
```

`probeVerify` compares both INI-backed runtime properties and all annotated launch-line
options from `startup.bat` against the live process command line (plus the `-mods` mirror
of `ActiveMods`).

To run controlled V3 behavior probes (mutation + engine getter/hook, restores fields) and
regenerate the Phase 3 evidence ledger:

```powershell
$env:AASM_PROBE_PASSWORD = "<admin-password>"
$env:AASM_VERIFY_PROBE_NONCE = "test-nonce"
.\gradlew.bat :core:runPhase3V3Probes
.\gradlew.bat :core:generatePhase3Closures
.\gradlew.bat :core:extractPhase3Evidence -PprobeLog=C:\temp\aasm_probe.jsonl
.\gradlew.bat :core:generatePhase3Evidence
```

The V3 manifest is `tools/verification/v3/probes.json`; results are written to
`tools/verification/evidence/ark-102.5-v3-probes.json`. A pass requires the controlled
mutation to change the engine-reported value by the expected factor (or `ratio-at-least` for
randomized engine formulas) and all mutated/observed fields restored. Probes can also use
`invoke_arg`, `observe_object` and `observe_field` to read an engine field after a void setter,
`fixture_mutations` for pre-baseline fixture changes restored after the probe, and
`{{class:<object-spec>}}` and `{{field:<object-spec>|<field>}}` placeholders (resolved via
the generic `class`/`get` RCON actions) for class- or tag-keyed array entries. `get`/`set` expose non-simple UPROPERTY text (including arrays)
as raw compact text, and `ArrayProperty` values round-trip.

`discoveryReport` writes `docs/settings-runtime-discovery.md/.csv` and
`docs/settings-usecases.csv`: runtime-only fields (new/unmodeled candidates), modelled
options without a direct runtime property, and wiki options not modelled, with wiki
use-case text and name-derived hints.

## Known open finding (V3 baby maturation)

ARK 102.5, 2026-12-17: the hook fires on a real baby and resolves the runtime
`BabyMatureSpeedMultiplier`, but the probe's direct `ServerUpdateBabyAge(0)` call did not
advance `BabyAge` (observed delta `0.0`, expected ~`5.99e-5`). Baby fields are restored
after each run. V3 "effective" verification needs further native analysis of that call
path (see `docs/settings-verification-plan.md`).

`MaxPersonalTamedDinos=0` still leaves the engine field at its default `250`; the 0-value
comparison is excluded pending dedicated semantics verification.
