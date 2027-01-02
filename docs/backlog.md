# Backlog

Open work that has a design decision or a known risk behind it. Everything else is in the code or its issues.

## To verify on a real server

- A transfer of survivor, item and dino between two cluster maps.
- Whether the admin list is re-read without a restart, and whether the join lists react to the RCON commands.
- Where ASA keeps its local `BanList.txt` and its line format.
- That `KickPlayer` and `BanPlayer` accept EOS IDs.
- `ActiveMapMod` with a modded map.
- The `-exclusivejoin` player list file.

## Open decisions

- Bans for stopped servers: apply when the server next starts (proposed), write the ban file once its format is
  verified, or host a `BanListURL`.

## Monitoring

Live players, CPU and memory are read by the manager while it is open. Not built:

- The overseer runs every server and records CPU, memory, players and network to
  `logs\metrics\YYYY-MM-DD.jsonl`, which the manager follows with its file watcher. No ports are opened.
- Network per server needs the ETW provider `Microsoft-Windows-Kernel-Network` and membership of Performance
  Log Users. Not verified that this works without elevation, so prove that first.
- Import then has to read `--server` from `startup.bat` to recognise ASA API servers.

## Clusters across machines (out of scope for now)

Syncing transfer data between machines risks losing or duplicating player progress, so it needs its own
investigation first. Keep the cluster folder a per-machine setting and do not make it part of the cluster's
identity.
