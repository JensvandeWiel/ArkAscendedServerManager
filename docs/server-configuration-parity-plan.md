# Server configuration (ASA)

How server options are modelled and what is still missing. The step by step instructions are in
`.agents/skills/add-options/SKILL.md`.

## Rules

- ARK: Survival Ascended only. `inASA=No` is not implemented; `inASA=Unknown` gets `@Unsure` and an experimental
  group.
- Unknown INI keys are preserved (`ignoredKeys`) and the Config Editor always round-trips.
- Mods are stored in `ActiveMods` and always mirrored to `-mods=`. Legacy `-mods` is imported only when the INI
  list is empty.
- The app follows the wiki where the legacy manager disagrees (`Port` and `MultiHome` are launch arguments,
  `MaxNumberOfPlayersInTribe` is in `Game.ini`).
- Changing a default only affects new profiles.

## Tabs

| Group | Categories |
|-------|------------|
| Server | Server & network, Access & admin, Map & mods, Transfers & cluster |
| Gameplay | World, Rules, Players, Dinos, Structures & items, Chat & HUD |
| System | Performance & launch, Installation |

Tables and Config files are pages of their own. Booleans, sliders and text fields are one row each; table options
belong on the Tables page.

## Where an option goes

| Location | Model |
|----------|-------|
| `[ServerSettings]` | `ServerSettings` in `GameUserSettings.kt` |
| `[SessionSettings]`, `[MessageOfTheDay]` | Classes of the same name |
| `Game.ini` scalar | `ShooterGameMode` in `Game.kt` |
| `Game.ini` table or struct | `appapi/ini/tables/`, referenced from `ShooterGameMode` |
| Launch switch | `Options` in `Settings.kt` |
| Launch value or list | `Administration` in `Settings.kt` |

Time values stay in ARK's units in the model and the label says the unit.

## Tables

- One data class per row shape. Collections default to empty and are omitted when empty.
- Rows keep the user's order. Class names are quoted and are the identity of a row.
- The catalogs (`docs/catalogs.md`) are a search aid. Free text is always accepted for mods.
- A shape inisaur cannot express needs a codec or raw lines, never a lossy model.

Not modelled yet: crafting costs, supply crate items, spawn containers, level experience ramps,
`GameDifficulties` and NPC level overrides.

## Tests

- `ConfigGoldenTest` pins the written files for the defaults and for every setting changed. It changes new
  scalar settings by itself; new tables need a sample row there.
- A new struct or list shape needs a round-trip test.
- `python tools/audit-options.py --check` reports 0 action items.
- Behaviour on a real server is not covered by tests. `implemented=Yes` only means the app exposes the option.

## Next

The tables listed above, then checking on a real server what only the wiki says.

## Risks

- The wiki's `inASA` column is not authoritative.
- The wiki option table misses keys documented only in prose, such as `TamedDinoClassSpeedMultipliers`.
- `CustomDynamicConfigUrl` needs plain HTTP on some versions.
- Sections such as `Engine.GameSession` and `ModInstaller` are unverified for ASA and are not written.
