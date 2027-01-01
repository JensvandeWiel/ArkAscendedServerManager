# Server monitoring plan

Players, CPU, memory and network for each server, recorded whether or not the manager is open.

## Decisions taken

- Network is measured per server, which needs Windows event tracing (ETW).
- The overseer is extended to collect and keep the data, and the manager reads it.
- The servers list shows players and memory. The Overview page shows all four.

## Where it stands

Built: live players, CPU and memory, read by the manager with `oshi` and RCON, on the Overview page and in
the servers list, with up to an hour of history while the manager is open. Network and every overseer change
below are put off.

## How it fits together

```
startup.bat -> Overseer.exe -> (AsaApiLoader.exe ->) ArkAscendedServer.exe
                  |  samples every 5 s
                  v
        logs\metrics\YYYY-MM-DD.jsonl  <- read and followed by the manager
```

The overseer already outlives the manager, as `startup.bat` starts it on its own.

## Overseer

Today it only runs for ASA API servers. It would run **every** server.

- Command line: `Overseer.exe --server <exe> -- <server arguments>`.
- Samples, for the server's whole process tree:

  | Metric | Source |
  | --- | --- |
  | CPU, memory | the `sysinfo` crate |
  | Network in and out | ETW provider `Microsoft-Windows-Kernel-Network` (UDP and TCP, by process) |
  | Players | RCON `ListPlayers`, with port and password from the server's own arguments or INI; empty when RCON is off |

- One JSON object per line, one file per day, seven days kept (about 2 MB per server per day).
  Fields: `t`, `cpu`, `mem`, `rx`, `tx`, `players`. A value it cannot read is left out.
- An ETW session outlives a crashed process, so it stops a left-over session of its own name at start.

## Talking to the manager

The files are the channel: the manager follows today's file with the existing file watcher, and reads
older ones for history. No ports, no authentication, and nothing is lost while the manager is closed.

A named pipe is only worth adding once the manager has to tell the overseer something, such as stopping a
server gracefully. That is not part of this plan.

## Rights for network monitoring

A real-time ETW session needs an administrator or a member of **Performance Log Users**. The plan is a button
under App settings that adds the current user to that group (one UAC prompt, by group SID `S-1-5-32-559`,
in effect after signing in again). Without the rights, network shows that it needs permission and the
other three metrics work as usual.

**Not verified:** that group membership is enough for this provider from a process that is not elevated.
Phase 0 settles it. If it is not, the choice is between running the manager as administrator and a small
collector service.

## Screens

- **Overview:** a Performance section with four figures, each over a sparkline: players of slots, CPU,
  memory, and network in and out. A 15 minutes / 1 hour / 24 hours switch sets the range.
- **Servers list:** Players and Memory columns; a dash while a server is not running.
- **Colours:** charts use tones of the periwinkle accent; the two network lines are a light and a deeper tone.

## Changes outside monitoring

- `makeStartupScriptString` starts the overseer for all servers, so existing servers get a new startup
  script and an overseer copy on their next install or save.
- Import tells ASA API servers apart by the overseer in `startup.bat`; it has to look at `--server` instead.
- The overseer must match the manager's version before a server starts. That rule stays, and now applies
  to every server.
- Servers without the ASA API lose their own console window output to the overseer's log, which also
  gives them the log view they lack today.
- New crates (`sysinfo`, an ETW wrapper such as `ferrisetw`) go into the third-party notices.

## Phases

0. **Proof:** a throwaway tool that counts one process's UDP bytes as a Performance Log Users member,
   not elevated. Stop and decide if this fails.
1. **Overseer runs every server** and records CPU, memory and players. Startup script, install and import
   changes, with tests.
2. **Manager shows it:** reader, Overview section and list columns.
3. **Network:** ETW in the overseer and the permission button.
4. **History:** the longer ranges and removing old files.

Each phase is its own pull request. Phases 1 and 2 are useful without network.

## Shorter first step with oshi

The manager already has `oshi`, so it can show live CPU, memory and players before the overseer changes.
The catch is that nothing is recorded while the manager is closed. The overseer's recording replaces it in
phase 1, and the screens stay the same.
