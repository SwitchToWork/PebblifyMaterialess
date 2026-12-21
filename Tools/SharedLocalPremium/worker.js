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

const giftFields = "g.id, g.serial, COALESCE(g.title, m.title) AS title, m.icon, " +
  "g.owner_id, g.maker_id, g.source_slug, g.edition_number, m.edition_size, g.created_at";
const giftJoin = " FROM ml_gifts g JOIN ml_gift_models m ON m.id = g.model_id ";

function validUserId(value) {
  return Number.isSafeInteger(value) && value > 0 && value < 2 ** 52;
}

async function gifts(request, env, url) {
  const path = url.pathname;
  const method = request.method;
  const db = env.DB;
  if (method === "GET" && path === "/v1/gifts/catalog") {
    const { results } = await db.prepare(
      "SELECT id, title, icon, price, edition_size, issued FROM ml_gift_models ORDER BY price, id"
    ).all();
    return json({ models: results });
  }

  const publicUser = path.match(/^\/v1\/gifts\/users\/(\d+)$/);
  if (method === "GET" && publicUser) {
    const owner = Number(publicUser[1]);
    if (!validUserId(owner)) return json({ error: "bad_user" }, 400);
    const cursor = Number(url.searchParams.get("before") ?? Number.MAX_SAFE_INTEGER);
    if (!Number.isSafeInteger(cursor) || cursor <= 0) return json({ error: "bad_cursor" }, 400);
    const badgeQuery = db.prepare("SELECT " + giftFields + giftJoin +
      "JOIN ml_gift_showcase s ON s.gift_id = g.id WHERE s.user_id = ? AND g.owner_id = ?")
      .bind(owner, owner);
    if (url.searchParams.get("badge") === "1") {
      return json({ badge: await badgeQuery.first() ?? null });
    }
    const [page, badge] = await db.batch([
      db.prepare("SELECT " + giftFields + giftJoin + "WHERE g.owner_id = ? AND g.serial < ? ORDER BY g.serial DESC LIMIT 31")
        .bind(owner, cursor),
      badgeQuery,
    ]);
    const results = page.results.slice(0, 30);
    return json({ gifts: results, badge: badge.results[0] ?? null, before: page.results.length > 30 ? results[29].serial : null });
  }

  if (path !== "/v1/gifts/me" && path !== "/v1/gifts/operate") return json({ error: "not_found" }, 404);
  const actor = Number(await userFromToken(request, env));
  if (!validUserId(actor)) return json({ error: "unauthorized" }, 401);

  // The first verified visit grants points once, even if requests arrive in parallel.
  await db.prepare(
    "INSERT INTO ml_gift_operations(actor, operation_id, kind, target, credit, created_at) " +
    "VALUES (?, 'welcome', 'credit', ?, 100, ?) ON CONFLICT(actor, operation_id) DO NOTHING"
  ).bind(actor, actor, now()).run();
  if (method === "GET" && path === "/v1/gifts/me") {
    const [account, history] = await db.batch([
      db.prepare("SELECT balance FROM ml_gift_accounts WHERE user_id = ?").bind(actor),
      db.prepare("SELECT delta, reason, created_at FROM ml_gift_ledger WHERE user_id = ? ORDER BY serial DESC LIMIT 30").bind(actor),
    ]);
    return json({ balance: account.results[0].balance, history: history.results });
  }

  if (method !== "POST" || path !== "/v1/gifts/operate") return json({ error: "not_found" }, 404);
  const { operation_id: operation, kind, model, gift, target, title, source_slug: slug } = await request.json();
  if (typeof operation !== "string" || !/^[a-f0-9-]{36}$/.test(operation) ||
      !["mint", "buy", "send", "wear", "remove"].includes(kind)) {
    return json({ error: "bad_operation" }, 400);
  }
  const issuance = kind === "mint" || kind === "buy";
  if (issuance && (typeof model !== "string" || !/^[a-z0-9_-]{1,32}$/.test(model))) {
    return json({ error: "bad_model" }, 400);
  }
  if (!issuance && kind !== "remove" && (typeof gift !== "string" || !/^g[0-9]+-[a-f0-9-]{36}$/.test(gift))) {
    return json({ error: "bad_gift" }, 400);
  }
  if (kind === "send" && (!validUserId(target) || target === actor)) {
    return json({ error: "bad_recipient" }, 400);
  }
  if (kind === "mint" && ((title != null && (typeof title !== "string" || title.length > 48 || /[\p{Cc}\p{Cf}]/u.test(title))) ||
      (slug != null && (typeof slug !== "string" || !/^[A-Za-z0-9-]{2,96}$/.test(slug))))) {
    return json({ error: "bad_decoration" }, 400);
  }

  try {
    await db.prepare(
      "INSERT INTO ml_gift_operations(actor, operation_id, kind, gift_id, model_id, target, title, source_slug, created_at) " +
      "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT(actor, operation_id) DO NOTHING"
    ).bind(actor, operation, kind, issuance ? `g${actor}-${operation}` : gift ?? null,
      issuance ? model : null, kind === "send" ? target : null, kind === "mint" ? title?.trim() || null : null,
      kind === "mint" ? slug ?? null : null, now()).run();
  } catch (error) {
    const name = ["bad_model", "bad_recipient", "not_owner", "sold_out", "insufficient_points"].find(code => String(error).includes(code));
    if (name) return json({ error: name }, name === "not_owner" ? 403 : 409);
    throw error;
  }
  return json({ ok: true });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname;
    const method = request.method;

    try {
      if (path.startsWith("/v1/gifts/")) return await gifts(request, env, url);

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
