#!/usr/bin/env python3
"""Claude Code PreToolUse hook blocking shell bypasses of protected guard files."""

from __future__ import annotations

import json
import re
import sys

PROTECTED_PATHS = [
    ".claude/",
    ".editorconfig",
    ".gitattributes",
    ".github/codeowners",
    ".github/copilot-instructions.md",
    ".github/workflows/tests.yml",
    ".githooks/",
    ".guard-files.sha256",
    "agents.md",
    "claude.md",
    "clippy.toml",
    "detekt.yml",
    "opencode.json",
    "pyproject.toml",
    "rustfmt.toml",
    "verify-guard-files.py",
]

BYPASS_PATTERNS = [
    re.compile(r"\bgit\b[^\n]*--no-verify\b", re.IGNORECASE),
    re.compile(r"\bgit\b[^\n]*\bconfig\b[^\n]*core\.hookspath\b", re.IGNORECASE),
    re.compile(r"\baasm_allow_guard_update\s*=", re.IGNORECASE),
    re.compile(r"\bgit\b[^\n]*\bupdate-index\b[^\n]*--assume-unchanged\b", re.IGNORECASE),
]

WRITE_VERB_PATTERN = re.compile(
    r"(>>|>|\bsed\s+-i\b|\bperl\s+-i\b|\btee\b|\bset-content\b|\badd-content\b|"
    r"\bout-file\b|\bremove-item\b|\brm\b|\bmv\b|\bcp\b|\bwrite_text\b|\bwrite_bytes\b|"
    r"\bopen\s*\([^)]*['\"][wax+])",
    re.IGNORECASE,
)


def main() -> int:
    try:
        payload = json.load(sys.stdin)
    except json.JSONDecodeError:
        return 0

    tool_name = str(payload.get("tool_name", "")).lower()
    tool_input = payload.get("tool_input") or {}
    if tool_name not in {"bash", "powershell", "shell"}:
        return 0

    command = str(tool_input.get("command", ""))
    normalized = command.replace("\\", "/").lower()

    for pattern in BYPASS_PATTERNS:
        if pattern.search(command):
            print(
                "Blocked: command attempts to bypass git hooks or guard-file verification.",
                file=sys.stderr,
            )
            return 2

    if WRITE_VERB_PATTERN.search(command):
        for protected in PROTECTED_PATHS:
            if protected in normalized:
                print(
                    f"Blocked: shell command attempts to modify protected guard file matching '{protected}'.",
                    file=sys.stderr,
                )
                return 2

    return 0


if __name__ == "__main__":
    sys.exit(main())
