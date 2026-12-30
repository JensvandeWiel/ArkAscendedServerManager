## v0.9.0

### Feature

- drive server tabs and 9 option tabs lazily from server-config-ui.json ([fa2e603](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/fa2e603))
- add injectable core services, app-api DTOs, and generated option schema ([6a96ec8](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/6a96ec8))

### Fix

- address review of the app-api split ([ad5a099](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ad5a099))
- address review findings for install, schema, search and persistence ([1050216](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/1050216))
- serialize rustup setup and check configured toolchain ([6f1d908](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/6f1d908))

### Chore

- remove stale SteamCMDNet entry from core detekt baseline ([89a29a9](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/89a29a9))
- harden guardrails, split modules, add tests, and adopt kotlin-steamcmd 0.3.1 ([d306d29](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d306d29))

### None

- test(architecture): ratchet remaining ui imports from core ([c1d6ca2](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/c1d6ca2))
- style: format guard verifier ([2264860](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/2264860))
- style: format option schema builder with ruff ([365bc66](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/365bc66))

## v0.8.1

### Fix

- bundle Skiko native runtime libraries in packaged Windows builds so the app launches again after updating
- verify packaged Windows builds contain Skiko natives and the bundled JVM before publishing
- keep release notes and artifact paths compatible with download-artifact v8
- use current Nucleus setup inputs in the release workflow

### Notes

- Users who installed the broken 0.8.0 build must install v0.8.1 manually once; after that, in-app updates continue normally.
- Back up your saves and configs before updating.

## v0.8.0

### Feature

- add ASA table editors, searchable class catalogs and inisaur 0.6.0
- add global option search palette with jump-to and highlight
- add Chat & HUD, Structures & Items, Admin & Security, and Advanced & Launch tabs
- extend Environment, Players, Rules (offline PvP, decay, leveling) and Dinos (breeding, tame limits, cryo)
- add official map picker and ActiveMapMod
- add release candidate update channel
- always mirror `ActiveMods` to `-mods`
- add settings verification tooling and expand core, UI, and native test coverage

### Fix

- restore Overseer log capture with portable-pty
- bundle Skiko native runtime libraries in packaged Windows builds
- use full build version for update checks
- correct Overseer version checks and AsaApi display version
- bound textarea size inside vertically scrollable tabs
- validate URLs, cover existing I/O, and store mods in `ActiveMods`
- correct ASA defaults

### Notes

- Coming from a 0.8.0 RC? Install v0.8.0 directly from the GitHub release; the in-app updater may not treat the final build as newer. Future updates continue normally.
- Back up your saves and configs before updating.

## v0.8.1-rc1

### Fix

- use full build version for update checks ([bb42608](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/bb42608))

### Chore

- update changelog for v0.8.0-rc6 ([77737b4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/77737b4))


## v0.8.0-rc6

### Feature

- finish table gaps and table UX ([9692c46](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/9692c46))

### Chore

- update changelog for v0.8.0-rc5 ([4ecfcb3](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/4ecfcb3))


## v0.8.0-rc5

### Feature

- scroll to and highlight searched options ([9201b54](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/9201b54))

### Chore

- update changelog for v0.8.0-rc4 ([cd27a3e](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/cd27a3e))


## v0.8.0-rc4

### Feature

- add global option search palette ([46ecc6e](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/46ecc6e))

### Chore

- update changelog for v0.8.0-rc3 ([1e96ad7](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/1e96ad7))


## v0.8.0-rc3

### Fix

- restore Overseer log capture with portable-pty ([f6f4653](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f6f4653))

### Chore

- update changelog for v0.8.0-rc2 ([c0cac6e](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/c0cac6e))


## v0.8.0-rc2

### Feature

- always mirror ActiveMods to -mods ([9e4801e](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/9e4801e))

### Fix

- correct Overseer version checks and AsaApi display version ([f1ed7fd](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f1ed7fd))
- bound textarea size inside vertically scrollable tabs ([4382d7d](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/4382d7d))

### Chore

- update changelog for v0.8.0-rc1 ([0598f7d](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/0598f7d))


## v0.8.0-rc1

### Feature

- add ASA table editors, catalogs and inisaur 0.6.0 ([59b0a4a](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/59b0a4a))
- add release candidate update channel ([687f8f4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/687f8f4))
- extend Environment and Players ([be051d4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/be051d4))
- extend Rules with offline pvp, decay and leveling ([50a0425](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/50a0425))
- add dino breeding, tame limits and cryo settings ([0b1b647](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/0b1b647))
- add official map picker and ActiveMapMod ([e4c5c39](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e4c5c39))
- add Advanced & Launch tab ([9108f5d](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/9108f5d))
- add Admin & Security tab ([06076c4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/06076c4))
- add Structures & Items tab ([39bdfb6](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/39bdfb6))
- add Chat & HUD tab ([8b01bb1](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8b01bb1))
- compare the legacy manager as a third source ([37e046b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/37e046b))
- audit all 554 options and reconcile implemented flags ([61f5d72](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/61f5d72))
- add wiki option scraper and refresh ASA options ([9058f94](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/9058f94))

### Fix

- validate URLs, cover existing I/O and add mod mirror ([74da262](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/74da262))
- correct ASA defaults and store mods in ActiveMods ([cd40314](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/cd40314))

### Chore

- mark Environment and Players options implemented ([7dfb837](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/7dfb837))
- mark Rules P0/P1 options implemented ([3e764ef](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/3e764ef))
- mark dino P0/P1 options implemented ([8061f7e](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8061f7e))
- mark ActiveMapMod implemented ([114eaee](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/114eaee))
- mark Advanced & Launch options implemented ([fcdfdc0](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/fcdfdc0))
- mark Admin & Security options implemented ([a667e2d](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a667e2d))
- mark Structures & Items options implemented ([497ee00](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/497ee00))
- mark Chat & HUD options implemented ([55799aa](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/55799aa))
- point add-options skill at the option scraper ([8041a13](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8041a13))
- update changelog for v0.7.2 ([2ec5edd](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/2ec5edd))
- add nuget configuration and setup step in release workflow ([ae560bc](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ae560bc))
- update changelog for v0.7.2 ([ee605cc](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ee605cc))
- update changelog for v0.7.1 ([3e9271f](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/3e9271f))

### None

- ci: authenticate GitHub Packages dependency resolution ([5369d29](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/5369d29))
- ci: skip overseer checksum when native build is excluded ([08779c8](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/08779c8))
- ci: add data pipeline and config tests ([0cce604](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/0cce604))


## v0.7.2

### Chore

- add nuget configuration and setup step in release workflow ([ae560bc](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ae560bc))
- update changelog for v0.7.2 ([ee605cc](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ee605cc))
- update changelog for v0.7.1 ([3e9271f](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/3e9271f))


## v0.7.1

### Fix

- Rollback portable-pty to 0.8.1 since it breaks console capture, investigation required ([365f28a](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/365f28a))

### Chore

- update changelog for v0.7.0 ([0cb1fcd](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/0cb1fcd))


## v0.7.0

### Feature

- add dino settings tab and related configuration options ([f729187](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f729187))

### Chore

- update changelog for v0.6.0 ([f53f40b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f53f40b))


## v0.6.0

### Feature

- add step to flatten artifacts directory structure in release workflow ([13b94b5](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/13b94b5))
- update AsaApiInstallManager to use new API URL and enhance version parsing ([11b0039](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/11b0039))
- add artifact verification step before release publishing ([500b18b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/500b18b))
- Add active event configuration with validation and UI support ([d035421](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d035421))

### Fix

- downgrade actions versions in release workflow and update artifact paths ([8b830de](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8b830de))
- update kotlin monorepo to v2.4.0 ([d86fb0a](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d86fb0a))
- update rust crate portable-pty to 0.9 ([34c0ec2](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/34c0ec2))
- update androidx.lifecycle to v2.10.0 ([1f51973](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/1f51973))
- update composemultiplatform to v1.11.1 ([71b4db0](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/71b4db0))
- update kotlinx-coroutines monorepo to v1.11.0 ([181018b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/181018b))
- update filekit to v0.14.2 ([9289f79](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/9289f79))
- update koin.bom to v4.2.2 ([62857ca](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/62857ca))
- update dependency io.github.oshai:kotlin-logging-jvm to v8.0.4 ([274995c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/274995c))
- update dependency org.jetbrains.kotlinx:kotlinx-serialization-json to v1.11.0 ([c477747](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/c477747))
- update dependency com.github.oshi:oshi-core-ffm to v7.3.2 ([4994a23](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/4994a23))
- update nucleus to v1.15.7 ([feabedc](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/feabedc))
- update dependency io.github.z4kn4fein:semver to v3.1.0 ([9e1c0b5](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/9e1c0b5))
- update ktor monorepo to v3.5.1 ([c4e908b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/c4e908b))
- update jewel to v0.37.0-262.4852.51 ([cf85541](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/cf85541))
- update JNA dependencies and configure Java toolchain version ([d9d2d61](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d9d2d61))
- update oshi to v7 ([e4550c7](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e4550c7))
- update dependency org.slf4j:slf4j-api to v2.0.18 ([cc8299d](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/cc8299d))
- update dependency net.java.dev.jna:jna-jpms to v5.19.1 ([f0445c4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f0445c4))
- update logback monorepo to v1.5.37 ([15f0369](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/15f0369))
- update dependency com.jetbrains.intellij.platform:icons to v261.26222.72 ([1902941](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/1902941))
- update dependency org.flywaydb:flyway-core to v12.10.0 ([c0c76ae](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/c0c76ae))
- update exposed to v1.3.1 ([bf100bf](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/bf100bf))

### Chore

- Modify release.yml to upload NSIS artifacts ([5ac23d3](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/5ac23d3))
- update changelog for v0.6.0 ([ff151ab](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ff151ab))
- update changelog for v0.6.0 ([b399cea](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/b399cea))
- clean up CHANGELOG by removing outdated entries for v0.6.0 ([eae4696](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/eae4696))
- update changelog for v0.6.0 ([a7d9afd](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a7d9afd))
- update changelog for v0.6.0 ([1548bfc](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/1548bfc))
- update github artifact actions ([022c189](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/022c189))
- update actions/configure-pages action to v6 ([d7f9a90](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d7f9a90))
- update actions/checkout action to v7 ([7a8e153](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/7a8e153))
- update actions/deploy-pages action to v5 ([ffa9ba3](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ffa9ba3))
- update actions/upload-pages-artifact action to v5 ([a3e1dcd](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a3e1dcd))
- update composehotreload to v1.1.1 ([c647ba8](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/c647ba8))
- update gradle to v9.6.1 ([7c891bc](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/7c891bc))
- update changelog for v0.5.3 ([d10611c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d10611c))

### None

- Clean up CHANGELOG by removing v0.6.0 entries ([de14793](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/de14793))
- Update release workflow to flatten artifacts directory ([24afa60](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/24afa60))
- Add renovate.json ([f753314](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f753314))


## v0.5.3

### Fix

- Server not allowed to install/update when not installed yet ([3175292](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/3175292))

### Chore

- update changelog for v0.5.2 ([8f1497c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8f1497c))


## v0.5.2

### Feature

- Add update status tracking for game, API, and overseer with UI enhancements ([a84c518](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a84c518))

### Fix

- Improve current build retrieval by handling missing manifest file gracefully ([a97db72](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a97db72))
- Enhance startup script parsing to support quoted strings and flexible argument indexing ([354382c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/354382c))

### Chore

- update changelog for v0.5.1 ([083f62a](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/083f62a))


## v0.5.1

### Fix

- Use self-hosted version of steamcmd api for better stability and less aggressive caching ([eeeb7c5](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/eeeb7c5))

### Chore

- update changelog for v0.5.0 ([d27ffb3](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d27ffb3))


## v0.5.0

### Feature

- Enhance player base and per-level stat multipliers with additional options and UI components ([fc17e35](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/fc17e35))
- Add base level player multipliers ([895d0b7](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/895d0b7))
- Add global player multipliers ([fc4afda](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/fc4afda))
- Add player settings tab and related UI components ([17fe524](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/17fe524))
- Added tribewar and alliance options ([ef2d751](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ef2d751))
- Add new server configuration options and ini skill ([e0cf986](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e0cf986))

### Fix

- Typo in skill ([459a0a4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/459a0a4))

### Chore

- Add wiki extracted options ([b5b27c1](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/b5b27c1))
- update changelog for v0.4.0 ([a5599b5](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a5599b5))


## v0.4.0

### Feature

- Implement update checking for server installations and add related UI elements ([83f1209](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/83f1209))
- Add Config text Editor ([045f206](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/045f206))

### Fix

- Keep config editor ini errors visible indefinitely ([96dd275](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/96dd275))
- Manager still sending webhook events even if the global setting is off ([24ce1b3](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/24ce1b3))

### Chore

- Show hint to save server profile after config application ([5c11d0c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/5c11d0c))
- Show outline when files are edited ([e38fbc4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e38fbc4))
- update changelog for v0.3.2 ([4648c76](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/4648c76))


## v0.3.2

### Fix

- Installer installing in dir before space instead of the full correct dir ([bbbc980](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/bbbc980))

### Chore

- update changelog for v0.3.1 ([3762eea](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/3762eea))


## v0.3.1

### Fix

- Log watcher not updating when server installation location changes ([73ce71b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/73ce71b))
- Server not starting with spaces in installation location ([f3ba62f](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f3ba62f))

### Chore

- update changelog for v0.3.0 ([2f37fc9](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/2f37fc9))


## v0.3.0

### Feature

- add environment tab with advanced server environment and XP multipliers ([6dd8f98](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/6dd8f98))
- add server cloning functionality with UI integration ([45d4d9a](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/45d4d9a))
- add Discord webhook integration for server power state updates ([ed53e4c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ed53e4c))
- add automatic server restart after crash with management tab UI ([2eac5dd](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/2eac5dd))
- add server power controls and status indicators to server list ([a74b9d9](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a74b9d9))

### Chore

- update changelog for v0.2.0 ([98830e9](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/98830e9))


## v0.2.0

### Feature

- add server locale and extra server options fields to general tab ([0c47061](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/0c47061))
- Add FormToggleableNullableTextField and improve dynamic config URL field UX ([0e7bed1](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/0e7bed1))
- Add custom live tuning field ([420be00](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/420be00))
- Add banlist and custom dynamic config options ([47ab057](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/47ab057))

### Fix

- Typo in changelog generator ([e4ffc7c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e4ffc7c))

### Chore

- update changelog script to support 'feature' and 'refactor' types ([e8fa0a0](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e8fa0a0))
- update changelog for v0.1.0 ([e6d833e](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e6d833e))


## v0.1.0

### Feat

- Implement cluster management functionality ([ea23f31](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ea23f31))

### Chore

- Localize new strings ([9b3cb19](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/9b3cb19))
- Make cluster directory override to base data path since ark servers already create clusters/<id> structure inside override ([a80f065](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a80f065))
- Backfill changelog ([e4d377c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e4d377c))
- Remove stale changelog ([d5df677](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d5df677))

### None

- feature: Add Tribute expiry settings ([1ccacbb](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/1ccacbb))
- feature: Add Tribute upload/download settings ([52608e9](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/52608e9))
- refactor: Place servers in servers directory by default ([56e4203](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/56e4203))


## v0.0.0

### Feat

- add overseer installation checks and version retrieval ([22341a0](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/22341a0))
- add Rust build versioning support ([8cb0026](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8cb0026))
- enhance documentation and build profiles with additional resources and variables ([03fcbe1](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/03fcbe1))
- add GitHub Actions workflow for building and deploying documentation ([3e80e4a](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/3e80e4a))
- add logging for log watcher initialization and error handling in ServerComponent ([ae0ef7b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ae0ef7b))
- add native resource generation and improve search path resolution in CoreNativeBindings ([b79d32e](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/b79d32e))
- add initial documentation files for Ark Ascended Server Manager with getting started page ([99236eb](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/99236eb))
- add initial documentation files for Ark Ascended Server Manager with getting started page ([14eb0aa](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/14eb0aa))
- enhance changelog generation with new script and improved heading detection ([bf53f6b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/bf53f6b))
- enhance error handling and logging in ui module ([d44b250](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d44b250))
- add agent and copilot instructions documentation ([8f9cc15](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8f9cc15))
- implement server import functionality ([33ca3c4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/33ca3c4))
- add server deletion ([14d9510](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/14d9510))
- add RCON server game log buffer setting ([4596559](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/4596559))
- implement update checking and downloading functionality ([ffe8158](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ffe8158))

### Fix

- correct syntax error in changelog script and update release process to use pre-generated changelog ([c0ced9b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/c0ced9b))
- update changelog script to include 'docs' in allowed types and improve Getting Started recommendations ([6d60a40](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/6d60a40))
- update copyright year in LICENSE file to 2026 ([8e70281](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8e70281))
- update changelog generation logic to ensure correct reference points ([3208805](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/3208805))
- prevent changelog generation for the same tag ([69e8740](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/69e8740))
- preserve previous state during polling to avoid stop->start flip ([122a201](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/122a201))
- adjust dialog size and update download progress format in update notifications ([2514693](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/2514693))
- Mark generateBuildInfo task as not compatible with configuration cache ([a2a04ef](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a2a04ef))

### Chore

- update changelog for v0.0.0 ([5ec2c4e](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/5ec2c4e))
- configure git user for GitHub Actions ([2a0a710](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/2a0a710))
- update external docs link ([78ed4d3](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/78ed4d3))
- Prepare for release ([13a0ba2](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/13a0ba2))
- Use fork of ASA Api to use shutdown hang fix ([e85bab5](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e85bab5))
- unify build and publish release metadata resolution ([98b5fef](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/98b5fef))
- Update release asset paths in workflow configuration ([45a23b0](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/45a23b0))
- Add GITHUB_USERNAME environment variable to release workflow ([39be1b8](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/39be1b8))
- Prepare for release ([e0c8637](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e0c8637))
- Add skills ([efe59a1](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/efe59a1))

### None

- fixed autosaveperiod and added idle player kick ([4e8e729](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/4e8e729))
- Add Message of the Day to server configuration ([f4e42b3](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f4e42b3))
- Refactor server screen layout to improve button arrangement and update startup progress format ([d2fd107](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d2fd107))
- Add todo items for fixing overseer launching and ASA API exit issues ([41b5c12](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/41b5c12))
- Add session settings to GameUserSettings, enhance validation, and update server initialization ([291df90](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/291df90))
- Add GameUserSettings support to server ([aa8eb13](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/aa8eb13))
- Add log file watching feature and update UI to display server logs, also localize strings ([1190057](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/1190057))
- Refactor package structure by renaming manager support classes to managers for better organization ([118d841](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/118d841))
- Rename RCON client and related classes to ArkRcon, update configurations and exceptions, and implement power management features for server control ([579af9b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/579af9b))
- Update executable name for overseer in startup script generation ([43210fb](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/43210fb))
- Add overseer for outputting ark server log ([f3a498c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f3a498c))
- Implement Source RCON client with authentication and command execution ([229b0d3](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/229b0d3))
- Revamp rust config support for future ([8f131e4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8f131e4))
- Add startup script creation ([8d2eb7b](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/8d2eb7b))
- Added slots setting ([a1c76bf](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a1c76bf))
- Added required startup settings ([c385c38](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/c385c38))
- Moved settings to json column so we dont need to make a migration for each field ([e7f6b0c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/e7f6b0c))
- Add asa api installation, managing and ui ([d410784](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d410784))
- Add enable asa api option (not working yet since it does not get installed yet) ([6e037ac](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/6e037ac))
- Add server version management and installation status updates ([89983e1](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/89983e1))
- Add readme and developer setup documentation for local environment configuration ([23072cd](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/23072cd))
- Add Rust integration with native library bindings and version retrieval ([5f80b71](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/5f80b71))
- Add installation functionality and use localized strings ([233d490](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/233d490))
- Change label position in FormField component to above ([f6de877](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/f6de877))
- Add toast notifications for settings save errors and SteamCMD path changes ([d410960](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/d410960))
- Update isDirty method to include steamCmdPath comparison ([67c9cf1](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/67c9cf1))
- Add SteamCMD integration with settings management and UI updates ([9d441dd](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/9d441dd))
- Add .env.example for local credential configuration and update Gradle ([60e599c](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/60e599c))
- Refactor server management components with validation and UI updates ([42a8142](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/42a8142))
- Add tab navigation for server details with info and profile views ([28b06e4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/28b06e4))
- Add server management features with UI components and data handling ([ae57a17](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/ae57a17))
- Add inline toast notifications ([18f9e19](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/18f9e19))
- Add settings management and form field component ([682e75a](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/682e75a))
- Add Initial server creation placeholding ([05951be](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/05951be))
- Add database support with H2, Flyway migration, and startup sequence handling ([a122193](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a122193))
- Refactor package structure and update logging configuration and added simple servers page ([a4f5734](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/a4f5734))
- Add spacing between sidebar buttons ([041d293](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/041d293))
- Implemented basic screen navigation ([57092f4](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/57092f4))
- Improve theming and layout ([3c7f1a9](https://github.com/JensvandeWiel/ArkAscendedServerManager/commit/3c7f1a9))

