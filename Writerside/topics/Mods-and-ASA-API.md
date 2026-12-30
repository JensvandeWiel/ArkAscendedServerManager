# Mods, ASA API, and Overseer

Ark Ascended Server Manager supports both **CurseForge mods** and **ASA Server API plugins**, along with the bundled **Overseer** wrapper for live console/log capture.

## CurseForge Mods

In the **General** tab under **Map and Mods**:

- **Mods (CurseForge IDs, comma separated):** enter CurseForge mod project IDs with no spaces (left-most mod has the highest priority).
- Mods are stored in `GameUserSettings.ini` under `[ServerSettings] > ActiveMods` and are **always mirrored to `-mods=`** in `startup.bat` so both stay identical.
- **Active mod map ID (`ActiveMapMod`):** set the CurseForge mod ID when running a modded map. Leave it empty for official maps.
- **Passive mods:** configure `-passivemods` under **Advanced & Launch** to load mod data without enabling gameplay changes.

> Official maps can be selected from the built-in official map picker in the **General** tab.
{style="note"}

![General tab showing Map and Mods configuration](docs_server_general.png)

## ASA API (Plugins)

Enable **ASA API** on a server to run server plugins (these are separate from CurseForge mods):

1. Toggle **ASA API** on in the server settings and click **Save**.
2. Click **Install** / **Update** on the **Info** tab. The manager installs the latest ASA API release using staged zip extraction (with path/symlink safety checks).
3. Verify the **API Version** and **API Update Status** show as installed/up to date on the **Info** tab.

## Overseer & Live Server Logs

When **ASA API** is enabled, the manager installs its bundled `Overseer.exe` wrapper (SHA-256 verified) alongside the server binary:

- `startup.bat` launches the server through `Overseer.exe` using a pseudo-terminal (`portable-pty`) to capture stdout/stderr cleanly.
- Output is written to `ShooterGame\Binaries\Win64\logs\ark_server.log` and streamed to the **Server Logs** panel on the **Info** tab (showing the latest 100 lines).
- Stopping the server sends RCON `DoExit`; killing the server terminates the entire Overseer process tree (`taskkill /T /F`).

![Server Info tab showing status, versions, and live Overseer logs](docs_server_info.png)
