#!/usr/bin/env python3
"""
Generate runtimes-manifest.json and release asset bundle from JRE directories.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import shutil
from pathlib import Path

JRE_SPECS = [
    ("jre-8", "Internal-8", 8),
    ("jre-17", "Internal-17", 17),
    ("jre-21", "Internal-21", 21),
    ("jre-25", "Internal-25", 25),
]

ARCH_FILES = {
    "arm": "bin-arm.tar.xz",
    "arm64": "bin-arm64.tar.xz",
    "x86": "bin-x86.tar.xz",
    "x86_64": "bin-x86_64.tar.xz",
}


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        while chunk := handle.read(65536):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser(description="Build Apex on-demand JRE manifest")
    parser.add_argument("--runtimes-dir", required=True, help="Path to runtimes directory containing jre-*")
    parser.add_argument("--base-url", required=True, help="Release download base URL (no trailing slash)")
    parser.add_argument("--output-dir", required=True, help="Directory to copy flat release assets + manifest")
    args = parser.parse_args()

    runtimes_dir = Path(args.runtimes_dir)
    output_dir = Path(args.output_dir)
    output_dir.mkdir(parents=True, exist_ok=True)
    base_url = args.base_url.rstrip("/")

    entries = []
    for folder_name, jre_name, major_version in JRE_SPECS:
        jre_dir = runtimes_dir / folder_name
        if not jre_dir.is_dir():
            continue

        version_file = jre_dir / "version"
        version_str = version_file.read_text(encoding="utf-8").strip() if version_file.is_file() else str(major_version)
        universal_src = jre_dir / "universal.tar.xz"
        if not universal_src.is_file():
            raise FileNotFoundError(f"Missing {universal_src}")

        universal_asset = f"{folder_name}-universal.tar.xz"
        shutil.copy2(universal_src, output_dir / universal_asset)

        arch_bins = {}
        for arch, bin_name in ARCH_FILES.items():
            bin_src = jre_dir / bin_name
            if not bin_src.is_file():
                continue
            asset_name = f"{folder_name}-{bin_name}"
            shutil.copy2(bin_src, output_dir / asset_name)
            arch_bins[arch] = {
                "url": f"{base_url}/{asset_name}",
                "sha256": sha256_file(bin_src),
                "sizeBytes": bin_src.stat().st_size,
            }

        entries.append(
            {
                "id": folder_name,
                "jreName": jre_name,
                "majorVersion": major_version,
                "version": version_str,
                "universal": {
                    "url": f"{base_url}/{universal_asset}",
                    "sha256": sha256_file(universal_src),
                    "sizeBytes": universal_src.stat().st_size,
                },
                "archBins": arch_bins,
            }
        )

    manifest = {
        "schemaVersion": 1,
        "runtimes": entries,
    }
    manifest_path = output_dir / "runtimes-manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    print(f"Wrote {manifest_path} with {len(entries)} runtime(s).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
