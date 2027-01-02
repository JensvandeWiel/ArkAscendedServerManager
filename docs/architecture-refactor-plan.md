# Architecture refactor plan

Goal: less code, one validation system, and a structure where features ("capabilities") attach to the
manager, a cluster or a server instead of all hanging off the server screen.

## 1. Findings

Found in the code on 2027-01-02.

### 1.1 Bugs caused by the design

| # | Problem | Effect |
|---|---------|--------|
| 1 | `ServersService.updateServer` does not validate. Validation is only enforced by the UI. | Cluster sharing (`SharedOperations`) can write values that the editor would refuse. |
| 2 | Saving does not write `startup.bat`. Each caller calls `createStartupScript` itself (five places in the UI, four in `core`). | A new caller that forgets leaves the launch line stale. |
| 3 | `canSave()` needs the whole `Server` to be valid, but many rules are shown on no field: tribute limits and expirations, difficulty offset, active mods, culture, every table rule. | One out-of-range value, for example from an imported INI, blocks all saving. The save bar only names a section. |

### 1.2 One setting is described in many places

- The model property and its annotations (`Game.kt`, `GameUserSettings.kt`, `Settings.kt`).
- `server-config-ui.json` (5,100 lines, edited by hand): label, default, min, max, and field and validator names as strings.
- `validateX()` functions, the `validate()` chain that lists them, and `optionValidators`, which lists many of them again.
- `ServerOptionAccess`: reads and writes by string name through reflection.
- Hand-written sections, plus `build-option-search-index.py`, which scrapes them for search.
- `CopyPlan.kt`: hand-kept lists of which setting is on which tab, and which is per server.
- `ArkServerOptions.csv` and `audit-options.py`, which parses the Kotlin and JSON with regexes.

A mistake in any string is found at run time or by a test, not by the compiler.

### 1.3 Bloat

- `OptionSchemaService`, `OptionSchemaApi`, `asa-options-schema.json` and `build-option-schema.py` are used only by their own tests.
- `verification/` and `tools/verification/` are about 11,000 lines of research tooling, built and tested in CI.
- `Ports.kt` wraps repository `object`s in `Exposed*Port` classes that only forward calls.
- Many interfaces in `app-api` have one implementation and no fake.

### 1.4 What blocks growth

- `Server` is the only real entity. `Cluster` is a field inside it.
- Diff, copy and share logic lives in `:ui` and compares generated INI text, so nothing headless can use it.
- `ServerComponent` injects 15 services and handles power, install, logs, settings, clusters and console.
- A new feature touches `Main.kt`, `RootComponent`, `ServerDetailsTab`, `ServerSections` and `ServerComponent`.
- Power, install and cluster maintenance each have their own job and progress handling.

What is sound and stays: the module boundaries and their Konsist tests, inisaur round-tripping with unknown keys,
the typed `Server` data classes, and the overseer, RCON and plugin layers.

## 2. Target design

### 2.1 One setting catalogue

One typed Kotlin entry per setting replaces the JSON, the validator map and the reflection.

```kotlin
float(
    id = "GameUserSettings.ini|[ServerSettings] TamingSpeedMultiplier",
    get = { gameUserSettings.serverSettings.tamingSpeedMultiplier },
    set = { copy(gameUserSettings = ...) },
    label = "Taming speed",
    slider = 0f..10f,
    rules = listOf(atLeast(0f)),
)
```

- The form, search, change review, copy, cluster sharing and the audit all read this catalogue.
- `id` keeps today's `file|key` form, so stored shared settings need no database migration.
- The data classes remain the storage and INI format.
- Unknown INI keys and table rows are not in the catalogue and keep the INI-text diff.

### 2.2 One validation result

```kotlin
data class Issue(val setting: SettingId?, val severity: Severity, val message: String)
fun validate(server: Server): List<Issue>
```

The field, the save bar, the save use case, copy, cluster sharing and cluster health use the same list.

- **Error** (blocks saving): the server cannot launch or data would be lost. Blank admin password, invalid port or path.
- **Warning**: a value outside the documented range. It is shown on the field and does not block.

### 2.3 Scopes

```kotlin
sealed interface Scope {
    data object Manager : Scope
    data class Cluster(val id: Uuid) : Scope
    data class Server(val id: Uuid) : Scope
}
```

A server's effective value is the default, then manager, then cluster, then server override. Access lists already
work this way (global, cluster, server). Shared settings become the cluster layer of the same mechanism, and a
manager layer costs little after that.

### 2.4 Capabilities

A capability is one feature in one package, registered in a list at compile time. No runtime plugin loading.

```kotlin
interface Capability {
    val id: String
    val scopes: Set<ScopeKind>
    fun actions(scope: Scope): List<Action>
    fun events(): List<EventType>
    fun issues(scope: Scope): List<Issue>
}
```

- `:ui` keeps a matching registry: capability id to its page for each scope. Navigation is built from it.
- One job runner takes `Action`s and reports progress, cancellation and run history for all of them.
- **Automation is data:** a trigger (schedule or event) and a list of steps (actions), stored per scope. Today's
  crash restart, save and backup schedules, rolling restart and Discord webhook become automations.
- Actions and their inputs are serializable and carry no UI types. Stored automations need this, and it keeps a
  later web panel or API possible.

### 2.5 Capability list

Taken from [Rust Server Manager](https://rustservermanager.com/features.html),
[Pterodactyl](https://pterodactyl.io/) and [WindowsGSM](https://windowsgsm.com/), translated to ASA.

| Capability | Today | Missing |
|------------|-------|---------|
| Power, install, update | Yes, with rolling update | Apply a detected game or mod update by itself, branch choice, app update rollback |
| Automation | Fixed schedules and crash restart | Triggers, multi-step runs, run history |
| Backups | Cluster backups | Per server, before risky steps, restore from the app |
| Wipes | No | Scheduled save or map wipe with a list of what was deleted |
| Mods and plugins | CurseForge IDs, AsaApi install | Browse, update and configure mods and AsaApi plugins |
| Players and moderation | Players, console, chat, access lists | Per-player history, reports |
| Monitoring and alerts | Players, CPU, memory | Stored history, thresholds, disk and listing checks |
| Discord | Power state webhook | Bot, status message, two-way chat |

**Out of scope for now:** web panel, API, multiple machines, and users and permissions (not needed without web).
Nothing is built for them.

### 2.6 Modules

Keep the current modules. Use packages, not one Gradle module per capability.

| Module | Holds |
|--------|-------|
| `app-api` | Models, setting catalogue, rules, scopes, capability contracts |
| `app-core` | Use cases, job runner, capability implementations, diff, copy and share |
| `core` | Database, files, processes, RCON |
| `ui` | Rendering and the page registry |

Delete an interface when it has one implementation and no test fake. Repositories become classes that implement
their port directly.

## 3. Phases

Each phase is one or a few pull requests and leaves the app working.

| Phase | Work | Done when |
|-------|------|-----------|
| 0. Safety net | Golden tests: fixture installs saved and compared byte for byte (both INIs and `startup.bat`). Tests for today's copy and share results. | Tests pass on `master`. |
| 1. Delete dead code | The unused option schema chain, forwarding ports, one-implementation interfaces, and `verification/` with `tools/verification/`. | No behaviour change. |
| 2. Save path and validation | One save use case that validates and writes INIs and script. `Issue` list with severities. | Bugs 1 to 3 are fixed, each with a test. |
| 3. Setting catalogue | Move schema tabs, then the hand-written plain settings, one category per PR. Delete the JSON, validator map, `ServerOptionAccess` and search index script. Adapt `audit-options.py`. | Audit reports 0 action items. Golden tests unchanged. |
| 4. Config logic out of the UI | Move diff, copy and share to `app-core`, keyed by setting id. | `:ui` holds no domain rules. |
| 5. Scopes and capabilities | Job runner, capability registry, move features over one by one, split `ServerComponent`. | A new capability needs a package and a registration. |
| 6. Cluster and manager first | Cluster and manager pages built from the registry, manager-level settings layer. | A server is one item inside a cluster or the manager. |
| 7. Automation | Triggers and steps on the job runner, replacing the fixed schedules and crash restart. | Existing schedules migrate without loss. |
Phases 0 to 2 are worth doing even if the rest is dropped.

## 4. Constraints

- `.github/workflows/tests.yml` runs `:verification:test` and `AGENTS.md` names the search index script. Both are
  protected files, so the owner has to edit them when those are removed.
- `ArchitectureBoundaryTest` names the `verification` module and changes with it.
- Do not rebuild while the app is running; it can crash the app and may roll back the real database.

## 5. Decisions

Decided:

- **Verification tooling:** remove it from this repository. Git history keeps it if it is wanted later as a small
  project of its own. The evidence documents in `docs/` stay.
- **Out-of-range values:** warn instead of block, as in 2.2.
- **Web panel, API, multiple machines, users and permissions:** out of scope for now. The design only keeps
  them possible.

Open:

- **Other games:** the plan stays ARK: Survival Ascended only, as `AGENTS.md` says. Supporting other games would
   change the model, catalogue and modules, so say so before phase 3.
