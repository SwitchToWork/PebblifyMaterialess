const json = (data, status = 200) => Response.json(data, { status });
const now = () => Math.floor(Date.now() / 1000);

function random() {
  const bytes = crypto.getRandomValues(new Uint8Array(24));
  return [...bytes].map((b) => b.toString(16).padStart(2, "0")).join("");
}

async function hash(text) {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

async function telegram(env, method, body) {
  const res = await fetch(`https://api.telegram.org/bot${env.TELEGRAM_BOT_TOKEN}/${method}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  return res.json();
}

async function userFromToken(request, env) {
  const token = (request.headers.get("Authorization") || "").replace("Bearer ", "");
  if (!token) return null;
  const row = await env.DB.prepare("SELECT telegram_user_id FROM sessions WHERE token_hash = ?")
    .bind(await hash(token)).first();
  return row ? row.telegram_user_id : null;
}

async function webhook(request, env) {
  if (!env.TELEGRAM_WEBHOOK_SECRET ||
      request.headers.get("X-Telegram-Bot-Api-Secret-Token") !== env.TELEGRAM_WEBHOOK_SECRET) {
    return json({ error: "forbidden" }, 403);
  }
  const msg = (await request.json()).message;
  if (!msg?.text?.startsWith("/start ") || msg.chat.type !== "private") return json({ ok: true });

  const code = msg.text.slice(7).trim();
  const result = await env.DB.prepare(
    "UPDATE link_requests SET confirmed = 1 WHERE code = ? AND telegram_user_id = ? AND expires_at > ?"
  ).bind(code, msg.from.id, now()).run();

  await telegram(env, "sendMessage", {
    chat_id: msg.chat.id,
    text: result.meta.changes
      ? "Готово. Вернись в настройки Local Premium."
      : "Ссылка устарела или создана для другого аккаунта.",
  });
  return json({ ok: true });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname;
    const method = request.method;

    try {
      // Разовая установка вебхука
      if (method === "POST" && path === "/telegram/setup") {
        if (!env.TELEGRAM_WEBHOOK_SECRET ||
            request.headers.get("X-Telegram-Bot-Api-Secret-Token") !== env.TELEGRAM_WEBHOOK_SECRET) {
          return json({ error: "forbidden" }, 403);
        }
        return json(await telegram(env, "setWebhook", {
          url: `${url.origin}/telegram/webhook`,
          secret_token: env.TELEGRAM_WEBHOOK_SECRET,
          allowed_updates: ["message"],
        }));
      }

      if (method === "POST" && path === "/telegram/webhook") return await webhook(request, env);

      if (method === "POST" && path === "/v1/link/start") {
        const id = Number((await request.json()).telegram_user_id);
        if (!Number.isSafeInteger(id) || id <= 0) return json({ error: "bad id" }, 400);
        const code = random();
        const secret = random();
        await env.DB.batch([
          env.DB.prepare("DELETE FROM link_requests WHERE expires_at < ?").bind(now()),
          env.DB.prepare(
            "INSERT INTO link_requests (code, secret_hash, telegram_user_id, expires_at) VALUES (?, ?, ?, ?)"
          ).bind(code, await hash(secret), id, now() + 300),
        ]);
        return json({ code, secret });
      }

      if (method === "POST" && path === "/v1/link/finish") {
        const { secret } = await request.json();
        const row = await env.DB.prepare(
          "DELETE FROM link_requests WHERE secret_hash = ? AND confirmed = 1 AND expires_at > ? RETURNING telegram_user_id"
        ).bind(await hash(String(secret)), now()).first();
        if (!row) return json({ error: "not confirmed" }, 409);
        const token = random();
        await env.DB.prepare(
          "INSERT INTO sessions (token_hash, telegram_user_id, created_at) VALUES (?, ?, ?)"
        ).bind(await hash(token), row.telegram_user_id, now()).run();
        return json({ token });
      }

      if (path === "/v1/me/appearance" && (method === "PUT" || method === "DELETE")) {
        const id = await userFromToken(request, env);
        if (!id) return json({ error: "unauthorized" }, 401);

        if (method === "DELETE") {
          await env.DB.prepare("DELETE FROM profiles WHERE telegram_user_id = ?").bind(id).run();
          return json({ ok: true });
        }

        const b = await request.json();
        const color = Number.isInteger(b.profile_color_id) ? b.profile_color_id : null;
        const emoji = /^\d{1,20}$/.test(String(b.profile_emoji_id)) ? String(b.profile_emoji_id) : null;
        const saveProfile = env.DB.prepare(
          "INSERT INTO profiles (telegram_user_id, profile_color_id, profile_emoji_id, show_premium_icon, updated_at) VALUES (?, ?, ?, ?, ?) " +
          "ON CONFLICT(telegram_user_id) DO UPDATE SET profile_color_id = excluded.profile_color_id, " +
          "profile_emoji_id = excluded.profile_emoji_id, show_premium_icon = excluded.show_premium_icon, updated_at = excluded.updated_at"
        ).bind(id, color, emoji, b.show_premium_icon === true ? 1 : 0, now());

        if (!Object.hasOwn(b, "emoji_status_id")) {
          // Older clients can still change their color without clearing a published status.
          await saveProfile.run();
        } else {
          const status = b.emoji_status_id;
          if (status !== null && (typeof status !== "string" ||
              !/^[1-9]\d{0,18}$/.test(status) ||
              (status.length === 19 && status > "9223372036854775807"))) {
            return json({ error: "bad emoji status id" }, 400);
          }
          const until = b.emoji_status_until;
          if (until != null && (!Number.isInteger(until) || until < 0 || until > 2147483647)) {
            return json({ error: "bad emoji status expiry" }, 400);
          }
          const saveStatus = status === null || (until > 0 && until <= now())
            ? env.DB.prepare("DELETE FROM profile_emoji_statuses WHERE telegram_user_id = ?").bind(id)
            : env.DB.prepare(
                "INSERT INTO profile_emoji_statuses (telegram_user_id, emoji_status_id, emoji_status_until) VALUES (?, ?, ?) " +
                "ON CONFLICT(telegram_user_id) DO UPDATE SET emoji_status_id = excluded.emoji_status_id, " +
                "emoji_status_until = excluded.emoji_status_until"
              ).bind(id, status, until || null);
          await env.DB.batch([saveProfile, saveStatus]);
        }
        return json({ ok: true, appearance_version: 2 });
      }

      const match = path.match(/^\/v1\/profiles\/(\d+)$/);
      if (method === "GET" && match) {
        const row = await env.DB.prepare(
          "SELECT p.profile_color_id, CAST(p.profile_emoji_id AS TEXT) AS profile_emoji_id, " +
          "p.show_premium_icon, p.updated_at, s.emoji_status_id, s.emoji_status_until " +
          "FROM profiles p LEFT JOIN profile_emoji_statuses s ON p.telegram_user_id = s.telegram_user_id " +
          "AND (s.emoji_status_until IS NULL OR s.emoji_status_until > ?) WHERE p.telegram_user_id = ?"
        ).bind(now(), Number(match[1])).first();
        return row ? json(row) : json({ error: "not found" }, 404);
      }

      return json({ error: "not found" }, 404);
    } catch (e) {
      console.error(e);
      return json({ error: "server error" }, 500);
    }
  },
};
