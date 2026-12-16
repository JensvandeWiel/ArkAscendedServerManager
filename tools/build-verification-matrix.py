#!/usr/bin/env python3
"""Build the settings verification matrix (Phase 0 of the verification plan).

Classifies every modeled AASM option into a verification category and target
level, and emits:

    docs/settings-verification-matrix.csv
    docs/settings-verification-matrix.md

The classification starts as a deterministic rule set over the same model data
used by ``tools/audit-options.py``. Review and refine individual options in the
override tables below when probe designs are added.

Run:
    python tools/build-verification-matrix.py
    python tools/build-verification-matrix.py --check   # exit 1 if outputs drift
"""

from __future__ import annotations

import argparse
import csv
import importlib.util
import io
import re
import sys
from collections import Counter
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]
AUDIT_PATH = Path(__file__).with_name("audit-options.py")
OUT_CSV = REPO_ROOT / "docs" / "settings-verification-matrix.csv"
OUT_MD = REPO_ROOT / "docs" / "settings-verification-matrix.md"

CATEGORIES = (
    "server-effective",
    "launch-only",
    "client-only",
    "external-service",
    "loaded-only",
)

TARGET_LEVELS = {
    "server-effective": "V1,V2,V3",
    "launch-only": "V1,V2,V3",
    "client-only": "V1,manual-client",
    "external-service": "V1,V3",
    "loaded-only": "V1",
}

PROBE_KIND = {
    "server-effective": "runtime-config+hook+behavior",
    "launch-only": "cmdline+engine-options+behavior",
    "client-only": "runtime-config+manual-client",
    "external-service": "runtime-config+mock-service",
    "loaded-only": "runtime-config",
}

# Explicit category overrides. Keys are normalized (see audit-options.norm).
# Keep this list small and explained; rules below handle the broad cases.
CATEGORY_OVERRIDES: dict[str, tuple[str, str]] = {
    # External services / files fetched over HTTP.
    "banlisturl": ("external-service", "HTTP ban list fetched by server"),
    "adminlisturl": ("external-service", "HTTP admin list fetched by server"),
    "badwordlisturl": ("external-service", "HTTP bad-word list fetched by server"),
    "badwordwhitelisturl": ("external-service", "HTTP bad-word whitelist fetched by server"),
    "customdynamicconfigurl": ("external-service", "HTTP dynamic config endpoint"),
    "customlivetuningurl": ("external-service", "HTTP live tuning endpoint"),
    "cosmeticwhitelistoverride": ("external-service", "whitelist override source; verify fetch path"),
    "customnotificationurl": ("external-service", "launch URL consumed by the server"),
    # Client-visible/server-browser presentation only.
    "sessionname": ("client-only", "shown in server browser"),
    "message": ("client-only", "message of the day shown to clients"),
    "duration": ("client-only", "MOTD duration shown to clients"),
    "servercrosshair": ("client-only", "client HUD"),
    "showmapplayerlocation": ("client-only", "client map HUD"),
    "allowthirdpersonplayer": ("client-only", "enables third-person camera on clients"),
    "allowhitmarkers": ("client-only", "client HUD hit markers"),
    "showfloatingdamagetext": ("client-only", "client floating combat text"),
    "serverforcenohud": ("client-only", "client HUD"),
    "disablepvegamma": ("client-only", "client gamma"),
    "enablepvpgamma": ("client-only", "client gamma"),
    "preventspawnanimations": ("client-only", "spawn animation shown to clients"),
    "dontalwaysnotifyplayerjoined": ("client-only", "join notification shown to clients"),
    "bdisablephotomode": ("client-only", "client photo mode"),
    "photomoderangelimit": ("client-only", "client photo mode range"),
    "globalvoicechat": ("client-only", "voice chat audio path"),
    "proximitychat": ("client-only", "proximity chat audio path"),
}

# Name fragments that identify external-service options when added later.
EXTERNAL_NAME_PATTERN = re.compile(r"(url|webhook|notificationurl|trackingurl|metricsurl)$", re.I)


def load_audit_module():
    spec = importlib.util.spec_from_file_location("aasm_audit_options", AUDIT_PATH)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


def model_key(entry: dict[str, str]) -> tuple[str, str]:
    return (entry.get("location", ""), entry.get("name", ""))


def classify(entry: dict[str, str], audit_module) -> tuple[str, str]:
    key = audit_module.norm(entry["name"])
    if key in CATEGORY_OVERRIDES:
        return CATEGORY_OVERRIDES[key]

    if entry["file"] == "Settings.kt":
        return ("launch-only", "emitted on the server launch line")

    if EXTERNAL_NAME_PATTERN.search(entry["name"]):
        return ("external-service", "name indicates an external endpoint")

    if entry.get("type", "").strip() in ("List<Int>", "List<String>"):
        return ("server-effective", "list/policy option; verify loaded plus engine behavior")

    return ("server-effective", "gameplay/server state")


def build_rows(audit_module=None) -> list[dict[str, str]]:
    audit = audit_module or load_audit_module()
    rows = audit.read_csv(audit.CSV_PATH)
    csv_by_key = {(row.get("Location", ""), row.get("name", "")): row for row in rows}
    csv_by_norm: dict[str, list[dict[str, str]]] = {}
    for row in rows:
        csv_by_norm.setdefault(audit.norm(row.get("name", "")), []).append(row)

    entries = audit.parse_ini_models() + audit.parse_cli_models()
    matrix = []
    for entry in entries:
        key_norm = audit.norm(entry["name"])
        csv_row = csv_by_key.get(model_key(entry))
        if csv_row is None:
            matches = csv_by_norm.get(key_norm, [])
            csv_row = matches[0] if len(matches) == 1 else None

        category, reason = classify(entry, audit)
        matrix.append(
            {
                "Location": entry["location"],
                "name": entry["name"],
                "model_file": entry["file"],
                "model_field": entry["field"],
                "model_type": entry["type"],
                "inASA": csv_row.get("inASA", "") if csv_row else "app-only",
                "unsure": "yes" if entry.get("unsure") else "",
                "implemented": csv_row.get("implemented", "") if csv_row else "app-only",
                "category": category,
                "target_levels": TARGET_LEVELS[category],
                "probe_kind": PROBE_KIND[category],
                "status": "planned",
                "notes": reason,
            }
        )
    matrix.sort(key=lambda item: (item["category"], item["Location"], item["name"].lower()))
    return matrix


def render_csv(rows: list[dict[str, str]]) -> str:
    buffer = io.StringIO()
    fieldnames = list(rows[0].keys()) if rows else []
    writer = csv.DictWriter(buffer, fieldnames=fieldnames, lineterminator="\r\n")
    writer.writeheader()
    writer.writerows(rows)
    return buffer.getvalue()


def render_markdown(rows: list[dict[str, str]]) -> str:
    by_category = Counter(row["category"] for row in rows)
    by_inasa = Counter(row["inASA"] or "(blank)" for row in rows)
    unsure = sum(1 for row in rows if row["unsure"] == "yes")
    lines = [
        "# Settings verification matrix",
        "",
        "Generated by `tools/build-verification-matrix.py`; see",
        "`docs/settings-verification-plan.md` for the verification levels and probe design.",
        "",
        "> Status is the starting point for implementation. `planned` does not mean verified.",
        "",
        "## Summary",
        "",
        f"- Modelled options: **{len(rows)}**",
        f"- `inASA=Unknown` (@Unsure): **{unsure}**",
        "",
        "| Category | Options | Target levels | Probe kind |",
        "|---|---:|---|---|",
    ]
    for category in CATEGORIES:
        lines.append(
            f"| `{category}` | {by_category.get(category, 0)} | "
            f"`{TARGET_LEVELS[category]}` | {PROBE_KIND[category]} |"
        )

    lines.extend(
        [
            "",
            "## Categories",
            "",
            "- **server-effective** - loaded by the server and observable through server/game state; target V1, V2 and V3.",
            "- **launch-only** - emitted as a launch argument; verify the process command line, engine-parsed options and representative behavior.",
            "- **client-only** - server loads it for clients (HUD, camera, gamma, MOTD); V3 needs a real client and is tracked as manual.",
            "- **external-service** - consumed against an HTTP endpoint or remote list; verify loaded value plus a local mock service.",
            "- **loaded-only** - loaded into runtime config with no independent server-side behavior probe yet.",
            "",
            "## by inASA",
            "",
            "| inASA | Options |",
            "|---|---:|",
        ]
    )
    for key in sorted(by_inasa):
        lines.append(f"| `{key}` | {by_inasa[key]} |")

    lines.extend(
        [
            "",
            "## Files",
            "",
            "- `docs/settings-verification-matrix.csv` - full per-option matrix (category, target levels, status, notes).",
            "",
        ]
    )
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--check",
        action="store_true",
        help="exit 1 if the generated files differ from the committed files",
    )
    args = parser.parse_args()

    rows = build_rows()
    csv_text = render_csv(rows)
    md_text = render_markdown(rows)

    if args.check:
        stale = []
        for path, expected in ((OUT_CSV, csv_text), (OUT_MD, md_text)):
            actual = path.read_bytes().decode("utf-8") if path.exists() else None
            if actual != expected:
                stale.append(path.relative_to(REPO_ROOT).as_posix())
        if stale:
            print("stale verification matrix files: " + ", ".join(stale))
            print("run: python tools/build-verification-matrix.py")
            return 1
        print(f"verification matrix is up to date ({len(rows)} options)")
        return 0

    OUT_CSV.parent.mkdir(parents=True, exist_ok=True)
    OUT_CSV.write_text(csv_text, encoding="utf-8", newline="")
    OUT_MD.write_text(md_text, encoding="utf-8", newline="\n")
    counts = Counter(row["category"] for row in rows)
    summary = ", ".join(f"{name}={counts.get(name, 0)}" for name in CATEGORIES)
    print(f"wrote {OUT_CSV.relative_to(REPO_ROOT)} and {OUT_MD.relative_to(REPO_ROOT)} ({len(rows)} options: {summary})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
