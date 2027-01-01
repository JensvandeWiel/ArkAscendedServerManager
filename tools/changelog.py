#!/usr/bin/env python3
"""The changelog, written from the commits. A section already in CHANGELOG.md is kept as it is.

python tools/changelog.py update v1.2.0   # fill CHANGELOG.md up to this version, as the release build does
python tools/changelog.py notes v1.2.0    # print the section of this version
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


def extract_section(changelog: str, tag: str) -> str | None:
    """The section under exactly `## <tag>`, heading included."""
    lines = changelog.splitlines()
    heading = f"## {tag}"
    start = next((i for i, line in enumerate(lines) if line.rstrip() == heading), None)
    if start is None:
        return None
    end = next(
        (i for i in range(start + 1, len(lines)) if lines[i].startswith("## ")),
        len(lines),
    )
    return "\n".join(lines[start:end]).rstrip() + "\n"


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


def missing_tags(tag: str, changelog: str, tags: list[str]) -> list[str]:
    """The versions to add, newest first: final releases since the file's last one, and `tag`."""
    listed = [line[3:].strip() for line in changelog.splitlines() if line.startswith("## ")]
    newest = max((version_key(name) for name in listed if TAG.match(name)), default=None)
    missing = [
        other
        for other in tags
        if TAG.match(other)
        and version_key(other)[3] == PRERELEASE_ORDER[None]
        and newest is not None
        and newest < version_key(other) < version_key(tag)
        and other not in listed
    ]
    if tag not in listed:
        missing.append(tag)
    return sorted(missing, key=version_key, reverse=True)


def section_for(tag: str, changelog: str) -> str:
    return extract_section(changelog, tag) or generate_section(tag)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter
    )
    parser.add_argument("command", choices=["notes", "update"])
    parser.add_argument("tag")
    args = parser.parse_args(argv)
    version_key(args.tag)

    changelog = CHANGELOG.read_text(encoding="utf-8")
    if args.command == "notes":
        sys.stdout.reconfigure(encoding="utf-8")
        sys.stdout.write(section_for(args.tag, changelog))
        return 0
    missing = missing_tags(args.tag, changelog, git("tag", "--list").split())
    if missing:
        sections = "\n".join(generate_section(tag) for tag in missing)
        CHANGELOG.write_text(f"{sections}\n{changelog}", encoding="utf-8", newline="\n")
    print(f"Added to CHANGELOG.md: {', '.join(missing) or 'nothing'}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
