#!/usr/bin/env python3
"""The changelog of a version, written from its commits. Nothing is kept in the repository.

python tools/changelog.py notes v1.2.0   # print it
python tools/changelog.py write v1.2.0   # write CHANGELOG.md, for the release build to put in the app
"""

from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CHANGELOG = ROOT / "CHANGELOG.md"
REPOSITORY = "https://github.com/JensvandeWiel/ArkAscendedServerManager"

TAG = re.compile(r"^v(\d+)\.(\d+)\.(\d+)(?:-(alpha|beta|rc)\.?(\d*))?$")
SUBJECT = re.compile(r"^(\w+)(?:\([^)]*\))?(!)?:\s+(.+)$")
PRERELEASE_ORDER = {"alpha": 0, "beta": 1, "rc": 2, None: 3}
# Only what someone running the app notices. The compare link has everything else.
SECTIONS = {"breaking": "Breaking changes", "feat": "New", "fix": "Fixed", "perf": "Faster"}


def version_key(tag: str) -> tuple[int, int, int, int, int]:
    match = TAG.match(tag)
    if not match:
        raise ValueError(f"'{tag}' is not a version tag such as v1.2.0 or v1.2.0-rc1")
    major, minor, patch, stage, number = match.groups()
    return int(major), int(minor), int(patch), PRERELEASE_ORDER[stage], int(number or 0)


def previous_tag(tag: str, tags: list[str]) -> str | None:
    """The release to compare with: for a final version the previous final one, skipping its candidates."""
    key = version_key(tag)
    final = key[3] == PRERELEASE_ORDER[None]
    earlier = [
        other
        for other in tags
        if TAG.match(other)
        and version_key(other) < key
        and (not final or version_key(other)[3] == PRERELEASE_ORDER[None])
    ]
    return max(earlier, key=version_key, default=None)


def render_section(tag: str, commits: list[tuple[str, str, str]], previous: str | None) -> str:
    """`commits` are (short hash, subject, body), newest first."""
    groups: dict[str, list[str]] = {name: [] for name in SECTIONS}
    seen: set[str] = set()
    for sha, subject, body in commits:
        match = SUBJECT.match(subject)
        if not match:
            continue
        kind, bang, text = match.groups()
        group = "breaking" if bang or "BREAKING CHANGE" in body else kind.lower()
        if group not in groups or text.lower() in seen:
            continue
        seen.add(text.lower())
        text = text[0].upper() + text[1:]
        groups[group].append(f"- {text} ([{sha}]({REPOSITORY}/commit/{sha}))")

    parts = [f"## {tag}"]
    for name, title in SECTIONS.items():
        if groups[name]:
            parts.append(f"### {title}\n\n" + "\n".join(groups[name]))
    if len(parts) == 1:
        parts.append("Maintenance release.")
    if previous:
        parts.append(f"[All changes since {previous}]({REPOSITORY}/compare/{previous}...{tag})")
    return "\n\n".join(parts) + "\n"


def git(*args: str) -> str:
    return subprocess.run(
        ["git", *args],
        cwd=ROOT,
        check=True,
        capture_output=True,
        encoding="utf-8",
    ).stdout


def parse_log(log: str) -> list[tuple[str, str, str]]:
    commits = []
    for record in log.split("\x1e"):
        # Only newlines: a plain strip() also takes the \x1f between the fields.
        record = record.strip("\n")
        if record:
            sha, subject, body = record.split("\x1f", 2)
            commits.append((sha, subject, body))
    return commits


def generate_section(tag: str) -> str:
    version_key(tag)
    # Before the tag exists, this is what it will hold.
    ref = tag if tag in git("tag", "--list", tag).split() else "HEAD"
    previous = previous_tag(tag, git("tag", "--merged", ref).split())
    span = f"{previous}..{ref}" if previous else ref
    log = git("log", span, "--no-merges", "--format=%h%x1f%s%x1f%b%x1e")
    commits = parse_log(log)
    return render_section(tag, commits, previous)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter
    )
    parser.add_argument("command", choices=["notes", "write"])
    parser.add_argument("tag")
    args = parser.parse_args(argv)

    section = generate_section(args.tag)
    if args.command == "notes":
        sys.stdout.reconfigure(encoding="utf-8")
        sys.stdout.write(section)
    else:
        CHANGELOG.write_text(section, encoding="utf-8", newline="\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
