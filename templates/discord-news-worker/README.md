# Apex Dev Server Discord News & Web Connect Relay

Pre-configured Cloudflare Worker for **Apex Dev Server**:
- **Guild ID:** `1579798892839436411`
- **News Channel ID:** `1579816511592333362`
- **Invite URL:** `https://discord.gg/EjfYHpHmR`

## Endpoints
- `GET /` or `GET /news.json` — Returns cached JSON matching `DiscordNewsRepository.DiscordNewsFeedDto` (`schemaVersion`, `updatedAt`, `items`).
- `GET /connect` (or `/invite`, `/discord`) — Redirects (`302`) to the Discord server invite (pass `?preview=1` for a standalone web card).
- `GET /health` — Confirms worker & `DISCORD_BOT_TOKEN` status.

## Deploy Setup
1. Install Wrangler and authenticate:
   ```sh
   npm install -g wrangler
   wrangler login
   ```
2. Add your Discord Bot Token as a Cloudflare secret (the bot needs **View Channel** & **Read Message History** on channel `1579816511592333362` + **Message Content Intent** enabled in Discord Developer Portal):
   ```sh
   cd templates/discord-news-worker
   wrangler secret put DISCORD_BOT_TOKEN
   ```
3. Deploy:
   ```sh
   wrangler deploy
   ```
4. Update `DISCORD_NEWS_URL` in `.env` with `https://<your-worker>.workers.dev/news.json` (instead of a raw `discord.com/channels/...` HTML link), then sync to GitHub Actions:
   ```sh
   python3 scripts/setup_keys.py --push-gh --repo 0x0-Saryu/Apex-Launcher
   ```
