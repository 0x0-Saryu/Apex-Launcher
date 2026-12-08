// Cloudflare Worker: Apex Dev Server Discord News & Web Connect Relay for Apex Launcher.
// Store the Discord Bot Token strictly in Cloudflare Secrets:
//   npx wrangler secret put DISCORD_BOT_TOKEN
// Public Apex Dev Server IDs live in wrangler.toml [vars] (or override via secrets/env).

const DEFAULT_GUILD_ID = "1579798892839436411";
const DEFAULT_CHANNEL_ID = "1579816511592333362";
const DEFAULT_INVITE_URL = "https://discord.gg/EjfYHpHmR";

function cleanDiscordMarkdown(text, mentions = []) {
  let out = String(text || "");
  for (const user of mentions) {
    if (!user?.id) continue;
    const display = user.global_name || user.username || "user";
    out = out.replaceAll(`<@${user.id}>`, `@${display}`).replaceAll(`<@!${user.id}>`, `@${display}`);
  }
  // Convert custom Discord emojis <:name:id> or <a:name:id> to :name:
  out = out.replace(/<a?:([a-zA-Z0-9_]+):\d+>/g, ":$1:");
  return out.trim();
}

function buildFeedItems(messages, guildId, channelId) {
  const items = [];
  for (const msg of Array.isArray(messages) ? messages : []) {
    if (!msg || !msg.id) continue;
    const firstEmbed = Array.isArray(msg.embeds) && msg.embeds.length > 0 ? msg.embeds[0] : null;
    const rawBody = cleanDiscordMarkdown(
      msg.content || firstEmbed?.description || "",
      msg.mentions
    );
    const firstImage = Array.isArray(msg.attachments)
      ? msg.attachments.find((a) => (a.content_type || "").startsWith("image/"))
      : null;
    const imageUrl =
      firstImage?.url ||
      firstEmbed?.image?.url ||
      firstEmbed?.thumbnail?.url ||
      null;

    if (!rawBody && !firstEmbed?.title && !imageUrl) continue;

    const firstLine =
      rawBody
        .split("\n")
        .map((l) => l.trim())
        .find((l) => l.length > 0) || "Announcement";
    const title = (firstEmbed?.title || firstLine.replace(/^#+\s*/, "")).slice(0, 100);

    items.push({
      id: String(msg.id),
      title,
      content: rawBody || title,
      authorName: msg.author?.global_name || msg.author?.username || "Apex Team",
      imageUrl,
      publishedAt: String(msg.timestamp || ""),
      discordUrl: `https://discord.com/channels/${guildId}/${channelId}/${msg.id}`,
      pinned: Boolean(msg.pinned),
    });
  }

  items.sort((a, b) => {
    if (a.pinned !== b.pinned) return a.pinned ? -1 : 1;
    return b.publishedAt.localeCompare(a.publishedAt);
  });

  return items;
}

function jsonResponse(payload, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Access-Control-Allow-Origin": "*",
      ...extraHeaders,
    },
  });
}

function renderConnectHtml(inviteUrl, guildId) {
  const safeInvite = inviteUrl.replace(/"/g, "&quot;");
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width,initial-scale=1" />
  <title>Apex Launcher · Discord Connect</title>
  <style>
    body { margin: 0; font-family: system-ui, sans-serif; background: #141417; color: #f1eff2; display: grid; place-items: center; min-height: 100vh; }
    .card { max-width: 420px; padding: 28px; border-radius: 20px; background: #1f1f24; border: 1px solid rgba(255,255,255,.1); text-align: center; }
    .btn { display: inline-block; margin-top: 16px; padding: 12px 22px; border-radius: 12px; background: #9e1b32; color: #fff; text-decoration: none; font-weight: 600; }
    .muted { color: #a7a4ad; font-size: 0.9rem; }
  </style>
</head>
<body>
  <div class="card">
    <h2>Apex Dev Discord</h2>
    <p class="muted">Server ID: ${guildId}</p>
    <a class="btn" href="${safeInvite}" rel="noopener noreferrer">Join Discord Server</a>
  </div>
</body>
</html>`;
}

export default {
  async fetch(request, env, ctx) {
    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          "Access-Control-Allow-Origin": "*",
          "Access-Control-Allow-Methods": "GET, OPTIONS",
        },
      });
    }

    if (request.method !== "GET") {
      return new Response("Method Not Allowed", { status: 405 });
    }

    const url = new URL(request.url);
    const guildId = (env.DISCORD_GUILD_ID || DEFAULT_GUILD_ID).trim();
    const channelId = (env.DISCORD_CHANNEL_ID || DEFAULT_CHANNEL_ID).trim();
    const inviteUrl = (env.DISCORD_INVITE_URL || DEFAULT_INVITE_URL).trim();
    const botToken = (env.DISCORD_BOT_TOKEN || "").trim();

    if (url.pathname === "/health") {
      return jsonResponse({
        ok: true,
        configured: Boolean(botToken && channelId),
        guildId,
        channelId,
        hasInviteUrl: Boolean(inviteUrl),
      });
    }

    if (url.pathname === "/connect" || url.pathname === "/invite" || url.pathname === "/discord") {
      if (url.searchParams.get("preview") === "1") {
        return new Response(renderConnectHtml(inviteUrl, guildId), {
          headers: { "Content-Type": "text/html; charset=utf-8" },
        });
      }
      return Response.redirect(inviteUrl, 302);
    }

    if (url.pathname !== "/" && url.pathname !== "/news.json") {
      return jsonResponse({ error: "Not Found" }, 404);
    }

    const cache = caches.default;
    const cacheKey = new Request(url.toString(), request);
    const cached = await cache.match(cacheKey);
    if (cached) {
      return cached;
    }

    if (!botToken || !channelId) {
      return jsonResponse(
        { error: "Worker missing DISCORD_BOT_TOKEN secret" },
        500
      );
    }

    const discordRes = await fetch(
      `https://discord.com/api/v10/channels/${channelId}/messages?limit=15`,
      {
        headers: {
          Authorization: `Bot ${botToken}`,
          "User-Agent": "ApexLauncherNewsRelay/1.1",
        },
      }
    );

    if (!discordRes.ok) {
      return jsonResponse(
        { error: `Discord API returned ${discordRes.status}` },
        502
      );
    }

    const messages = await discordRes.json();
    const items = buildFeedItems(messages, guildId, channelId);
    const payload = {
      schemaVersion: 1,
      updatedAt: new Date().toISOString(),
      items,
    };

    const response = jsonResponse(payload, 200, {
      "Cache-Control": "public, max-age=300",
    });
    ctx.waitUntil(cache.put(cacheKey, response.clone()));
    return response;
  },
};
