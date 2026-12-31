# Plan: move AASM's UI to rui Compose

Written 2026-12-31 against `origin/master` `a48abca` and rui `c0933d8` (public mirror `e7acb8e`).
`:app-api` (PR #234) is merged. Local `master` is two commits behind `origin/master`.

## Decisions taken

| Question | Decision |
|---|---|
| Scope | Port only. Same screens and flows. The UX proposal gets its own plan later. |
| Sliders | rui gets a `Slider`. |
| Delivery | One cut-over: `feat/rui`, one PR per phase into it, merged to `master` when Jewel is gone. |
| CI before Maven Central | Gradle fetches the public mirror at a pinned commit. No edit to `tests.yml`. |

| License | GPL-3.0-only with a section 7 exception for rui, and a CLA (see [License and CLA](#license-and-cla)). |
| Accent color | AASM's current blue; set both `accent` and `accentForeground` (R4). |
| Font | rui's Inter; drop Nunito (R7 accepted). |
| Control size | `Sm` in option tabs and tables; confirm on one real tab at the start of Phase 4. |
| Desktop notifications from toasts | off during the port. |
| Nucleus 2.5.18 | its own PR to `master`, released as an rc to test updating. |
| rui work order | `Slider` (R1) and lazy-list scrollbar (R2) first, then dialog size (R3) and accent contrast (R4). |

## Compatibility

| | AASM | rui | Result |
|---|---|---|---|
| Kotlin | 2.5.0 | 2.5.0 | same |
| Gradle | 9.9.4 | 9.9.4 | same |
| JDK | 25 toolchain | 21 toolchain | 25 reads 21 bytecode. Building rui from source also needs a JDK 21 (found or downloaded by the foojay plugin AASM already has). |
| Compose Multiplatform | 1.13.0 | 1.14.0-alpha01 | AASM must go up. Releases then ship an alpha Compose. |
| Skiko | 0.156.1 | 0.158.0 (from Compose) | bump the pin |
| Nucleus | 1.15.7 `io.github.kdroidfilter` | 2.5.18 `dev.nucleusframework` | **clash**, see below |

**Nucleus clash.** The packages differ, but both generations ship `nucleus_windows_decoration.dll` and
`nucleus_layout_direction.dll` at the same classpath path. Only one copy loads, so the other window implementation will
likely fail with `UnsatisfiedLinkError` (inferred, not run). Move all of Nucleus to 2.5.18 first. Updater, dark-mode,
system-color, the Jewel window and the Gradle plugin all exist at 2.5.18.

### Tested in a throwaway checkout

`origin/master` plus the mirror as a composite build, on Compose 1.14.0-alpha01 and Skiko 0.158.0:

- `:ui:test` passes, and the build also works with the configuration cache on.
- rui renders in `ImageComposeScene`. A rui `Dialog` renders there as an overlay.
- Jewel 0.43 controls and a rui button render in the same scene.

**Not tested:** a real window, the NSIS package, the updater, a CI runner, a machine without an Android SDK, and your
rui checkout itself (the test used the mirror).

## The current UI kit

The UI is Jewel (49 of 87 `ui` Kotlin files import it) with a Nucleus Jewel window. Jewel goes completely:
`jewel-*`, `nucleus.decorated-window-jewel`, `intellij-icons`, `theme/Theme.kt`, `utils/AccentButtonColors.kt`,
`utils/IslandsComponentStyling.kt` and the JetBrains repositories in `settings.gradle.kts` if nothing else needs them.

`:app-api`, `:app-core`, `:core`, the Decompose components and the models stay as they are.

## Getting rui into the build

### Until Maven Central has it

`settings.gradle.kts` picks the source, in this order:

1. `-PusePublishedRui`: no included build.
2. `-PruiDir=<path>`: that folder.
3. `../rui/packages/compose`, if present and `-PruiFromMirror` is not set.
4. Otherwise clone `https://github.com/JensvandeWiel/rui-compose.git` into `.gradle/rui-compose/<sha>` and check out
   `ruiMirrorRef`, a full 40-character SHA in `gradle.properties`.

The fetch runs in a Gradle `ValueSource` (configuration-cache safe), fetches exactly the pinned SHA into a temporary
folder that is renamed when complete. `tests.yml` and `release.yml` need no change. The mirror is public, so no secret
is needed.

- The mirror only appends commits (`.woodpecker/mirror-compose.sh`), so a pinned SHA stays reachable.
- A local checkout can be ahead of the pin, and the mirror's SHAs differ from rui's, so nothing detects that. Run
  `-PruiFromMirror` before each PR.
- A rui change reaches AASM's CI only after it is pushed to rui `master` and mirrored. Then bump the pin.

### Switching to the published version

Declare `rui = "<version>"` in `libs.versions.toml` from the first day and use `libs.rui`, `libs.rui.window` and
`libs.rui.markdown`. The included build replaces them by coordinates.

1. Tag rui `v<x>+compose` at or after the pinned commit. Publish the upload by hand in the Central portal (the mirror
   uploads as `USER_MANAGED`).
2. Set `rui = "<x>"`. Delete the included-build block and `ruiMirrorRef`.
3. Verify on a clean CI run with `--refresh-dependencies`: `:ui:dependencies` shows `com.rotaros:*` from Maven Central,
   then tests and a packaged smoke test.

This does not block the cut-over. AASM can release from the pinned mirror.

## Screen map

| AASM today | rui | Notes |
|---|---|---|
| `Main.kt`: `JewelDecoratedWindow`, title bar, gradient | `RuiWindow` + `AppShell`, whose top bar is the title bar; name in `topbarStart`, logo in `header` | get the AWT window from `LocalAwtWindow`; replaces `LocalAppWindow` |
| `RootScreen` icon rail | `AppShell` sidebar with `SidebarToggle` in the footer, as in the gallery | Info and Settings are `SidebarItem`s at the bottom, in `footer` |
| `components/Card` (page frame) | the `AppShell` page panel | delete |
| `StartupDialogs` (progress, update, download, error) | a small `RuiWindow` per state: `Progress`, `Button`, `Alert` | there is no main window yet |
| `ConfirmationDialog` | `AlertDialog` (`danger` for deletes) | |
| `InlineToastBanners`, `DomainEventUiBridge` | `ToasterState` + `Toaster` behind the same `ToastBannerManager` calls | `RuiWindow(notifications = false)` for parity |
| Servers list, `ServerCard` | `Card(onClick)`, `Badge` (word + tone), `Button`, `IconButton`, `EmptyState` | |
| Import server dialog | `Dialog` + folder field | |
| Clusters | `Card`, `Input`, `IconButton`, `AlertDialog` | |
| App settings | `Input`, folder field, `Select`, `Button` | |
| Info / changelog | `Image`, `Link`, `rui-markdown` `Markdown` | replaces Jewel markdown |
| Server header | `Heading`, `IconButton` + `Tooltip`, `Button` | |
| 14-tab `TabStrip` | `TabList` | scrolls sideways |
| Info tab status, install, power | own status cells with `Badge`, `Progress`, `Button` | |
| Info tab log tail | `LogView` over a `LogBuffer` fed from `component.logs` | `toolbar = false`; still cleared on stop |
| Schema tabs: 105 checkbox, 81 float + 17 int + 1 optional slider, 72 stat rows | `Checkbox`, new `Slider` + `NumberInput`, `Input`, `Textarea`, `Heading` in the lazy list | |
| General, Profile | `Input` (password transformation), `Select`, `Textarea`, `Slider` | |
| `FormPathField` | `Input` + "Browse" button, FileKit directory picker kept | rui's picker takes files only |
| Tables tab (`DataTable`, `RowActions`) | `DataTable` with custom `cell`s, `mobile = TableMobile.Scroll`, `pageSize` | rows need stable unique keys; duplicated rows are equal today |
| `ClassPickerDialog` | `Dialog` + `Input` + lazy list of `ListRow` | free text stays allowed |
| `OptionSearchDialog` (Ctrl+F) | same pattern as the class picker | |
| `optionSearchAnchor` highlight | same modifier, `RuiTheme.colors.accent` | |
| Config editor, two `TextArea`s | two `CodeEditor`s with `IniGrammar`, `compareTo` = saved text | `compareTo` replaces the warning outline |
| `PreviewWrapper` | `RuiTheme(colors = darkColors())` + background | |

Keep the `Form*` composables as AASM's own wrappers and replace only their insides. Call sites, the option search
index and `tools/audit-options.py` (both read UI source) then stay mostly untouched.

## Status

Phases 1 to 6 are done, one PR each: #237 (Nucleus, into `master`), then #238, #239, #241, #242, #243 and the cleanup,
stacked on `feat/rui`. Nothing is merged. Still open: Phase 7 (Maven Central), the license and CLA track, an update test
from an installed release, a hands-on pass of the real app, and retaking the Writerside images that are captures of the
real window.

## Found while executing

- Nucleus 2.5.18 keeps the installer's app id and GUID (compared with a package of `master`).
- Compose 1.14 splits Skiko's natives. Nucleus unpacks only `skiko-windows-x64.dll`, while the packaged launcher loads
  every Skiko native from the app folder, so hardware rendering would have failed in the installed app. The build now
  unpacks the ganesh and platform DLLs and `verifyPackagedSkikoRuntime` requires them.
- R1 and R2 are done in rui (`58e5e11`, `5a86453`), and R10 did not break the included build.

Follow the gallery for idiom: fields show their own `label`, `hint` and `error` (no tooltips for hints), sizes come from `rem`, and `Wordmark` is not used.

## Gaps and faults in rui

Nothing here is to be fixed from the AASM work. These are changes for the rui repo.

| # | Gap | Needed by |
|---|---|---|
| R1 | **No `Slider`.** Needs: float and integer values, range, steps, drag-finished, disabled, label, keyboard and screen-reader support, and room for a number field beside it that may hold values outside the range. | Phase 4, blocker |
| R2 | **No scrollbar for a lazy list.** `ScrollArea` takes only `ScrollState`; `LazyListState.position()` is internal. | Phase 4, blocker |
| R3 | **`Dialog` has no size or resizable option**, and its body scrolls as a whole, so a lazy list needs a fixed height. The pickers are 760 x 600 and resizable today. | Phase 5 |
| R4 | **`withAccent` keeps the old `accentForeground`**, so another accent can lose contrast. AASM can `copy()` both as a workaround. | Phase 2 |
| R5 | **Large controls, no compact density.** A `Md` control is 2.75rem and base text 16sp; `Sm` and `Xs` must be passed one by one. AASM shows about 230 options. | Phase 4, decide from screenshots |
| R6 | No folder picker. | workaround in AASM |
| R7 | `RuiTheme` takes no typography, so AASM's Nunito gives way to Inter. | accept or add |
| R8 | **`Wordmark` defaults to "rotaros"**, a trap for an app that may not use the name. Make `name` required. | avoid `Wordmark` |
| R9 | A source consumer configures the Android, iOS and gallery modules. Offer a desktop-only switch. | if Phase 1 CI shows it |
| R10 | Your checkout's `local.properties` has a macOS `sdk.dir`, which will likely break an included build on this PC (inferred). | before Phase 1 |
| R11 | README's Release section still describes only the Forgejo registry. | cosmetic |
| R12 | No screen reader has been tried (README). | risk |
| R13 | **`AppShell` always scrolls its page.** A screen with a lazy list or a pinned header needs a bounded height. AASM computes it from the shell's metrics (`SHELL_CHROME`), which breaks silently if rui changes them. Add an option for a page that does not scroll. | workaround in AASM |
| R14 | **`CodeEditor` is always 20rem high.** Its doc says the modifier can change that, but the height is set on an inner box. The config editor no longer fills the tab. | accept until fixed |

## Phases

Every phase ends with: `python tools/verify-guard-files.py`, `ruff` and the `tools` tests,
`python tools/audit-options.py --check` (0 action items), `ktlintCheck detekt`, all module tests, and for UI phases
offscreen screenshots in light and dark compared with a Jewel baseline, plus a run of the real app.

**Phase 0: baseline and rui work**
- Screenshot every screen, tab and dialog on current `master`, light and dark.
- In rui: R1 and R2 (then R3, R4). Push to rui `master` so the mirror has them.
- Fix R10.

**Phase 1: Nucleus 2.5.18, still on Jewel** (can go to `master` on its own)
- New group, plugin id and imports. Check the `kdroidFilter/Nucleus` actions in `release.yml` against the new
  packaging output.
- Verify: packaged NSIS installs, window and dialogs work, and **an installed current release updates to it**. Users who
  cannot update are the worst outcome of the whole plan.

**Phase 1b: wiring** (first PR into `feat/rui`)
- Composite/mirror logic, `ruiMirrorRef`, version catalog, Compose 1.14, Skiko 0.158.0. No screen changes.
- Verify: CI green with no local checkout; `verifyPackagedSkikoRuntime` and the `skiko-awt-runtime-all` exclusion still
  hold (1.14 adds `skiko-ganesh-awt` and `skiko-platform-awt`); tooltips, popups, text fields and FileKit work by hand.

**Phase 2: theme, window, shell, startup, toasts**
- `RuiTheme` follows the system theme (drop the dark-mode detector; check it switches live). Keep AASM's blue accent.
- `RuiWindow`, `AppShell`, sidebar, startup windows, `Toaster`. Unported screens sit in an `IntUiTheme` inside the shell.
- Branding: AASM name and logo only. Add a test that fails on `Wordmark(` or "rotaros" in `ui` sources outside imports.
- Verify: snap, maximize, multi-monitor, 125% and 150% scaling, minimum window size, every startup state
  (`-Dupdater.mode`), `ToastBannerManagerTest`.

**Phase 3: Info, app settings, clusters, servers, confirm and import dialogs**
- Verify: add, import, clone, start, stop, kill from the list; cluster create, rename, delete; settings save.

**Phase 4: form kit, schema tabs, General, Profile, option search**
- Needs R1 and R2. Port the `Form*` wrappers first, then the lazy list and search anchors.
- Verify: a Compose UI test per wrapper (value in, value out, disabled, out-of-range typing, decimals);
  `OptionSearch*` tests; search jumps to the right row on every tab; scroll speed on the longest tab.
  Set a value in each widget type, save, and compare the ini files and launch script with the same steps on `master`.

**Phase 5: Info tab, tables, catalog picker, config editor, server header and tabs**
- Verify: add, edit, duplicate, move, remove on every table, with identical rows; a few hundred rows stay usable;
  log view follows; config editor round-trip with a large real `Game.ini`, same result as on `master`.
- `CodeEditor` uses Ctrl+F itself, while `ServerScreen` takes Ctrl+F first with `onPreviewKeyEvent`. Let the editor
  win on the Config Editor tab.

**Phase 6: remove Jewel, tooling, docs**
- Delete the dependencies and theme files. No `org.jetbrains.jewel` import remains.
- Update `.agents/skills/update-docs`: `RuiTheme` wrapper; dialogs now render offscreen, so the inline-overlay
  workaround goes; frames may need several renders while fonts load.
- Regenerate the Writerside screenshots and GIF. Update the parity plan's Jewel mentions.
- Full pass of the real app, then merge `feat/rui` into `master`.

**Phase 7: Maven Central** whenever it is ready (steps above).

**Parallel track: license and CLA.** Must be on `master` no later than the merge of `feat/rui`, and before the first
release that contains rui.

## Risks

| Risk | Handling |
|---|---|
| Updater breaks across the Nucleus upgrade | Phase 1 upgrade test from the released installer; publish an rc first |
| Compose alpha and rui are young (unreleased, 9 desktop test files) | pin exactly; full manual pass; keep the last Jewel release downloadable |
| Option tabs become much taller or slower | judge at the start of Phase 4 with one real tab; R5 |
| `feat/rui` drifts from `master` | merge `master` in at least after every `master` PR that touches `ui/` |
| `DataTable` is not virtualised | paging; test the largest tables early in Phase 5 |
| `CodeEditor` is slow on large files | test a real large ini before porting the tab |
| R1 or R2 late | Phases 1 to 3 do not need them |

**Port only carries the known bugs over.** `docs/improvements.md` lists P0 data loss and unsafe stop. They are mostly
below the UI. Fix them on `master` on their own schedule; do not mix them into port PRs.

## License and CLA

This is not legal advice.

**Where it stands.** AASM is MIT. Commit authors are you (two addresses) and two bots, so you appear free to relicense.
The repo has 12 forks. Everything already published stays MIT for whoever has it. rui's license permits use for AASM
and for forks that still manage ASA servers, and distribution only as part of AASM.

**What the change must cover**
- `LICENSE`, and the version from which it applies (earlier ones stay MIT).
- A clear statement that rui is not under AASM's license, with rui's `LICENSE` and `NOTICE`.
- Third-party notices in the repo, the installer and the Info page: rui, Lucide (ISC), Inter and Fragment Mono (OFL),
  and the other dependencies. The installer's license page shows only `../LICENSE` today.
- What forks may do: the app, its code, the AASM name and logo.
- Not presenting as Rotaros.
- README, Writerside, Info page, `Cargo.toml` license fields.
- `CONTRIBUTING.md`, the CLA text, and a CLA check as a new workflow file (bots exempt). The CLA should let you
  relicense contributions and pass them on under any future license.

**Chosen: B, GPL-3.0-only with a section 7 exception that allows combining AASM with rui.**

- It assumes AASM should stay open source and that closed forks are unwanted. It does not stop anyone selling it.
- A fork that stops managing ASA servers keeps the GPL code but has to remove rui.
- The CLA is a license grant, not a copyright assignment: start from the Harmony individual CLA with the outbound
  option that allows any license. Check it with the hosted cla-assistant.io, bots exempt (confirm it is maintained).
- Run a dependency license report before switching. `inisaur` and `kotlin-steamcmd` need compatible licenses.
- Have someone who knows licensing read the exception and the CLA before they reach `master`.

**The options that were compared**

| Option | For AASM's own code | Trade-off |
|---|---|---|
| A. MIT or Apache-2.0, with rui excluded | stays open source | anyone can reuse your code without rui; the shipped app is still not fully open |
| B. GPL-3.0 with an extra permission to link rui (section 7) | open source, forks must share changes | needs careful wording; contributors must grant the same permission |
| C. Source-available: PolyForm Noncommercial, PolyForm Shield or FSL | limits commercial or competing use | no longer open source; fewer contributors |
| D. Own license like rui's: AASM and ASA-managing forks only | one consistent rule | custom text, least familiar to users |

A CLA matters most with B, C and D, or if you may change again.

## Side findings

- `AGENTS.md` includes `./skills/caveman/SKILL.md` and `./skills/add-options/SKILL.md`; the files are under
  `.agents/skills/`. It is a protected file, so the fix is yours.
