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
DATA_CLASS_RE = re.compile(r"^data class\s+(\w+)\s*\(", re.MULTILINE)
INI_PROP_RE = re.compile(r'@IniProperty\(\s*"([^"]+)"')
INI_ARRAY_RE = re.compile(r'@IniArray\(\s*"([^"]+)"')
ARG_OPTION_RE = re.compile(r"@field:ArgOption\(([^)]*)\)")
ARG_NAME_RE = re.compile(r'(?:^\s*|\bname\s*=\s*)"([^"]+)"')
ARG_KIND_RE = re.compile(r"ArgKind\.(\w+)")
VAL_RE = re.compile(r"\bval\s+(\w+)\s*:")
UNSURE_RE = re.compile(r"@(?:param:|field:)?Unsure\b")
STRING_OR_COMMENT_RE = re.compile(r'("(?:\\.|[^"\\\n])*")|//[^\n]*|/\*.*?\*/', re.DOTALL)


def clean_default(raw: str | None) -> str | None:
    if raw is None:
        return None
    val = raw.strip().rstrip(",")
    if val == "null":
        return None
    return val


def strip_comments(text: str) -> str:
    return STRING_OR_COMMENT_RE.sub(lambda m: m.group(1) or "", text)


def scan_top_level(text: str, start: int, stops: str) -> int:
    """Index of the first char from `stops` outside brackets and strings, else len(text)."""
    depth = 0
    index = start
    while index < len(text):
        char = text[index]
        if char == '"':
            index += 1
            while index < len(text) and text[index] != '"':
                index += 2 if text[index] == "\\" else 1
        elif depth == 0 and char in stops:
            return index
        elif char in "([{<":
            depth += 1
        elif char in ")]}" or (char == ">" and text[index - 1] != "-"):
            depth -= 1
        index += 1
    return len(text)


def constructor_params(text: str):
    """Yield (class_name, section, parameter_chunks) for every data class."""
    text = strip_comments(text)
    previous_end = 0
    for match in DATA_CLASS_RE.finditer(text):
        sections = INI_SECTION_RE.findall(text, previous_end, match.start())
        chunks = []
        index = match.end()
        while index < len(text):
            end = scan_top_level(text, index, ",)")
            chunk = text[index:end].strip()
            if chunk:
                chunks.append(chunk)
            index = end + 1
            if end >= len(text) or text[end] == ")":
                break
        previous_end = index
        yield match.group(1), sections[-1] if sections else None, chunks


def parse_declaration(chunk: str) -> tuple[str, str, str | None] | None:
    match = VAL_RE.search(chunk)
    if not match:
        return None
    type_end = scan_top_level(chunk, match.end(), "=")
    default = chunk[type_end + 1 :].strip() if type_end < len(chunk) else None
    return match.group(1), " ".join(chunk[match.end() : type_end].split()), default


def option(key, file, section, chunk, declaration, kind) -> dict:
    field_name, field_type, default_raw = declaration
    return {
        "key": key,
        "file": file,
        "section": section,
        "field": field_name,
        "type": field_type,
        "defaultValue": clean_default(default_raw),
        "unsure": bool(UNSURE_RE.search(chunk)),
        "kind": kind,
    }


def parse_ini_file(path: Path, ini_file_name: str) -> list[dict]:
    options: list[dict] = []
    for _, section, chunks in constructor_params(path.read_text(encoding="utf-8")):
        if section is None:
            continue
        for chunk in chunks:
            array = INI_ARRAY_RE.search(chunk)
            prop = array or INI_PROP_RE.search(chunk)
            declaration = parse_declaration(chunk)
            if not prop or not declaration:
                continue
            kind = "ARRAY" if "@IniArray" in chunk else "PROPERTY"
            options.append(
                option(prop.group(1), ini_file_name, section, chunk, declaration, kind)
            )
    return options


def parse_cli_file(path: Path) -> list[dict]:
    options: list[dict] = []
    for class_name, _, chunks in constructor_params(path.read_text(encoding="utf-8")):
        if class_name not in ("Administration", "Options"):
            continue
        for chunk in chunks:
            annotation = ARG_OPTION_RE.search(chunk)
            declaration = parse_declaration(chunk)
            if not annotation or not declaration:
                continue
            name = ARG_NAME_RE.search(annotation.group(1))
            if not name:
                raise ValueError(f"ArgOption without a name: {chunk}")
            kind = ARG_KIND_RE.search(annotation.group(1))
            options.append(
                option(
                    name.group(1),
                    "LaunchArgs",
                    class_name,
                    chunk,
                    declaration,
                    kind.group(1) if kind else "QUERY",
                )
            )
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
