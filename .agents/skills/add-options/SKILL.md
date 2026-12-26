---
name: add-option
description: >
  Guide to add options to the application,. these options are used for ark server configuration
---

# Step by step guide
## 1. Dissect user request
The user will give you, or ini settings like `AllowHitMarkers` check if it exists in `ArkServerOptions.csv` and check if compatible with ASA by checking the `inASA` column.
- `No` → do not implement; tell the user it is ASE-only.
- `Unknown` → implement only with `@Unsure` and treat it as experimental (the UI marker is phase 2); never describe it as ASA-verified.
- `Yes` → normal implementation.

If the option is missing from the CSV, run `python tools/scrape-ark-options.py` first (it regenerates the CSV from the wiki and preserves the `implemented` column). Never hand-append rows to the CSV unless the wiki is missing the option entirely; in that case note it in the summary.

Mods are the exception to the usual command-line mapping: ASA mods are stored in `GameUserSettings.ini > [ServerSettings] > ActiveMods` as comma-separated CurseForge project IDs. `-mods=` is legacy import only; do not add new mod handling on the launch line.
## 2. Find config option location
Check `ArkServerOptions.csv` for the given option, and check the location.
- For GameUserSettings.ini: `app-api/src/main/kotlin/eu/wynq/arkascendedservermanager/appapi/ini/GameUserSettings.kt`
- For Game.ini: `app-api/src/main/kotlin/eu/wynq/arkascendedservermanager/appapi/ini/Game.kt`
- For Command line options that are booleans: `app-api/src/main/kotlin/eu/wynq/arkascendedservermanager/appapi/server/Settings.kt > Options`
- For Command line options that are other types: `app-api/src/main/kotlin/eu/wynq/arkascendedservermanager/appapi/server/Settings.kt > Administration`

**Placement mapping reference** — The CSV `Location` column determines where an option lives:
  - `Configuration Files > GameUserSettings.ini > [ServerSettings]` → `GameUserSettings.kt` → `ServerSettings` data class
  - `Configuration Files > GameUserSettings.ini > [SessionSettings]` → `GameUserSettings.kt` → `SessionSettings` data class
  - `Configuration Files > GameUserSettings.ini > [MessageOfTheDay]` → `GameUserSettings.kt` → `MessageOfTheDay` data class
  - `Configuration Files > Game.ini > [/Script/ShooterGame.ShooterGameMode]` → `Game.kt` → `ShooterGameMode` data class
  - `Command line options` (boolean) → `Settings.kt` → `Options`
  - `Command line options` (other types) → `Settings.kt` → `Administration`
  - Mods (CurseForge IDs) → `GameUserSettings.kt` → `ServerSettings.activeMods` (`ActiveMods`); never `-mods`
  - Structured/repeated Game.ini option (CSV `type` is `(...)`, or the key is repeated/indexed) → `app-api/src/main/kotlin/eu/wynq/arkascendedservermanager/appapi/ini/tables/` and the Tables tab. Do not force it into a scalar property; see `docs/server-configuration-parity-plan.md` §7.

## 3. Add config option
Add the option to the selected file, derive attribute usage for correct setup also get default value from `ArkServerOptions.csv` also add `@Unsure` annotation if in the csv `inASA` is `Unknown`

**Pattern for a property**:
```kotlin
@IniProperty("ExactNameFromCSV")
val fieldName: Type = defaultValue,
```
- Types: `Boolean`, `Int`, `Float`, `String`, `String?` (nullable with `@OmitIfNull`)
- If CSV `inASA` is `Unknown`, add `@Unsure` annotation
- Default value from CSV `default` column

**Important Data Type and Unit Considerations**:
- If an option in `ArkServerOptions.csv` represents a **time value** (like seconds), and the user requests it to be displayed in **minutes**, ALWAYS store the underlying value in the configuration model (Game.kt/GameUserSettings.kt) as an `Int` to avoid floating point precision issues when calculating and saving. 
- For floating point values (multipliers, generic percentages), use `Float`.
- Perform the conversion (e.g., `value / 60` and `newval * 60`) strictly within the UI layer (`ui/src/main/kotlin/features/server/` files).

## 4. Add validation
If the info tells about certain limits or its required etc add validation functions, make sure to update the main validation function of the section when adding field validation.

**Validation pattern**:
```kotlin
fun validateFieldName() = fieldName >= 0  // or any other condition
fun validate() = validateFieldName() && /* existing validators */
```

## 5. Select field type
Find the best fitting field in `ui/src/main/kotlin/components/FormField.kt`

**Form Field Index & Selection Guide**:
- `GroupHeader`: Used to create a visual header/title for a section of related settings.
  ```kotlin
  GroupHeader(stringResource(Res.string.server_details_rules_tab))
  ```
- `CheckboxSectionHeader`: Similar to `GroupHeader` but includes a toggleable checkbox to enable/disable the entire section.
  ```kotlin
  CheckboxSectionHeader(
      checked = tributeDownloadsEnabled,
      onCheckedChange = { ... },
      label = stringResource(Res.string.server_details_enable_tribute_downloads_label),
  )
  ```
- `FormCheckboxField`: Use for standard `Boolean` settings.
  ```kotlin
  FormCheckboxField(
      gameUserSettings.serverSettings.serverHardcore,
      onCheckedChange = { newval -> ... },
      label = stringResource(Res.string.server_details_rules_enable_hardcore_mode_label),
      hint = stringResource(Res.string.server_details_rules_enable_hardcore_mode_hint)
  )
  ```
- `FormSliderField`: For `Int` values. Provides a slider with an optional manual text input.
  ```kotlin
  FormSliderField(
      value = game.shooterGameMode.maxNumberOfPlayersInTribe,
      onValueChange = { newval -> ... },
      label = stringResource(Res.string.server_details_rules_max_players_in_tribe_label),
      valueRange = 0..100,
      showManualInput = true,
      allowOutsideRange = true,
      labelPosition = LabelPosition.Above
  )
  ```
- `FormFloatSliderField`: For `Float` values (multipliers, percentages).
  ```kotlin
  FormFloatSliderField(
      value = game.shooterGameMode.customRecipeEffectivenessMultiplier,
      onValueChange = { newval -> ... },
      label = stringResource(Res.string.server_details_rules_custom_recipe_effectiveness_multiplier_label),
      valueRange = 0.1f..5.0f,
      showManualInput = true,
      allowOutsideRange = true,
      labelPosition = LabelPosition.Above
  )
  ```
- `FormTextField`: For standard `String` inputs.
  ```kotlin
  FormTextField(
      value = serverName,
      onValueChange = { newval -> ... },
      label = stringResource(Res.string.server_details_server_name_label),
  )
  ```
- `FormNullableTextField`: For `String?` inputs where an empty string is treated as `null`.
- `FormOptionalTextField`: For `String?` inputs that are enabled with a checkbox.
- `FormOptionalSliderField`: For `Int?` inputs enabled with a checkbox.
- `FormToggleableNullableTextField`: For a string field whose enabled state is controlled by a separate boolean.
- `FormTextarea`: For multiline `String` inputs.
  ```kotlin
  FormTextarea(
      value = motd,
      onValueChange = { newval -> ... },
      label = stringResource(Res.string.server_details_motd_message_label),
  )
  ```
- `FormPathField`: For directory or file path selection.
  ```kotlin
  FormPathField(
      value = installationPath,
      onValueChange = { newval -> ... },
      label = stringResource(Res.string.server_details_installation_path_label),
  )
  ```
- `FormSelectField`: For dropdown selection from a list.
  ```kotlin
  FormSelectField(
      value = selectedMap,
      onValueChange = { newval -> ... },
      options = availableMaps,
      optionLabel = { it.displayName },
      label = stringResource(Res.string.server_details_map_label),
  )
  ```

**Type-to-component mapping**:
| Kotlin type | UI component |
|---|---|
| `Boolean` | `FormCheckboxField` |
| `Int` | `FormSliderField` |
| `Float` | `FormFloatSliderField` |
| `String` | `FormTextField` |
| `String?` (nullable) | `FormNullableTextField` |
| `String?` (with enable checkbox) | `FormOptionalTextField` |
| `Int?` (with enable checkbox) | `FormOptionalSliderField` |
| `String?` (toggled by separate boolean) | `FormToggleableNullableTextField` |
| Multi-line `String` | `FormTextarea` |
| `String` (path) | `FormPathField` |
| Enum/list selection | `FormSelectField` |

**Layout Positioning**: 
Do not place new full-width horizontal sliders or text fields inside the 3-column grid structure used for checkboxes. Put them underneath or above the columns so they span the entire width.

## 6. Place the field in the designated spot
The user will tell where to place it based on a tab and sometimes a section these files are at the `ui/src/main/kotlin/features/server` dir.

Add the field here, derive implementation details from the tab/section files to know how to implement it.

### UI Tab & Section Reference

The app has **14 tabs**. Each tab file lives in `ui/src/main/kotlin/features/server/`. Use this reference to determine where an option belongs:

#### Profile Tab (`ProfileTabContent.kt`)
- **Content**: Server name, installation path, ASA API toggle
- **Sections**: Flat (single `GroupHeader`)

#### Info Tab (`InfoTabContent.kt`)
- **Content**: Installation info, version, power status, start/stop buttons, logs
- **Sections**: Installation info group, Logs

#### General Tab (`GeneralTabContent.kt`)
Composed of **10 sub-sections**, each in its own file under `general/`:
| Section file | Content |
|---|---|
| `NameAndPasswordsSection.kt` | Server name, passwords |
| `PortsSection.kt` | Port configuration |
| `MapAndModsSection.kt` | Map selection, mods |
| `SavesSection.kt` | Save directory, auto-save |
| `MotdSection.kt` | Message of the day |
| `ClusterSection.kt` | Cluster ID, dir override |
| `TributeDownloadSection.kt` | Download settings (CheckboxSectionHeader) |
| `TributeUploadSection.kt` | Upload settings (CheckboxSectionHeader) |
| `ClusterTributeSection.kt` | Cross-ARK tribute settings |
| `ServerOptionsSection.kt` | Idle kick, ban list, dynamic config, slots, locale, BattleEye, cosmetics, dinos, event colors |

#### Rules Tab (`RulesTabContent.kt`)
- **Sections**:
  - Main rules (3-column checkbox grid): hardcore, friendly fire, PvE, cave building, loot crates, creative mode, cryo sickness, etc.
  - **Diseases** (`CheckboxSectionHeader` → child `nonPermanentDiseases`)
  - **Tribes** (`GroupHeader`): max players/tribe, tribe cooldowns
  - **Alliances** (`CheckboxSectionHeader` → children: max alliances/tribe, max tribes/alliance)
  - **Custom Recipes** (`CheckboxSectionHeader` → children: effectiveness/skill multipliers)

#### Environment Tab (`EnvironmentTabContent.kt`)
- **Sections** (each a `GroupHeader`):
  - **Multipliers**: taming, harvest, health, respawn, resource radius, temperature, day/night cycle, spoiling, decomposition, crop, egg, poop, hair
  - **Earned XP Multipliers**: generic, craft, harvest, kill, special
  - **Options**: clamp harvest, weather fog, clamp spoiling

#### Player Tab (`PlayerTabContent.kt`)
- **Sections**:
  - Player multipliers: XP, damage, resistance, water/food/stamina drain, health recovery, harvesting damage, crafting skill, fall speed
  - **Base Stat Multipliers** (`CheckboxSectionHeader` → 12 stat sliders)
  - **Per-Level Stats Multipliers** (`CheckboxSectionHeader` → 12 stat sliders)

#### Tables Tab (`TablesTabContent.kt`)
- **Content**: repeated-struct options; one row per class, add/remove row, `@Unsure` tables grouped
  under an "Experimental" header
- **Components**: `DataTable` (`components/DataTable.kt`) for aligned columns, `ClassNameCell` +
  `ClassPickerDialog` (`components/ClassPicker.kt`) for searchable class names. Catalogs come from
  `ArkCatalogs.creatures/items/engrams/resources`; free text is always allowed for modded/custom
  class names. Add rows with `AddRowButtons`, not a plain stack of fields.
- **Sections**:
  - **Verified in ASA**: harvest resource multipliers, named engram overrides, prevent breeding,
    cheat teleport locations
  - **Experimental — ASA support not confirmed**: wild/tamed class damage and resistance, dino
    spawn weights, NPC replacements, prevent taming, engram auto-unlocks, item stat clamps,
    mutagen level boosts, item stack overrides

#### Dino Settings Tab (`DinoSettingsTabContent.kt`)
- **Sections**: breeding/imprinting, cryo, tame limits, level-up animation and per-class dino settings

#### Structures & Items Tab (`StructuresAndItemsTabContent.kt`)
- **Sections**:
  - **Structure limits**: resistance, resource prevention radius, max structures, ignore type flag
  - **Platform saddles**: multipliers, max structures, platform prevention override
  - **Pickup**: always allow, pickup time, hold duration
  - **Decay**: PvE/PvP decay, auto-destroy multiplier + launch flag
  - **Turrets**: hard/soft limits, count, range
  - **Items**: stack size multiplier, clamp item stats
  - **Wireless crafting**: global/per-type toggles, range
  - **Generators**: count and range

#### Admin & Security Tab (`AdminAndSecurityTabContent.kt`)
- **Sections**:
  - **Lists and URLs**: ban list, admin list, cosmetic whitelist
  - **Character tracking**: `UseCharacterTracker`
  - **Cheat and dupe protection**: dupe check/log flags, allowed-cheaters interval
  - **Mesh protection**: mesh checking/biting toggles, under-mesh launch flags

#### Advanced & Launch Tab (`AdvancedAndLaunchTabContent.kt`)
- **Sections**:
  - **Logging**: server game log, tribe logs, RCON logs, `-log`
  - **Performance**: AI/sound/thread/replication/mesh tick toggles
  - **Stability**: memory guard, hang detection, hibernation
  - **Saves**: store format, backups, alternate save dir
  - **Dino spawning**: wild babies and `-NoDinosExcept*`
  - **Network**: multihome, ServerIP/ip, ServerPlatform, Nitrado query port
  - **Mods**: passive mods
  - **Notifications**: custom notification URL
  - **Extra**: raw launch arguments

#### Chat & HUD Tab (`ChatAndHudTabContent.kt`)
- **Sections**:
  - **Chat** (`GroupHeader`): admin logging, global voice chat, proximity chat, join notifications
  - **Word filter** (`GroupHeader`): bad-word and whitelist URLs
  - **HUD and visuals** (`GroupHeader`): crosshair, map location, third-person, hit markers, damage source, floating damage, force no HUD, spawn animations
  - **Gamma** (`GroupHeader`): PvE/PvP gamma
  - **Photo mode** (`GroupHeader`): disable photo mode, range limit

#### Management Tab (`ManagementTabContent.kt`)
- **Sections**:
  - **Automatic Management** (`GroupHeader`): restart after crash
  - **Discord Webhook** (`CheckboxSectionHeader` → webhook URL, event checkboxes)

#### Config Editor Tab (`ConfigEditorTabContent.kt`)
- **Content**: Raw INI text editor

### How to propose placement for a new option

When the user gives you an option, follow this logic:

1. **Find the option** in `ArkServerOptions.csv` → read its `Location` and `name`
2. **Determine the tab** by the option's category:
   - Player stats/multipliers → **Player** tab
   - Dino stats, breeding/imprinting, tame limits, cryo → **Dino Settings** tab
   - XP multipliers/taming/harvesting → **Environment** tab
   - PvP/PvE/tribe rules/diseases → **Rules** tab
   - Server operation (ports, name, cluster, tribute) → **General** tab group
   - Command-line flags (idle kick, battleye, cosmetics, dinos, events) → General > **ServerOptionsSection**
   - Chat, voice, HUD/visuals, gamma, photo mode → **Chat & HUD** tab
   - Repeated/indexed/struct Game.ini tables (class multipliers, NPC replacements, engrams, spawns) → **Tables** tab (`ini/tables/`)
   - Structures, platform saddles, turrets, item stacks, wireless crafting → **Structures & Items** tab
   - Ban/admin lists, dupe/mesh protection, character tracking → **Admin & Security** tab
   - Performance, save format, logging, network, raw launch args → **Advanced & Launch** tab
   - Auto-restart, discord → **Management** tab
   - Profile info → **Profile** tab
3. **Place within a group**: group with related options under the same `GroupHeader` or `CheckboxSectionHeader`
4. **Position**: Checkboxes go in a 3-column `Row` (fill left-to-right, top-to-bottom); sliders/text fields go full-width below the checkbox rows

### UI field update patterns

**GameUserSettings option**:
```kotlin
component.updateServerGameUserSettings {
    it.copy(serverSettings = it.serverSettings.copy(fieldName = newval))
}
```

**Game.ini option**:
```kotlin
component.updateServerGame {
    it.copy(shooterGameMode = it.shooterGameMode.copy(fieldName = newval))
}
```

**Command line option (Options)**:
```kotlin
component.updateServerOptions {
    it.copy(fieldName = newval)
}
```

**Command line option (Administration)**:
```kotlin
component.updateServerAdministrationSettings {
    it.copy(fieldName = newval)
}
```

**Server profile option**:
```kotlin
component.updateServer {
    it.copy(fieldName = newval)
}
```

**Conditional Rendering**:
If an option requires another option to be enabled/disabled, use the `enabled = ...` property on the `FormField` instead of completely hiding the field with an `if` block, unless specified otherwise. Invert labels intuitively if a setting is negative (e.g., `PreventDiseases` -> "Enable Diseases", `enabled = !preventDiseases`).

## 7. Add label and hint
Add the label and hint based of `ArkServerOptions.csv` or user input, localize this using `ui/src/main/composeResources/values` directory xml files.

**Naming convention**:
- Labels: `server_details_{tab}_{field}_label`
- Hints: `server_details_{tab}_{field}_hint`

**Hint Consistency**:
Always modify the hint strings to align with how the manager handles the input. For example, if Ark expects seconds but the manager UI takes minutes, change the hint to say "(minutes)" and update any examples in the hint text to reflect minutes rather than seconds.

## 8. Update CSV Tracker
The CSV is generated by `tools/scrape-ark-options.py`, which preserves the `implemented` column across scrapes. When an option is fully implemented, set `implemented=Yes` on its row. If the row is missing, run the scraper first (or add the option to the wiki); never hand-append a partial row. If the wiki itself lacks the option, add it manually and note that it is not in the wiki.

Run the audit and the tests:

```powershell
python tools/audit-options.py --check
python -m unittest discover -s tools -p "test_*.py"
./gradlew :core:test :ui:test :ui:compileKotlin
```

`--check` must report 0 action items. Use `--fix-implemented` to reconcile the column. Also add the option to the kitchen-sink fixture (see `docs/server-configuration-parity-plan.md` section 8).

## 9. Verification readiness
Adding an option is not done when it only serializes to INI/launch args; it must enter the verification harness:

1. **Generated matrix/backlog:** run
   ```powershell
   ./gradlew :core:generateVerificationMatrix :core:generatePhase3Backlog :core:generatePhase3Triage :core:generatePhase3Closures :core:generatePhase3Evidence
   ```
   The matrix is reflection-generated from `@IniProperty`, `@ArgOption` and `@Unsure`, so do not hand-edit `docs/settings-verification-matrix.csv/.md` or `docs/settings-verification-phase3-backlog.csv/.md`.
   - `inASA=Unknown` options require `@Unsure` and land in `P0-unknown-*` in the Phase 3 backlog; do not present them as ASA-verified.
   - Known server-effective options land in `P1-server-effective`; launch options land in `P1-launch`.
   - `generatePhase3Triage` updates `docs/settings-verification-p0-triage.csv/.md` against the committed live discovery snapshot.
   - `generatePhase3Closures` updates `tools/verification/evidence/phase3-closures.json` plus manual-client / external-service checklists for intentionally non-server-verifiable options; never add a closure for a normal server-effective option without documented proof.
   - `generatePhase3Evidence` updates `docs/settings-verification-phase3-evidence.csv/.md` from discovery, sanitized hook evidence (`ark-102.5-phase3-hooks.json`), V3 probe results (`ark-102.5-v3-probes.json`), closures and findings. The ledger computes a fail-closed Phase 3 gate (`BLOCKED` until every P0/P1 row is verified-effective or validly closed). Refresh discovery/hooks/V3 probes from a disposable probe run; see `tools/verification/probe-plugin/README.md`.
   - For a new behavior probe, add a case to `tools/verification/v3/probes.json` (mutation + return-value hook + expected ratio/equality) and run `:core:runPhase3V3Probes`; do not mark V3 from V1/V2 alone.
2. **Probe/fixture coverage:**
   - Scalar/boolean `Game.ini` / `GameUserSettings.ini` options are picked up automatically by the generic UPROPERTY/native reflection dump; add explicit fixture values in the kitchen-sink / verification fixtures where the existing pattern does.
   - Launch options are picked up automatically by `@ArgOption` metadata and verified against `startup.bat` + the live process command line by `LaunchArgumentVerifier`.
   - Structured/list/table options (`List<...>`, `Map<...>`, table rows) need fixture rows and, for V2/V3, a backlog note or hook manifest descriptor (`AASM_VERIFY_PROBE_HOOKS`) instead of option-specific plugin C++.
   - Do not mark a matrix status as verified without probe evidence; `implemented=Yes` in `ArkServerOptions.csv` only means the app exposes the option.
3. **Verification impact in the report:** state the option's matrix category, Phase 3 priority (`P0`/`P1`/`P2`/`P3`), whether it was added to the probe/launch verification path, and any remaining V2/V3 hook or behavior probe needed.
4. **Probe secrets:** never add passwords/tokens to JSONL fixtures or generated docs; use test-only nonce env vars and restore the disposable server after live probes.

## 10. Summarize
Give all implemented options, labels, hints defaults in a ordered list
