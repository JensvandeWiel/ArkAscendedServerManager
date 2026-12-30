# Updating and Settings

This page covers how the manager checks for game/app updates, configures paths, and sends notifications.

## Server Update Checks (SteamCMD)

Starting in **v0.9.0**, the manager checks the latest ARK: Survival Ascended build directly through **SteamCMD** (`kotlin-steamcmd`), comparing it against your local `steamapps/appmanifest_2430930.acf` `buildid`.

- Results are cached for 5 minutes to avoid unnecessary SteamCMD calls.
- When an update is available (game, ASA API, or Overseer), the action button switches from **Validate** to **Update**.
- Click the **Refresh** icon next to the button on the **Info** tab to re-check installation and update status.

## App Update Channels

In **Settings**, you can choose between two update channels:

- **Stable (recommended):** receives official releases only.
- **Release candidates (RC):** receives prerelease test builds as well as final stable releases when they ship.

> Changing the update channel or SteamCMD path requires restarting the manager to take effect.
{style="note"}

![Settings page with Data path, SteamCMD path, and Update channel](docs_settings.png)

## Global Settings

- **Data path:** directory where manager data, clusters, and new servers are stored.
- **SteamCMD path:** folder containing the SteamCMD executable used to install, validate, update, and check ARK server builds.

## Power State & Discord Webhooks

The manager polls each server using OS process inspection and RCON (`ListPlayers`) to track `Stopped`, `Starting`, `Running`, `Stopping`, and `Crashed` states.

- If a server stops unexpectedly while running or starting, the manager checks `ShooterGame\Saved\Crashes` to flag it as `Crashed`.
- When webhooks are configured on a server, state changes automatically post notifications to your Discord webhook.
