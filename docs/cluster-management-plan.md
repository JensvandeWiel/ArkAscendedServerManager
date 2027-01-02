# Cluster management plan

Goal: manage a cluster as one thing (settings, access lists, players, transfers), with each server still able to
differ where that is intended.

## 1. What is broken today

Found in the code and in the files on disk on 2027-01-02.

| # | Problem | Effect |
|---|---------|--------|
| 1 | `GameUserSettings.kt` defaults `NoTributeDownloads` and all six `PreventUpload*`/`PreventDownload*` to `true`. The wiki lists `False` for all of them. Both installed servers have them `True` on disk. | No transfers at all. Main cause. |
| 2 | Every new server gets the same ports (game 7777, query 27015, RCON 27020) and nothing checks for clashes. | Cluster members cannot run side by side, so there is nowhere to transfer to. The RCON console of one server can reach another. |
| 3 | `-ClusterDirOverride` is written into `startup.bat` without quotes. | A data path with a space breaks the launch line. |
| 4 | The default data path is stored as `C:\\aasm` with doubled backslashes (`V0.2` migration). | Windows tolerates it; path comparisons do not. |
| 5 | `clusterId` and `clusterDirOverride` are copied into each server when it joins a cluster. | They go stale when the data path changes, and can disagree with the cluster the server is shown in. |
| 6 | Importing a server links a cluster only when its `clusterid` is a UUID. | An existing cluster named e.g. `mycluster` is silently not recognised. |
| 7 | Transfer settings, mods and versions can differ between members with no warning. | Transfers fail or lose items with no visible reason. |

## 2. Design

### 2.1 The cluster owns what is shared

A cluster gets:

- **Identity:** name, cluster ID (generated, but editable so existing clusters can be adopted) and data folder.
- **Shared settings:** a chosen set of settings with their values.
- **Transfer policy:** what may be uploaded and downloaded, expiry times, slot limits.
- **Access lists:** admins, join-when-full, exclusive whitelist, bans.

A member's effective configuration is its own settings with the cluster's shared values on top. A server may
override a shared setting, but is warned when it does: on the field itself, before saving, and in the health
check for as long as the override stands. "Use cluster value" removes it. Saving the cluster writes the result into every
member's `GameUserSettings.ini`, `Game.ini` and `startup.bat`, and running members show "restart to apply"
(this already exists).

Cluster ID and folder are no longer stored per server: the launch line derives them from membership.

This reuses the setting catalogue and selection logic of the existing "copy settings" feature (`CopyPlan.kt`).
The difference is that copying happens once, while sharing stays in force.

### 2.2 Access lists

The manager holds the lists and writes the files. There is a global list of each kind that applies to every
server, and each cluster can override it:

- **Add:** an entry that applies to this cluster only.
- **Exclude:** a global entry that does not apply to this cluster, for example a globally banned player who is
  allowed on one test cluster. This is warned about in the same way as a setting override.

A server gets: global entries, minus the cluster's exclusions, plus the cluster's additions. Servers outside a
cluster get the global lists.

| List | Delivered by | Live change |
|------|--------------|-------------|
| Admins | `ShooterGame/Saved/AllowedCheaterAccountIDs.txt`, one EOS ID per line | Server re-reads on `UpdateAllowedCheatersInterval` (to verify) |
| Join when full | `ShooterGame/Binaries/Win64/PlayersJoinNoCheckList.txt` | RCON `AllowPlayerToJoinNoCheck` / `DisallowPlayerToJoinNoCheck` |
| Whitelist only | `PlayersExclusiveJoinList.txt` in the same folder, plus `-exclusivejoin` | Restart |
| Bans | RCON `BanPlayer` for running servers | Stopped servers: see open question 3 |

Before the first write, existing file contents are imported, so nothing entered by hand is lost.

### 2.3 Cluster-wide players

The `players` table becomes the one player list. Per player: name, EOS ID, implant ID per server, last server and
time seen, notes, and the admin / whitelist / ban marks. A cluster view shows who is online on which map and
offers kick, ban, message and broadcast across members.

Implant IDs are per character, so the current single `player_id` column has to become one per server.

### 2.4 Health check

One list of problems per cluster, each with a fix button:

- transfers blocked by a setting
- port clash between any two servers
- members with different cluster ID or folder, or folder missing or not writable
- different mod lists or game versions
- startup script out of date, or restart pending
- admin password empty or RCON off

## 3. UI

The Clusters page opens a cluster with a vertical side list, like the Console:

- **Overview:** members with state and players, health check, start / stop / update all.
- **Shared settings:** pick settings to share, set values, see which members override them.
- **Transfers:** the existing upload/download table, applied to the whole cluster.
- **Players and access:** player list with admin / whitelist / ban switches, and who is online where.
- **Chat:** combined chat of all members, and broadcast.

rui components throughout; dialogs are windows.

## 4. Phases

Each phase is usable on its own.

**Phase 0: stop the bleeding**
- Change the transfer defaults to `false` for new servers.
- For existing servers, show "transfers are blocked" with an "Allow transfers" button. Do not change them silently.
- Assign free ports on create, clone and import; warn about clashes on existing servers.
- Quote the cluster folder and fix the doubled backslashes (migration).
- Back up the manager database before migrations and keep the last few copies.
- Tests: defaults, launch line with a spaced path, port assignment, migration.

**Phase 1: cluster as the source of truth**
- Cluster ID and folder on the cluster; derive the launch arguments; adopt non-UUID IDs on import.
- Health check with fixes.
- Tests: launch line per member, import, each health rule.

**Phase 2: shared settings**
- Storage, overlay, per-server overrides, write-through and the Shared settings and Transfers pages.
- Tests: overlay and override rules, INI round trip keeps unknown keys.

**Phase 3: access lists and players**
- Admin, join-when-full and whitelist files with import; ban sync; cluster player list.
- Tests: file round trip, import, RCON commands against the fake server.

**Phase 4: cluster operations**

- Combined chat and broadcast.
- Rolling restart and update with in-game warnings.
- Scheduled saves and backups of worlds and the cluster folder.

## 5. To verify on a real server

1. A transfer of survivor, item and dino between two maps after phase 0.
2. Whether the admin list is re-read without a restart, and whether the join lists react to the RCON commands.
3. Where ASA keeps its local `BanList.txt` and its line format (not documented on the wiki).
4. That `KickPlayer` and `BanPlayer` accept EOS IDs.

## 6. Decisions

Made on 2027-01-02:

- Servers may override shared settings, with a warning.
- Access lists are global, with per-cluster overrides.
- Clusters are on one machine for now. Multi-machine comes later (section 7).

Still open:

- Bans for stopped servers: apply automatically when a server next starts (proposed), write the ban file directly
  once its format is verified, or host a `BanListURL`?

## 7. Later: clusters across machines

Not part of the phases above. The idea is a managed service that syncs the cluster data between machines through
a database, so that users do not need S3 or a network share.

Rough shape: each machine keeps its own cluster folder; the manager watches it, sends changed files to the
service, and writes what other machines sent.

The main risk is that transfer data is player progress. A player who joins the other map before the file has
arrived, or two machines writing the same file, can lose or duplicate characters, dinos and items. This needs an
investigation of its own first: what ARK writes and when, whether files are safe to copy while open, how quickly a
sync must finish, and what to do when the service cannot be reached.

What phases 1 to 3 should do so this stays possible:

- Keep the cluster folder a per-machine setting, not part of the cluster's identity.
- Give clusters, shared settings and list entries stable IDs and a last-changed time.
- Do not assume that every member is on this machine in the cluster model.

## Sources

- https://ark.wiki.gg/wiki/Server_configuration: transfer option defaults, `-clusterid`, `-ClusterDirOverride`,
  admin and player list files. The cluster and list details came from a summary of that page, so treat them as
  unverified until tested.
