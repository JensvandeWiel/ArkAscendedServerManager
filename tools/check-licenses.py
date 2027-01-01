#!/usr/bin/env python3
"""Fail on a dependency whose license may not be shipped with AASM.

JVM dependencies come from `./gradlew :ui:writeRuntimeDependencies`, Rust ones from `cargo metadata`.
`--write` also regenerates the library list in THIRD-PARTY-NOTICES.md.
"""

from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEPENDENCIES = ROOT / "ui/build/reports/runtime-dependencies.txt"
NOTICES = ROOT / "THIRD-PARTY-NOTICES.md"
CRATES = ("core-native", "overseer")
REPOSITORIES = (
    "https://repo1.maven.org/maven2",
    "https://dl.google.com/dl/android/maven2",
)
BEGIN, END = "<!-- generated: libraries -->", "<!-- generated: end -->"

# GPL-3.0 compatible. A dependency offering several is fine if one of them is here.
ALLOWED = {
    "Apache-2.0",
    "MIT",
    "BSD-2-Clause",
    "BSD-3-Clause",
    "ISC",
    "Zlib",
    "Unicode-3.0",
    "MPL-2.0",
    "LGPL-2.1",
}
# Licenses that are fine only for these, through LICENSE-EXCEPTION.md.
EXCEPTIONS = {
    "com.rotaros": "rui",
    "org.jetbrains.pty4j:pty4j": "EPL-1.0",
    "eu.wynq:kotlin-steamcmd": "none stated (same author)",
}
# Where there is no POM license to read: our own libraries, and groups whose license is well known.
KNOWN = {
    "eu.wynq:inisaur": "MIT",
    # Has no license file yet. It is by AASM's author, who may ship it.
    "eu.wynq:kotlin-steamcmd": "none stated (same author)",
    "androidx.": "Apache-2.0",
}
OWN_CRATES = {"core-native", "overseer"}


def normalize(name: str) -> str:
    """The SPDX id of a license as POMs spell it, or the name itself when it is not recognised."""
    text = name.lower()
    patterns = (
        (r"rui compose", "rui"),
        (r"apache", "Apache-2.0"),
        (r"\bmit\b", "MIT"),
        (r"bsd.*2|2.*clause bsd", "BSD-2-Clause"),
        (r"bsd.*3|3.*clause bsd", "BSD-3-Clause"),
        (r"lgpl|lesser general public", "LGPL-2.1"),
        (r"mpl|mozilla", "MPL-2.0"),
        (r"epl.*1|eclipse public license.*1", "EPL-1.0"),
        (r"epl.*2|eclipse public license.*2", "EPL-2.0"),
    )
    for pattern, identifier in patterns:
        if re.search(pattern, text):
            return identifier
    return name.strip()


def spdx_allowed(expression: str) -> bool:
    """Whether a Cargo license expression can be met with allowed licenses."""
    parts = re.split(r"\s+AND\s+", expression.strip())
    return all(
        any(option.strip("() ") in ALLOWED for option in re.split(r"\s+OR\s+|/", part))
        for part in parts
    ) and bool(expression.strip())


def jvm_problem(coordinate: str, licenses: list[str]) -> str | None:
    """Why this dependency may not be shipped, or None."""
    for prefix, license_id in EXCEPTIONS.items():
        if coordinate.startswith(prefix + ":") and license_id in licenses:
            return None
    if any(license_id in ALLOWED for license_id in licenses):
        return None
    return f"{coordinate}: {', '.join(licenses) or 'no license found'}"


def fetch_pom(group: str, artifact: str, version: str) -> ET.Element | None:
    path = f"{group.replace('.', '/')}/{artifact}/{version}/{artifact}-{version}.pom"
    for repository in REPOSITORIES:
        try:
            with urllib.request.urlopen(f"{repository}/{path}", timeout=30) as response:
                return ET.fromstring(response.read())
        except urllib.error.HTTPError as error:
            if error.code != 404:
                raise
    return None


def pom_licenses(group: str, artifact: str, version: str, depth: int = 0) -> list[str]:
    pom = fetch_pom(group, artifact, version)
    if pom is None:
        return []
    namespace = pom.tag[: pom.tag.index("}") + 1] if pom.tag.startswith("{") else ""
    names = [
        node.text
        for node in pom.findall(f"{namespace}licenses/{namespace}license/{namespace}name")
        if node.text
    ]
    if names:
        return [normalize(name) for name in names]
    parent = pom.find(f"{namespace}parent")
    if parent is None or depth >= 4:
        return []
    values = [
        parent.findtext(f"{namespace}{key}", "") for key in ("groupId", "artifactId", "version")
    ]
    return pom_licenses(*values, depth=depth + 1)


def jvm_licenses(coordinate: str) -> list[str]:
    group, artifact, version = coordinate.split(":")
    for prefix, license_id in KNOWN.items():
        if coordinate.startswith(prefix):
            return [license_id]
    return pom_licenses(group, artifact, version)


def crate_packages() -> dict[str, str]:
    packages: dict[str, str] = {}
    for crate in CRATES:
        output = subprocess.run(
            [
                "cargo",
                "metadata",
                "--format-version",
                "1",
                "--manifest-path",
                str(ROOT / crate / "Cargo.toml"),
            ],
            check=True,
            capture_output=True,
            text=True,
            encoding="utf-8",
        ).stdout
        for package in json.loads(output)["packages"]:
            if package["name"] not in OWN_CRATES:
                packages[package["name"]] = package["license"] or ""
    return packages


def library_list(jvm: dict[str, list[str]], crates: dict[str, str]) -> str:
    lines = ["| Library | License |", "|---|---|"]
    names = {coordinate.rsplit(":", 1)[0]: " or ".join(found) for coordinate, found in jvm.items()}
    lines += [f"| {name} | {license_id} |" for name, license_id in sorted(names.items())]
    lines += [f"| {name} (Rust) | {license_id} |" for name, license_id in sorted(crates.items())]
    return "\n".join(lines)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--write", action="store_true", help="Regenerate the list in THIRD-PARTY-NOTICES.md"
    )
    args = parser.parse_args(argv)

    coordinates = DEPENDENCIES.read_text(encoding="utf-8").split()
    jvm = {coordinate: jvm_licenses(coordinate) for coordinate in coordinates}
    crates = crate_packages()
    problems = [
        problem for coordinate, found in jvm.items() if (problem := jvm_problem(coordinate, found))
    ]
    problems += [
        f"{name} (Rust): {license_id or 'no license'}"
        for name, license_id in crates.items()
        if not spdx_allowed(license_id)
    ]
    if problems:
        print("Dependencies whose license is not allowed:", *problems, sep="\n  ", file=sys.stderr)
        return 1

    if args.write:
        text = NOTICES.read_text(encoding="utf-8")
        head, rest = text.split(BEGIN, 1)
        tail = rest.split(END, 1)[1]
        NOTICES.write_text(
            f"{head}{BEGIN}\n{library_list(jvm, crates)}\n{END}{tail}",
            encoding="utf-8",
            newline="\n",
        )
    print(f"License check passed ({len(jvm)} JVM and {len(crates)} Rust dependencies).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
