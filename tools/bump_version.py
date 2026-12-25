#!/usr/bin/env python3
"""Bump versionCode monotonically and versionName semantically."""
from pathlib import Path
import argparse
import re

ROOT = Path(__file__).resolve().parents[1]
VERSION_FILE = ROOT / "version.properties"

parser = argparse.ArgumentParser()
group = parser.add_mutually_exclusive_group()
group.add_argument("--major", action="store_true")
group.add_argument("--minor", action="store_true")
args = parser.parse_args()

values = {}
for line in VERSION_FILE.read_text().splitlines():
    if "=" in line and not line.strip().startswith("#"):
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip()

version_code = int(values.get("versionCode", "1")) + 1
version_name = values.get("versionName", "1.0.0")
match = re.fullmatch(r"(\d+)\.(\d+)\.(\d+)", version_name)
if not match:
    raise SystemExit(f"versionName must be major.minor.patch, got {version_name!r}")
major, minor, patch = (int(part) for part in match.groups())
if args.major:
    major, minor, patch = major + 1, 0, 0
elif args.minor:
    minor, patch = minor + 1, 0
else:
    patch += 1

if version_code > 2_100_000_000:
    raise SystemExit("versionCode exceeds the Android limit")

VERSION_FILE.write_text(
    f"versionCode={version_code}\nversionName={major}.{minor}.{patch}\n"
)
print(f"{major}.{minor}.{patch} ({version_code})")
