#!/usr/bin/env python3
"""Verify or update SHA-256 digests for protected guardrail files.

Protected files define linting, formatting, hooks, CI enforcement, and agent
permissions. Modifying any of them requires explicit human approval and
updating `.guard-files.sha256` with `AASM_ALLOW_GUARD_UPDATE=1`.
"""

from __future__ import annotations

import argparse
import hashlib
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LOCKFILE = ROOT / ".guard-files.sha256"

GUARD_FILES = [
    ".claude/hooks/block-guard-edits.py",
    ".claude/settings.json",
    ".editorconfig",
    ".gitattributes",
    ".github/CODEOWNERS",
    ".github/copilot-instructions.md",
    ".github/workflows/tests.yml",
    ".githooks/pre-commit",
    ".githooks/pre-push",
    "AGENTS.md",
    "CLAUDE.md",
    "clippy.toml",
    "detekt.yml",
    "opencode.json",
    "pyproject.toml",
    "rustfmt.toml",
    "tools/verify-guard-files.py",
]


def sha256_file(path: Path) -> str:
    data = path.read_bytes().replace(b"\r\n", b"\n")
    return hashlib.sha256(data).hexdigest()


def load_lockfile(lockfile: Path) -> dict[str, str]:
    if not lockfile.exists():
        return {}
    entries: dict[str, str] = {}
    for line in lockfile.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        digest, rel = line.split("  ", 1)
        entries[rel] = digest
    return entries


def write_lockfile(lockfile: Path, root: Path, files: list[str]) -> list[str]:
    missing: list[str] = []
    lines = [
        "# SHA-256 lockfile for protected guardrail files (LF-normalized).",
        "# Do NOT edit by hand. Update only with human approval:",
        "#   AASM_ALLOW_GUARD_UPDATE=1 python tools/verify-guard-files.py --update",
    ]
    for rel in sorted(files):
        target = root / rel
        if not target.is_file():
            missing.append(rel)
            continue
        lines.append(f"{sha256_file(target)}  {rel}")
    if missing:
        return missing
    lockfile.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    return []


def verify(lockfile: Path, root: Path, files: list[str]) -> list[str]:
    errors: list[str] = []
    if not lockfile.is_file():
        return [f"Missing lockfile: {lockfile.relative_to(root)}"]
    expected = load_lockfile(lockfile)
    expected_keys = set(expected.keys())
    configured_keys = set(files)

    for rel in sorted(configured_keys - expected_keys):
        errors.append(f"Guard file missing from lockfile: {rel}")
    for rel in sorted(expected_keys - configured_keys):
        errors.append(f"Unexpected entry in lockfile: {rel}")

    for rel in sorted(configured_keys & expected_keys):
        target = root / rel
        if not target.is_file():
            errors.append(f"Missing guard file: {rel}")
            continue
        actual = sha256_file(target)
        if actual != expected[rel]:
            errors.append(
                f"Guard file modified: {rel} (expected {expected[rel][:12]}, got {actual[:12]})"
            )
    return errors


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--update", action="store_true", help="Regenerate .guard-files.sha256")
    args = parser.parse_args(argv)

    if args.update:
        if os.environ.get("AASM_ALLOW_GUARD_UPDATE") != "1":
            print(
                "Refusing to update guard lockfile without AASM_ALLOW_GUARD_UPDATE=1.\n"
                "Guard files require explicit human approval to change.",
                file=sys.stderr,
            )
            return 1
        missing = write_lockfile(LOCKFILE, ROOT, GUARD_FILES)
        if missing:
            print(f"Missing guard files: {', '.join(missing)}", file=sys.stderr)
            return 1
        print(f"Updated {LOCKFILE.relative_to(ROOT)} ({len(GUARD_FILES)} files).")
        return 0

    errors = verify(LOCKFILE, ROOT, GUARD_FILES)
    if errors:
        print("Guard file integrity check FAILED:", file=sys.stderr)
        for err in errors:
            print(f"  - {err}", file=sys.stderr)
        print(
            "\nProtected lint/hook/CI/agent-config files cannot be changed by agents.\n"
            "Revert these changes or ask the repository owner to approve and run:\n"
            "  AASM_ALLOW_GUARD_UPDATE=1 python tools/verify-guard-files.py --update",
            file=sys.stderr,
        )
        return 1

    print(f"Guard file integrity check passed ({len(GUARD_FILES)} files).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
