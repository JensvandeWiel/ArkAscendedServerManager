#!/usr/bin/env python3
"""Generate canonical ASA option schema JSON from the Kotlin models.

Produces:
    core/src/main/resources/schema/asa-options-schema.json

Both desktop UI and future WebUI/CLI/daemon clients can read this single schema
for option keys, file/section locations, types, defaults, CLI kinds, and @Unsure flags.

Run from repository root:
    python tools/build-option-schema.py
    python tools/build-option-schema.py --check
"""

from __future__ import annotations

import argparse
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
GUS_FILE = (
    ROOT / "core/src/main/kotlin/eu/wynq/arkascendedservermanager/core/ini/GameUserSettings.kt"
)
GAME_FILE = ROOT / "core/src/main/kotlin/eu/wynq/arkascendedservermanager/core/ini/Game.kt"
CLI_FILE = ROOT / "core/src/main/kotlin/eu/wynq/arkascendedservermanager/core/server/Settings.kt"
OUT = ROOT / "core/src/main/resources/schema/asa-options-schema.json"

INI_SECTION_RE = re.compile(r'@IniSection\("([^"]+)"\)')
DATA_CLASS_RE = re.compile(r"^data class\s+(\w+)\s*\(")
INI_PROP_RE = re.compile(r'@IniProperty\("([^"]+)"\)')
INI_ARRAY_RE = re.compile(r'@IniArray\("([^"]+)"')
ARG_OPTION_RE = re.compile(
    r'@field:ArgOption\(name\s*=\s*"([^"]+)"(?:,\s*kind\s*=\s*ArgKind\.(\w+))?'
)
FIELD_DECL_RE = re.compile(r"^val\s+(\w+)\s*:\s*([^=,\)]+?)(?:\s*=\s*(.+?))?,?\s*$")
UNSURE_RE = re.compile(r"@(?:param:|field:)?Unsure\b")


def clean_default(raw: str | None) -> str | None:
    if raw is None:
        return None
    val = raw.strip().rstrip(",")
    if val == "null":
        return None
    return val


def parse_ini_file(path: Path, ini_file_name: str) -> list[dict]:
    options: list[dict] = []
    current_section: str | None = None
    in_class = False
    pending_key: str | None = None
    pending_kind: str | None = None
    pending_unsure = False
    brace_depth = 0

    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not in_class:
            sec_m = INI_SECTION_RE.search(line)
            if sec_m:
                current_section = sec_m.group(1)
                continue
            cls_m = DATA_CLASS_RE.match(line)
            if cls_m and current_section is not None:
                in_class = True
                brace_depth = 0
                pending_key = None
                pending_kind = None
                pending_unsure = False
            continue

        if line.startswith(")") and brace_depth == 0:
            in_class = False
            current_section = None
            pending_key = None
            pending_kind = None
            pending_unsure = False
            continue

        if UNSURE_RE.search(line):
            pending_unsure = True
        prop_m = INI_PROP_RE.search(line)
        if prop_m:
            pending_key = prop_m.group(1)
            pending_kind = "PROPERTY"
            continue
        arr_m = INI_ARRAY_RE.search(line)
        if arr_m:
            pending_key = arr_m.group(1)
            pending_kind = "ARRAY"
            continue

        field_m = FIELD_DECL_RE.match(line)
        if field_m and pending_key is not None and current_section is not None:
            field_name, field_type, default_raw = field_m.groups()
            options.append(
                {
                    "key": pending_key,
                    "file": ini_file_name,
                    "section": current_section,
                    "field": field_name,
                    "type": field_type.strip(),
                    "defaultValue": clean_default(default_raw),
                    "unsure": pending_unsure,
                    "kind": pending_kind,
                }
            )
            pending_key = None
            pending_kind = None
            pending_unsure = False

    return options


def parse_cli_file(path: Path) -> list[dict]:
    options: list[dict] = []
    current_class: str | None = None
    pending_key: str | None = None
    pending_kind: str | None = None
    pending_unsure = False

    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        cls_m = DATA_CLASS_RE.match(line)
        if cls_m and cls_m.group(1) in ("Administration", "Options"):
            current_class = cls_m.group(1)
            pending_key = None
            pending_kind = None
            pending_unsure = False
            continue

        if current_class is None:
            continue
        if line.startswith(")"):
            current_class = None
            pending_key = None
            pending_kind = None
            pending_unsure = False
            continue

        if UNSURE_RE.search(line):
            pending_unsure = True
        arg_m = ARG_OPTION_RE.search(line)
        if arg_m:
            pending_key = arg_m.group(1)
            pending_kind = arg_m.group(2) or "QUERY"
            continue

        field_m = FIELD_DECL_RE.match(line)
        if field_m and pending_key is not None:
            field_name, field_type, default_raw = field_m.groups()
            options.append(
                {
                    "key": pending_key,
                    "file": "LaunchArgs",
                    "section": current_class,
                    "field": field_name,
                    "type": field_type.strip(),
                    "defaultValue": clean_default(default_raw),
                    "unsure": pending_unsure,
                    "kind": pending_kind,
                }
            )
            pending_key = None
            pending_kind = None
            pending_unsure = False

    return options


def build_schema() -> dict:
    options = (
        parse_ini_file(GUS_FILE, "GameUserSettings.ini")
        + parse_ini_file(GAME_FILE, "Game.ini")
        + parse_cli_file(CLI_FILE)
    )
    options.sort(key=lambda o: (o["file"], o["section"], o["key"].lower()))
    return {"version": 1, "options": options}


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="fail if schema JSON is stale")
    args = parser.parse_args()

    payload = json.dumps(build_schema(), indent=2, ensure_ascii=False) + "\n"
    if args.check:
        if not OUT.exists() or OUT.read_text(encoding="utf-8") != payload:
            print(f"option schema is stale: {OUT.relative_to(ROOT)}")
            return 1
        print(f"option schema up to date ({len(json.loads(payload)['options'])} entries)")
        return 0

    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(payload, encoding="utf-8")
    count = len(json.loads(payload)["options"])
    print(f"wrote {OUT.relative_to(ROOT)} ({count} entries)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
