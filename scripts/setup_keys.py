#!/usr/bin/env python3
"""
Generate local Apex Launcher keys into .env and optionally sync them to
GitHub Actions Secrets and Variables via `gh`.
"""

from __future__ import annotations

import argparse
import os
import secrets
import shutil
import subprocess
import sys
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent
ENV_EXAMPLE = ROOT_DIR / ".env.example"
ENV_FILE = ROOT_DIR / ".env"

GENERATED_KEYS = ("STORE_PASSWORD", "KEY_PASSWORD", "APEX_INTERNAL_SECRET")

GITHUB_SECRETS = (
    "STORE_PASSWORD",
    "KEY_PASSWORD",
    "APEX_INTERNAL_SECRET",
    "APEX_KEYSTORE_BASE64",
    "OAUTH_CLIENT_ID",
    "GOOGLE_OAUTH_CLIENT_ID",
    "GOOGLE_OAUTH_CLIENT_SECRET",
    "CURSEFORGE_API_KEY",
)

GITHUB_VARIABLES = (
    "DISCORD_NEWS_URL",
    "DISCORD_INVITE_URL",
    "RUNTIME_MANIFEST_URL",
)


def parse_env_file(path: Path) -> tuple[list[str], dict[str, str]]:
    if not path.is_file():
        return [], {}
    lines = path.read_text(encoding="utf-8").splitlines()
    values: dict[str, str] = {}
    for raw in lines:
        stripped = raw.strip()
        if not stripped or stripped.startswith("#") or "=" not in stripped:
            continue
        key, val = stripped.split("=", 1)
        values[key.strip()] = val.strip().strip('"').strip("'")
    return lines, values


def write_env_file(path: Path, template_lines: list[str], values: dict[str, str]) -> None:
    out_lines: list[str] = []
    seen: set[str] = set()
    for raw in template_lines:
        stripped = raw.strip()
        if stripped and not stripped.startswith("#") and "=" in stripped:
            key = stripped.split("=", 1)[0].strip()
            seen.add(key)
            out_lines.append(f"{key}={values.get(key, '')}")
        else:
            out_lines.append(raw)
    for key, val in values.items():
        if key not in seen:
            out_lines.append(f"{key}={val}")
    path.write_text("\n".join(out_lines) + "\n", encoding="utf-8")


def generate_secret_value() -> str:
    return secrets.token_urlsafe(24)


def run_gh_command(args: list[str], stdin_value: str | None = None, dry_run: bool = False) -> None:
    if dry_run:
        print(f"[dry-run] gh {' '.join(args)}")
        return
    result = subprocess.run(
        ["gh", *args],
        input=stdin_value,
        text=True,
        capture_output=True,
        check=False,
    )
    if result.returncode != 0:
        raise RuntimeError(f"gh {' '.join(args)} failed: {result.stderr.strip()}")


def main() -> int:
    parser = argparse.ArgumentParser(description="Apex Launcher .env and GitHub key setup")
    parser.add_argument("--generate-missing", action="store_true", help="Generate missing secret keys into .env")
    parser.add_argument("--force-regenerate", action="store_true", help="Regenerate STORE_PASSWORD, KEY_PASSWORD, APEX_INTERNAL_SECRET")
    parser.add_argument("--push-gh", action="store_true", help="Push non-empty secrets/vars from .env to GitHub via gh")
    parser.add_argument("--repo", default="kaito65452/Apex-Launcher", help="Target GitHub repository (owner/name)")
    parser.add_argument("--dry-run", action="store_true", help="Show planned actions without modifying .env or GitHub")
    args = parser.parse_args()

    template_lines, template_values = parse_env_file(ENV_EXAMPLE)
    _, existing_values = parse_env_file(ENV_FILE)

    merged: dict[str, str] = {}
    for k, v in template_values.items():
        merged[k] = existing_values.get(k) or v
    for k, v in existing_values.items():
        if k not in merged:
            merged[k] = v

    if args.generate_missing or args.force_regenerate:
        for key in GENERATED_KEYS:
            if args.force_regenerate or not merged.get(key):
                merged[key] = generate_secret_value()
                print(f"[key] Generated {key} (length={len(merged[key])})")
            else:
                print(f"[key] Kept existing {key}")

    if not args.dry_run:
        if args.generate_missing or args.force_regenerate or not ENV_FILE.exists():
            write_env_file(ENV_FILE, template_lines, merged)
            os.chmod(ENV_FILE, 0o600)
            print(f"[env] Updated {ENV_FILE.relative_to(ROOT_DIR)} (mode 0600)")
    else:
        print(f"[dry-run] Would write {ENV_FILE.relative_to(ROOT_DIR)}")

    if args.push_gh:
        if not shutil.which("gh"):
            print("Error: gh CLI not found in PATH.", file=sys.stderr)
            return 1

        for key in GITHUB_SECRETS:
            val = merged.get(key, "")
            if not val:
                print(f"[gh-secret] Skipped empty {key}")
                continue
            run_gh_command(["secret", "set", key, "-R", args.repo], stdin_value=val, dry_run=args.dry_run)
            print(f"[gh-secret] Synced {key}")

        for key in GITHUB_VARIABLES:
            val = merged.get(key, "")
            if not val:
                print(f"[gh-var] Skipped empty {key}")
                continue
            run_gh_command(["variable", "set", key, "-R", args.repo, "--body", val], dry_run=args.dry_run)
            print(f"[gh-var] Synced {key}")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
