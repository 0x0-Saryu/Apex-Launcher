# Apex Launcher Discord News Relay (Template)

This Cloudflare Worker proxies read-only announcements from a Discord channel to
Apex Launcher as cached JSON without exposing a Discord Bot Token inside the APK.

## Setup

1. Install Wrangler (`npm install -g wrangler`) and log in (`wrangler login`).
2. Put your secrets in Cloudflare (never in `.env` or Android code):
   ```sh
   wrangler secret put DISCORD_BOT_TOKEN
   wrangler secret put DISCORD_CHANNEL_ID
   ```
3. Set `DISCORD_GUILD_ID` in `wrangler.toml` (optional, enables direct message links).
4. Deploy:
   ```sh
   wrangler deploy
   ```
5. Put the deployed `https://<your-worker>.workers.dev` URL into `.env` as `DISCORD_NEWS_URL`
   and sync via:
   ```sh
   python3 scripts/setup_keys.py --push-gh
   ```
