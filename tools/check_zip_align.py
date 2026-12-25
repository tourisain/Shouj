#!/usr/bin/env python3
"""Verify 4-byte alignment for stored entries, replacing the x86-only zipalign binary."""
from __future__ import annotations

import struct
import sys
import zipfile
from pathlib import Path


def main() -> int:
    if len(sys.argv) != 2:
        print("usage: check_zip_align.py <apk>", file=sys.stderr)
        return 2
    apk = Path(sys.argv[1])
    failures: list[str] = []
    checked = 0
    with zipfile.ZipFile(apk) as archive, apk.open("rb") as handle:
        for info in archive.infolist():
            if info.is_dir() or info.compress_type != zipfile.ZIP_STORED:
                continue
            handle.seek(info.header_offset)
            header = handle.read(30)
            if len(header) != 30 or header[:4] != b"PK\x03\x04":
                failures.append(f"bad local header: {info.filename}")
                continue
            name_len, extra_len = struct.unpack_from("<HH", header, 26)
            data_offset = info.header_offset + 30 + name_len + extra_len
            if data_offset % 4 != 0:
                failures.append(f"{info.filename}: data offset {data_offset} is not 4-byte aligned")
            checked += 1

    if failures:
        print("ZIP alignment FAILED")
        for failure in failures[:20]:
            print(" -", failure)
        return 1
    print(f"ZIP alignment verified: {checked} stored entries are 4-byte aligned")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
