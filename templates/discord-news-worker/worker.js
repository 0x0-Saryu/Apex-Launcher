// Cloudflare Worker template: Read-only Discord News relay for Apex Launcher.
// Never place DISCORD_BOT_TOKEN inside the Android APK; store it in Cloudflare Secrets:
//   npx wrangler secret put DISCORD_BOT_TOKEN
//   npx wrangler secret put DISCORD_CHANNEL_ID

export default {
  async fetch(request, env, ctx) {
    if (request.method !== "GET") {
      return new Response("Method Not Allowed", { status: 405 });
    }

    const cache = caches.default;
    const cacheKey = new Request(new URL(request.url).toString(), request);
    const cached = await cache.match(cacheKey);
    if (cached) {
      return cached;
    }

    const channelId = env.DISCORD_CHANNEL_ID;
    const botToken = env.DISCORD_BOT_TOKEN;
    if (!channelId || !botToken) {
      return Response.json(
        { error: "Worker not configured with DISCORD_CHANNEL_ID / DISCORD_BOT_TOKEN" },
        { status: 500 }
      );
    }

    const discordRes = await fetch(
      `https://discord.com/api/v10/channels/${channelId}/messages?limit=15`,
      {
        headers: {
          Authorization: `Bot ${botToken}`,
          "User-Agent": "ApexLauncherNewsRelay/1.0",
        },
      }
    );

    if (!discordRes.ok) {
      return Response.json(
        { error: `Discord API returned ${discordRes.status}` },
        { status: 502 }
      );
    }

    const messages = await discordRes.json();
    const guildId = env.DISCORD_GUILD_ID || "@me";

    const items = (Array.isArray(messages) ? messages : [])
      .filter((msg) => msg && msg.id && (msg.content || (msg.embeds && msg.embeds.length > 0)))
      .map((msg) => {
        const firstEmbed = Array.isArray(msg.embeds) && msg.embeds.length > 0 ? msg.embeds[0] : null;
        const firstImage = Array.isArray(msg.attachments)
          ? msg.attachments.find((a) => (a.content_type || "").startsWith("image/"))
          : null;
        const rawContent = msg.content || firstEmbed?.description || "";
        const firstLine = rawContent.split("\n").find((l) => l.trim().length > 0) || "Announcement";
        const title = firstEmbed?.title || firstLine.replace(/^#+\s*/, "").slice(0, 80);

        const avatarHash = msg.author?.avatar;
        const authorAvatarUrl =
          msg.author?.id && avatarHash
            ? `https://cdn.discordapp.com/avatars/${msg.author.id}/${avatarHash}.png?size=128`
            : null;

        return {
          id: String(msg.id),
          title,
          content: rawContent,
          authorName: msg.author?.global_name || msg.author?.username || "Apex Team",
          authorAvatarUrl,
          imageUrl: firstImage?.url || firstEmbed?.image?.url || null,
          publishedAt: msg.timestamp,
          discordUrl: `https://discord.com/channels/${guildId}/${channelId}/${msg.id}`,
          pinned: Boolean(msg.pinned),
        };
      });

    const response = new Response(JSON.stringify({ schemaVersion: 1, items }), {
      headers: {
        "Content-Type": "application/json; charset=utf-8",
        "Cache-Control": "public, max-age=300",
      },
    });
    ctx.waitUntil(cache.put(cacheKey, response.clone()));
    return response;
  },
};
