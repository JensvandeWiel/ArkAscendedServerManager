#!/usr/bin/env python3
"""Set the CLA status of a pull request.

Every commit author must be the maintainer, a bot, listed in cla/signatures.txt, or have accepted the CLA in a
comment on the pull request. Run from the base branch; it never reads the pull request's files.
"""

from __future__ import annotations

import json
import os
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SIGNATURES = ROOT / "cla/signatures.txt"
MAINTAINER = "JensvandeWiel"
STATEMENT = "I have read the CLA and I accept it."


def signed_logins(text: str) -> set[str]:
    return {
        line.split()[0].lower()
        for line in text.splitlines()
        if line.strip() and not line.startswith("#")
    }


def missing(commits: list[dict], comments: list[dict], signed: set[str]) -> list[str]:
    """The commit authors who still have to accept, by login, or by name where GitHub knows no account."""
    accepted = {
        comment["user"]["login"].lower()
        for comment in comments
        if comment["body"].strip().lower() == STATEMENT.lower()
    }
    cleared = signed | accepted | {MAINTAINER.lower()}
    result = set()
    for commit in commits:
        author = commit.get("author")
        if author is None:
            result.add(commit["commit"]["author"]["name"] + " (no GitHub account for this email)")
        elif author["type"] != "Bot" and author["login"].lower() not in cleared:
            result.add(author["login"])
    return sorted(result)


def api(path: str, body: dict | None = None):
    request = urllib.request.Request(
        f"https://api.github.com/repos/{os.environ['REPOSITORY']}/{path}",
        data=json.dumps(body).encode() if body else None,
        headers={
            "Authorization": f"Bearer {os.environ['GH_TOKEN']}",
            "Accept": "application/vnd.github+json",
        },
    )
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


def pages(path: str) -> list[dict]:
    items: list[dict] = []
    page = 1
    while batch := api(f"{path}?per_page=100&page={page}"):
        items += batch
        page += 1
    return items


def main() -> int:
    number = os.environ["PR_NUMBER"]
    signed = signed_logins(SIGNATURES.read_text(encoding="utf-8"))
    unsigned = missing(pages(f"pulls/{number}/commits"), pages(f"issues/{number}/comments"), signed)
    head = api(f"pulls/{number}")["head"]["sha"]
    description = f"Waiting for: {', '.join(unsigned)}" if unsigned else "All authors have accepted"
    api(
        f"statuses/{head}",
        {
            "state": "failure" if unsigned else "success",
            "context": "CLA",
            "description": description[:140],
        },
    )
    if unsigned:
        print(description)
        print(f'Each of them reads CLA.md and comments on this pull request: "{STATEMENT}"')
    return 1 if unsigned else 0


if __name__ == "__main__":
    sys.exit(main())
