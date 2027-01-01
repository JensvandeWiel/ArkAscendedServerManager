#!/usr/bin/env python3
"""Build the global option-search index used by the server screen.

The UI is hand-written per tab, so there is no runtime metadata table to search.
This script scans the server tab sources for `Res.string.*_label` / `_hint`
references and emits a small Kotlin list with the owning tab.

Run from the repository root:

    python tools/build-option-search-index.py
"""

from __future__ import annotations

import argparse
import json
import re
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
STRINGS = ROOT / "ui/src/main/composeResources/values/strings_servers.xml"
UI_SERVER = ROOT / "ui/src/main/kotlin/eu/wynq/arkascendedservermanager/ui/features/server"
OUT = ROOT / "ui/src/main/resources/search/option-search-index.json"

TAB_BY_FILE = {
    "InfoTabContent.kt": "INFO",
    "ProfileTabContent.kt": "PROFILE",
    "GeneralTabContent.kt": "GENERAL",
    "ManagementTabContent.kt": "MANAGEMENT",
    "EnvironmentTabContent.kt": "ENVIRONMENT",
    "RulesTabContent.kt": "RULES",
    "PlayerTabContent.kt": "PLAYER",
    "DinoSettingsTabContent.kt": "DINO_SETTINGS",
    "TablesTabContent.kt": "TABLES",
    "StructuresAndItemsTabContent.kt": "STRUCTURES_AND_ITEMS",
    "AdminAndSecurityTabContent.kt": "ADMIN_AND_SECURITY",
    "AdvancedAndLaunchTabContent.kt": "ADVANCED_AND_LAUNCH",
    "ChatAndHudTabContent.kt": "CHAT_AND_HUD",
    "ConfigEditorTabContent.kt": "CONFIG_EDITOR",
}
TAB_BY_SECTION = {
    "PasswordsSection.kt": "ADMIN_AND_SECURITY",
    "MapAndModsSection.kt": "MAP_AND_MODS",
    "ClusterSection.kt": "TRANSFERS",
    "TransferSection.kt": "TRANSFERS",
    "ClusterTributeSection.kt": "TRANSFERS",
}
STRING_REF = re.compile(r"Res\.string\.([A-Za-z0-9_]+)")
LABEL_KEY = re.compile(r"^(.+)_label$")


def load_strings() -> dict[str, str]:
    root = ET.parse(STRINGS).getroot()
    result: dict[str, str] = {}
    for element in root.findall("string"):
        name = element.attrib.get("name")
        if name:
            result[name] = " ".join("".join(element.itertext()).split())
    return result


def tab_for(path: Path) -> str | None:
    if path.parent.name == "general":
        return TAB_BY_SECTION.get(path.name, "GENERAL")
    if path.parent.name == "dino":
        return "DINO_SETTINGS"
    if path.parent.name == "tables":
        return "TABLES"
    return TAB_BY_FILE.get(path.name)


def collect_entries(strings: dict[str, str]) -> list[dict[str, str | None]]:
    entries: dict[tuple[str, str], dict[str, str | None]] = {}
    paths = (
        sorted(UI_SERVER.glob("*.kt"))
        + sorted((UI_SERVER / "general").glob("*.kt"))
        + sorted((UI_SERVER / "dino").glob("*.kt"))
        + sorted((UI_SERVER / "tables").glob("*.kt"))
    )
    for path in paths:
        tab = tab_for(path)
        if tab is None:
            continue
        text = path.read_text(encoding="utf-8")
        for key in STRING_REF.findall(text):
            match = LABEL_KEY.match(key)
            if not match:
                continue
            label = strings.get(key)
            if not label:
                continue
            hint = strings.get(f"{match.group(1)}_hint")
            # key and source let the UI map an entry to its lazy-list item.
            entries[(tab, label)] = {
                "tab": tab,
                "label": label,
                "hint": hint,
                "key": key,
                "source": path.stem,
            }
    return sorted(entries.values(), key=lambda item: (item["tab"], item["label"].lower()))


def render_index(entries: list[dict[str, str | None]]) -> str:
    return json.dumps(entries, indent=2, ensure_ascii=False) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="fail if the generated index is stale")
    args = parser.parse_args()
    entries = collect_entries(load_strings())
    payload = render_index(entries)
    if args.check:
        if not OUT.exists() or OUT.read_text(encoding="utf-8") != payload:
            print(f"option-search index is missing or stale: {OUT}")
            return 1
        print(f"option-search index up to date ({len(entries)} entries)")
        return 0
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(payload, encoding="utf-8")
    print(f"wrote {OUT} ({len(entries)} entries)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
