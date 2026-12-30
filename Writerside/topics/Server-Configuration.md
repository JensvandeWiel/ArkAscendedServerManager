# Server Configuration

Ark Ascended Server Manager organizes ARK: Survival Ascended server settings into tabs backed by `GameUserSettings.ini`, `Game.ini`, and `startup.bat`.

![Server configuration tabs tour](docs_tabs_tour.gif)

## Configuration Tabs

| Tab | What it configures |
| --- | --- |
| **Info** | Installation status, server/API/Overseer versions, update status, Install/Update/Validate/Start/Stop/Kill controls, and live server logs (when ASA API is enabled). |
| **General** | Server name, passwords, official map picker & `ActiveMapMod`, CurseForge mods, ports, cluster selection, cluster tribute options, saves, and core server options. |
| **Profile** | Profile metadata and server directory settings. |
| **Management** | Restart/management options and Discord webhook notifications. |
| **Environment** | Day/night cycle, resource/harvest rates, spoiling, weather, and world environment settings. |
| **Rules** | PvP/PvE rules, offline raid protection, structure/dino decay, leveling, and gameplay rules. |
| **Player** | Player stats, XP, water/food/stamina drain, and player-specific multipliers. |
| **Dino Settings** | Wild/tamed dino multipliers, breeding, imprinting, tame limits, and cryopod settings. |
| **Tables** | Structured editors for ASA INI tables with searchable class catalogs. See [](Tables-and-Catalogs.md). |
| **Structures & Items** | Structure limits, placement rules, decay, item/stack/durability settings. |
| **Admin & Security** | RCON, admin logging, anti-dupe/security flags, bans, and tribe log options. |
| **Advanced & Launch** | Launch flags, passive mods, performance flags, and advanced engine/server parameters. |
| **Chat & HUD** | Global/tribe chat, crosshairs, hit markers, floating damage text, and HUD options. |
| **Config Editor** | Raw INI editor for viewing and editing `GameUserSettings.ini` and `Game.ini` directly. |

> The option tabs are rendered lazily from the generated `server-config-ui.json` schema, keeping the editor responsive even with hundreds of settings.
{style="note"}

## Global Option Search (Ctrl+F)

Press **Ctrl+F** on any server page to open the global option search palette:

1. Type part of an option name, hint, or INI key.
2. Select a matching result.
3. The manager switches to the right tab, scrolls to the setting, and briefly highlights it.

![Global option search dialog](docs_option_search.png)

## Preserving Custom INI Keys

When you save a server configuration, the manager uses **inisaur** to round-trip `GameUserSettings.ini` and `Game.ini`. Unknown keys, custom mod sections, and repeated structs are preserved untouched.

You can also inspect or modify raw INI entries directly in the **Config Editor** tab.

![Config Editor tab showing Game.ini and GameUserSettings.ini](docs_server_config_editor.png)
