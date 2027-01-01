---
name: update-docs
description: Guide for updating the Writerside documentation, generating headless Compose Desktop screenshots and GIFs, building locally with Docker, and previewing the site.
---

# Updating Writerside Documentation

This project's user documentation lives in `Writerside/` and deploys to GitHub Pages via `.github/workflows/build-docs.yml` on push to `master`.

Note: Do **not** modify `AGENTS.md` (it is a protected guardrail file checked by `tools/verify-guard-files.py`).

## Structure

- `Writerside/aasm.tree` — table of contents (every topic file must be registered here).
- `Writerside/topics/` — `.md` guides and `.topic` XML pages (`Ark-Ascended-Server-Manager.topic` is the welcome page).
- `Writerside/images/` — PNG screenshots and GIF animations referenced by basename (e.g. `![Label](docs_server_info.png)`).
- `Writerside/cfg/buildprofiles.xml` — build profile (`instance="aasm"`).

## Generating Headless Screenshots (No Screen Takeover)

`ui/src/test/kotlin/.../ui/ScreenshotTest.kt` renders the screens offscreen with `ImageComposeScene` and fake services, so no window ever opens on the user's screen.

1. Regenerate the `docs_*.png` images:
   ```powershell
   $env:AASM_DOCS_IMAGES = "$PWD\Writerside\images"
   .\gradlew.bat :ui:test --tests "*ScreenshotTest" --rerun
   ```
   `AASM_SCREENSHOTS=<folder>` renders every screen and tab instead, to compare a UI change.
2. Inspect the PNGs visually. To add an image, add a `shot` to `render the documentation images`.

rui draws a `Dialog` as an overlay when there is no window, so dialogs such as option search render as they are. The other images in `Writerside/images/` are captures of the real window.

## Generating Animated GIF Tours

Combine related PNG frames into a compact looping GIF with Python Pillow:

```powershell
python -c "
from PIL import Image
frames = [
    Image.open('Writerside/images/docs_server_info.png').convert('RGBA'),
    Image.open('Writerside/images/docs_server_general.png').convert('RGBA'),
    Image.open('Writerside/images/docs_server_tables.png').convert('RGBA'),
    Image.open('Writerside/images/docs_server_environment.png').convert('RGBA'),
    Image.open('Writerside/images/docs_option_search.png').convert('RGBA'),
    Image.open('Writerside/images/docs_server_config_editor.png').convert('RGBA'),
]
p_frames = [f.convert('P', palette=Image.ADAPTIVE, colors=256) for f in frames]
p_frames[0].save(
    'Writerside/images/docs_tabs_tour.gif',
    save_all=True,
    append_images=p_frames[1:],
    duration=[1800, 1800, 1800, 1500, 2200, 1800],
    loop=0,
    optimize=True,
)
"
```

## Validating XML and Links

Before building or committing, validate `Writerside/aasm.tree`, `.topic` XML files, and all referenced topic files:

```powershell
[xml]$tree = Get-Content Writerside\aasm.tree -Raw
[xml]$topic = Get-Content Writerside\topics\Ark-Ascended-Server-Manager.topic -Raw
Select-String -Path Writerside\aasm.tree -Pattern 'topic="([^"]+)"' -AllMatches |
  ForEach-Object { $_.Matches } |
  ForEach-Object {
    $f = "Writerside\topics\$($_.Groups[1].Value)"
    if (Test-Path $f) { "OK: $f" } else { Write-Error "MISSING: $f" }
  }
```

## Building Locally with Docker

Match the builder image version from `.github/workflows/build-docs.yml` (`2026.04.8711`):

```powershell
$out = "$PWD\build\writerside-docs"
New-Item -ItemType Directory -Force -Path $out | Out-Null
docker run --rm `
  -v "${PWD}:/opt/sources" `
  -v "${out}:/opt/wrs-output" `
  registry.jetbrains.team/p/writerside/builder/writerside-builder:2026.04.8711 `
  /bin/bash -c "set -e; export DISPLAY=:99; Xvfb :99 & /opt/builder/bin/idea.sh helpbuilderinspect -source-dir /opt/sources -product Writerside/aasm --runner other -output-dir /opt/wrs-output/out"
```

Output lands in `build/writerside-docs/out/webHelpAASM2-all.zip` (gitignored). Unzip it to `build/writerside-docs/site` and serve it locally (e.g. `python -m http.server 8765 --directory build/writerside-docs/site`) to preview in a browser.

> Note: Pass a **subdirectory** of the bind mount (e.g. `/opt/wrs-output/out`), not the mount point itself, because Writerside deletes and recreates `-output-dir` (which fails with `Device or resource busy` on a Docker mount point).

## Publishing

Commit and push `Writerside/` changes to `master`. `.github/workflows/build-docs.yml` automatically builds and deploys to GitHub Pages (`https://jensvandewiel.github.io/ArkAscendedServerManager/`).
