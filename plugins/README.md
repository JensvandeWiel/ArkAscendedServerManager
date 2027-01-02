# AASM RCON Plugin (C++ / CMake / AsaApi)

Optional **AsaApi** C++20 plugin built with **CMake** and wrapped in the `:plugins` Gradle subproject.
Layout matches `JensvandeWiel/ASA-ServerAPI-cmake-example`.

## Structure

- `ServerAPI/` — git submodule tracking `https://github.com/ServersHub/ServerAPI` (updated automatically by Renovate via `git-submodules.enabled: true`).
- `Core/` — pure C++20 protocol library (`aasm_rcon_core`): JSON escaping, command parsing, EOS ID / tribe ID / coordinate validators, and response builders (no AsaApi/Unreal dependency).
- `Tests/` — CTest suite (`aasm_rcon_core_tests`).
- `Plugin/main.cpp` — AsaApi DLL entrypoint.
- `PluginInfo.json` — AsaApi plugin manifest (copied next to `AasmRcon.dll` on build).

## Supported JSON-over-RCON commands (`protocol: 1`)

- `aasm.ping` — plugin version, protocol version, and command list (capability handshake)
- `aasm.server` — map name, online/max players, day number, FPS
- `aasm.players` — online players with EOS ID, character name, player ID, tribe ID/name, position
- `aasm.player <eosId>` — single online player snapshot
- `aasm.tribes` — online tribes with online member count
- `aasm.bans` — server ban list (stub returning `not_implemented` until wired)
- `aasm.whisper <eosId> <message>` — private message to an online player
- `aasm.teleport <eosId> <x> <y> <z>` — teleport an online player
- `aasm.killplayer <eosId>` — suicide/kill an online player character
- `aasm.kick <eosId> [reason]` — kick player
- `aasm.ban <eosId> [reason]` — ban player
- `aasm.unban <eosId>` — unban player
- `aasm.destroy_tribe_dinos <tribeId>` — stub returning `not_implemented` until wired
- `aasm.destroy_tribe_structures <tribeId>` — stub returning `not_implemented` until wired

## Gradle tasks

```powershell
# Configure, build, and test aasm_rcon_core (and AasmRcon.dll once out_lib/AsaApi.lib exists)
./gradlew :plugins:build

# Build the full AsaApi plugin DLL against a custom ServerAPI checkout
./gradlew :plugins:build -PasaApiDir=C:\path\to\ServerAPI
```

Initialize the submodule on a fresh clone with:

```powershell
git submodule update --init --recursive
```
