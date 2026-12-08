#!/usr/bin/env python3
"""Fetch Apex Dev Server Discord announcements into DiscordNewsFeedDto JSON."""

from __future__ import annotations

import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

DEFAULT_GUILD_ID = "1579798892839436411"
DEFAULT_CHANNEL_ID = "1579816511592333362"
CUSTOM_EMOJI_RE = re.compile(r"<a?:([a-zA-Z0-9_]+):\d+>")


def clean_discord_markdown(text: str, mentions: list[dict[str, Any]] | None = None) -> str:
    out = text or ""
    for user in mentions or []:
        uid = user.get("id")
        if not uid:
            continue
        display = user.get("global_name") or user.get("username") or "user"
        out = out.replace(f"<@{uid}>", f"@{display}").replace(f"<@!{uid}>", f"@{display}")
    return CUSTOM_EMOJI_RE.sub(r":\1:", out).strip()


def transform_messages(
    messages: list[dict[str, Any]],
    guild_id: str = DEFAULT_GUILD_ID,
    channel_id: str = DEFAULT_CHANNEL_ID,
    updated_at: str | None = None,
) -> dict[str, Any]:
    items: list[dict[str, Any]] = []
    for msg in messages:
        if not isinstance(msg, dict) or not msg.get("id"):
            continue
        embeds = msg.get("embeds") or []
        first_embed = embeds[0] if embeds else None
        raw_body = clean_discord_markdown(
            msg.get("content") or (first_embed.get("description") if first_embed else "") or "",
            msg.get("mentions"),
        )
        attachments = msg.get("attachments") or []
        first_image = next(
            (a for a in attachments if str(a.get("content_type", "")).startswith("image/")),
            None,
        )
        image_url = (
            (first_image or {}).get("url")
            or ((first_embed or {}).get("image") or {}).get("url")
            or ((first_embed or {}).get("thumbnail") or {}).get("url")
        )
        embed_title = (first_embed or {}).get("title") or ""
        if not raw_body and not embed_title and not image_url:
            continue

        first_line = next((line.strip() for line in raw_body.splitlines() if line.strip()), "Announcement")
        title = (embed_title or re.sub(r"^#+\s*", "", first_line))[:100]
        author = msg.get("author") or {}

        items.append(
            {
                "id": str(msg["id"]),
                "title": title,
                "content": raw_body or title,
                "authorName": author.get("global_name") or author.get("username") or "Apex Team",
                "imageUrl": image_url,
                "publishedAt": str(msg.get("timestamp") or ""),
                "discordUrl": f"https://discord.com/channels/{guild_id}/{channel_id}/{msg['id']}",
                "pinned": bool(msg.get("pinned", False)),
            }
        )

    items.sort(key=lambda item: (item["pinned"], item["publishedAt"]), reverse=True)
    return {
        "schemaVersion": 1,
        "updatedAt": updated_at or datetime.now(timezone.utc).isoformat(),
        "items": items,
    }


def fetch_channel_messages(channel_id: str, bot_token: str, limit: int = 15) -> list[dict[str, Any]]:
    url = f"https://discord.com/api/v10/channels/{channel_id}/messages?limit={limit}"
    req = urllib.request.Request(
        url,
        headers={
            "Authorization": f"Bot {bot_token}",
            "User-Agent": "ApexLauncherNewsRelay/1.1",
            "Accept": "application/json",
        },
        method="GET",
    )
    with urllib.request.urlopen(req, timeout=15) as resp:
        return json.loads(resp.read().decode("utf-8"))


def run_self_test() -> int:
    sample = [
        {
            "id": "101",
            "content": "# Alpha 0.2 Update\nHey <@123> <:apex:999> Mali Valhall fix ready!",
            "timestamp": "2026-12-08T10:00:00Z",
            "pinned": False,
            "author": {"username": "saryu"},
            "mentions": [{"id": "123", "global_name": "Saryu"}],
            "attachments": [{"content_type": "image/png", "url": "https://cdn.example/a.png"}],
            "embeds": [],
        },
        {
            "id": "102",
            "content": "Pinned Rules & Roadmap",
            "timestamp": "2026-12-01T09:00:00Z",
            "pinned": True,
            "author": {"global_name": "Apex Team"},
            "mentions": [],
            "attachments": [],
            "embeds": [],
        },
    ]
    feed = transform_messages(sample, updated_at="2026-12-08T12:00:00Z")
    assert feed["schemaVersion"] == 1
    assert len(feed["items"]) == 2
    assert feed["items"][0]["id"] == "102"  # pinned first
    assert feed["items"][1]["title"] == "Alpha 0.2 Update"
    assert "@Saryu" in feed["items"][1]["content"]
    assert ":apex:" in feed["items"][1]["content"]
    assert feed["items"][1]["discordUrl"] == (
        f"https://discord.com/channels/{DEFAULT_GUILD_ID}/{DEFAULT_CHANNEL_ID}/101"
    )
    print("fetch_discord_news self-test: PASS")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Fetch Apex Dev Server announcements JSON")
    parser.add_argument("--guild-id", default=os.environ.get("DISCORD_GUILD_ID", DEFAULT_GUILD_ID))
    parser.add_argument("--channel-id", default=os.environ.get("DISCORD_CHANNEL_ID", DEFAULT_CHANNEL_ID))
    parser.add_argument("--limit", type=int, default=15)
    parser.add_argument("-o", "--output", help="Optional output JSON file path")
    parser.add_argument("--self-test", action="store_true", help="Run offline transformation test")
    args = parser.parse_args()

    if args.self_test:
        return run_self_test()

    bot_token = os.environ.get("DISCORD_BOT_TOKEN", "").strip()
    if not bot_token:
        print("Error: DISCORD_BOT_TOKEN environment variable is required.", file=sys.stderr)
        return 1

    try:
        messages = fetch_channel_messages(args.channel_id, bot_token, args.limit)
    except urllib.error.HTTPError as exc:
        print(f"Discord API error {exc.code}: {exc.reason}", file=sys.stderr)
        return 1

    feed = transform_messages(messages, guild_id=args.guild_id, channel_id=args.channel_id)
    rendered = json.dumps(feed, indent=2, ensure_ascii=False)
    if args.output:
        Path(args.output).write_text(rendered + "\n", encoding="utf-8")
        print(f"Wrote {len(feed['items'])} items to {args.output}")
    else:
        print(rendered)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
