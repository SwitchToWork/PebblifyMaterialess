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
  const update = await request.json();
  const connection = update.business_connection;
  if (connection?.is_enabled && isGiftAdmin(env, connection.user?.id) &&
      typeof connection.id === "string" && connection.id) {
    await env.DB.prepare(
      "INSERT INTO ml_gift_telegram_connections (admin_id, connection_id) VALUES (?, ?) " +
      "ON CONFLICT(admin_id) DO UPDATE SET connection_id = excluded.connection_id"
    ).bind(connection.user.id, connection.id).run();
    return json({ ok: true });
  }
  const msg = update.message;
  if (!msg?.text || msg.chat?.type !== "private") return json({ ok: true });
  if (!msg.text.startsWith("/start ")) {
    if (isGiftAdmin(env, msg.from?.id) && !msg.from.is_bot && msg.chat.id === msg.from.id &&
        Number.isSafeInteger(msg.message_id) && msg.message_id > 0) {
      await giftAdmin(env, msg);
    }
    return json({ ok: true });
  }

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

// Model icons can reference Telegram artwork. Keep supplying an emoji fallback to older clients.
const modelIcon = "CASE WHEN m.icon LIKE 'tg:%' THEN '🎁' ELSE m.icon END";
const modelSource = "CASE WHEN m.icon LIKE 'tg:%' THEN substr(m.icon, 4) END";
const giftFields = "g.id, g.serial, COALESCE(g.title, m.title) AS title, " + modelIcon + " AS icon, " +
  "g.owner_id, g.maker_id, COALESCE(g.source_slug, " + modelSource + ") AS source_slug, " +
  "g.edition_number, m.edition_size, g.created_at";
const giftJoin = " FROM ml_gifts g JOIN ml_gift_models m ON m.id = g.model_id ";

function validUserId(value) {
  return Number.isSafeInteger(value) && value > 0 && value < 2 ** 52;
}

function isGiftAdmin(env, userId) {
  return validUserId(userId) && String(env.GIFT_ADMIN_TELEGRAM_ID ?? "") === String(userId);
}

const giftAdminActions = {
  "Начислить баллы": { kind: "credit", prompt: "Введи Telegram ID и сумму через пробел. Пример: 123456789 250" },
  "Выдать лимитку": { kind: "issue", prompt: "Введи код серии и Telegram ID через пробел. Пример: aurora 123456789" },
  "Создать серию": { kind: "series", prompt: "Введи код, название, ссылку на подарок Telegram, цену и тираж. Формат: код | название | https://t.me/nft/Название-123 | 120 | 30" },
};
const telegramTransferCommand = "/transfergift";
const giftAdminMenu = [["Начислить баллы", "Выдать лимитку"], ["Создать серию", telegramTransferCommand]];
const giftAdminErrors = {
  balance_limit: "Начисление превысит лимит баланса.",
  bad_model: "Лимитированная серия с таким кодом не найдена.",
  sold_out: "Тираж закончился.",
  model_exists: "Такой код уже занят. Выбери другой код серии.",
};

function parseGiftAdminInput(kind, text) {
  const positiveInteger = value => /^[1-9]\d*$/.test(value) ? Number(value) : NaN;
  const validAmount = value => Number.isInteger(value) && value > 0 && value <= 1_000_000_000;
  const validModel = value => /^[a-z0-9_-]{1,32}$/.test(value);
  if (kind === "series") {
    const [model, title, link, priceText, editionText, ...extra] = text.split("|").map(part => part.trim());
    const source = telegramGiftSlug(link);
    const price = positiveInteger(priceText);
    const edition = positiveInteger(editionText);
    if (!model || !validModel(model) || !title || title.length > 48 || /[\p{Cc}\p{Cf}]/u.test(title) ||
        !source || !validAmount(price) ||
        !validAmount(edition) || extra.length) return null;
    return { model, title, icon: `tg:${source}`, price, edition,
      summary: `Создать серию ${title} (${model})? Оформление: https://t.me/nft/${source}\nЦена: ${price}, тираж: ${edition}.` };
  }
  const [first, second, ...extra] = text.split(/\s+/);
  if (!second || extra.length) return null;
  if (kind === "credit") {
    const target = positiveInteger(first);
    const amount = positiveInteger(second);
    if (!validUserId(target) || !validAmount(amount)) return null;
    return { target, amount, summary: `Начислить ${amount} баллов аккаунту ${target}?` };
  }
  const target = positiveInteger(second);
  if (!validModel(first) || !validUserId(target)) return null;
  return { target, model: first, summary: `Выдать один экземпляр серии ${first} аккаунту ${target} без списания баллов?` };
}

function telegramGiftSlug(link) {
  return link?.match(/^(?:(?:https:\/\/)?(?:t\.me|telegram\.me)\/nft\/)?([A-Za-z0-9-]{2,96})$/i)?.[1];
}

async function telegramGiftConnection(env, admin) {
  const id = env.GIFT_TELEGRAM_BUSINESS_CONNECTION_ID || (await env.DB.prepare(
    "SELECT connection_id FROM ml_gift_telegram_connections WHERE admin_id = ?"
  ).bind(admin).first())?.connection_id;
  if (!id) return null;
  const response = await telegram(env, "getBusinessConnection", { business_connection_id: id });
  const connection = response.ok ? response.result : null;
  return connection?.id === id && connection.is_enabled && connection.user?.id === admin &&
    connection.rights?.can_transfer_and_upgrade_gifts ? connection : null;
}

async function prepareTelegramTransfer(env, admin, messageId, input, reply) {
  const [, link, recipient, ...extra] = input.split(/\s+/);
  const slug = telegramGiftSlug(link);
  const target = /^[1-9]\d*$/.test(recipient) ? Number(recipient) : NaN;
  if (!slug || !validUserId(target) || target === admin || extra.length) {
    return reply("Формат: /transfergift https://t.me/nft/Название-123 Telegram_ID");
  }
  const connection = await telegramGiftConnection(env, admin);
  if (!connection) return reply("Для выдачи подарков Telegram подключи бота к своему бизнес-аккаунту и разреши передачу подарков.");

  let owned;
  let offset = "";
  do {
    const stock = await telegram(env, "getBusinessAccountGifts", {
      business_connection_id: connection.id, offset, limit: 100,
      exclude_unlimited: true, exclude_limited_upgradable: true, exclude_limited_non_upgradable: true,
      exclude_from_blockchain: true,
    });
    if (!stock.ok || !Array.isArray(stock.result?.gifts)) {
      return reply("Telegram не дал прочитать запас подарков. Проверь право просмотра подарков у бота.");
    }
    owned = stock.result.gifts.find(gift => gift.type === "unique" && gift.gift?.name?.toLowerCase() === slug.toLowerCase());
    const next = stock.result.next_offset;
    if (!next || next === offset) break;
    offset = next;
  } while (!owned);
  if (!owned?.owned_gift_id || !owned.can_be_transferred || owned.gift.is_from_blockchain ||
      owned.next_transfer_date > now() || !Number.isSafeInteger(owned.transfer_star_count) ||
      owned.transfer_star_count < 0) {
    return reply("В запасе нет такого подарка, доступного для передачи.");
  }
  const fee = owned.transfer_star_count;
  if (fee > 0 && !connection.rights.can_transfer_stars) {
    return reply("У бота нет разрешения оплатить комиссию за передачу этого подарка.");
  }
  const confirmation = await env.DB.prepare(
    "INSERT INTO ml_gift_telegram_transfers " +
    "(admin_id, connection_id, owned_gift_id, message_id, code, target, fee, expires_at, state) " +
    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'confirm') ON CONFLICT(admin_id, connection_id, owned_gift_id) DO UPDATE SET " +
    "message_id = excluded.message_id, code = excluded.code, target = excluded.target, fee = excluded.fee, " +
    "expires_at = excluded.expires_at, state = 'confirm' WHERE excluded.message_id > ml_gift_telegram_transfers.message_id " +
    "AND ml_gift_telegram_transfers.state IN ('confirm', 'cancelled', 'failed') RETURNING code"
  ).bind(admin, connection.id, owned.owned_gift_id, messageId, crypto.randomUUID(), target, fee, now() + 300).first();
  if (!confirmation) return reply("Для этого экземпляра уже есть отправка. Проверь её итог в Telegram.");
  return reply(`Передать подарок Telegram https://t.me/nft/${owned.gift.name} аккаунту ${target}?\nКомиссия: ${fee} Telegram Stars.`,
    [[`Передать Telegram ${confirmation.code}`], ["Отмена"]]);
}

async function confirmTelegramTransfer(env, admin, messageId, code, reply) {
  const connection = await telegramGiftConnection(env, admin);
  if (!connection) return reply("Подключение для передачи подарков Telegram недоступно.");
  const draft = await env.DB.prepare(
    "UPDATE ml_gift_telegram_transfers SET state = 'sending' WHERE admin_id = ? AND connection_id = ? AND code = ? " +
    "AND state = 'confirm' AND expires_at > ? AND message_id < ? RETURNING owned_gift_id, target, fee"
  ).bind(admin, connection.id, code, now(), messageId).first();
  if (!draft) return reply("Подтверждение уже обработано, отменено или истекло.");
  let state = "unknown";
  try {
    const result = await telegram(env, "transferGift", {
      business_connection_id: connection.id, owned_gift_id: draft.owned_gift_id, new_owner_chat_id: draft.target,
      ...(draft.fee > 0 ? { star_count: draft.fee } : {}),
    });
    if (result.ok === true && result.result === true) state = "done";
    if (result.ok === false && result.error_code >= 400 && result.error_code < 500) state = "failed";
  } catch {
    // Never re-send a transfer after an ambiguous response from Telegram.
  }
  await env.DB.prepare("UPDATE ml_gift_telegram_transfers SET state = ? WHERE code = ? AND state = 'sending'")
    .bind(state, code).run();
  return reply({
    done: "Подарок передан через Telegram.",
    failed: "Telegram отклонил передачу. Проверь доступность подарка, комиссию и получателя.",
    unknown: "Telegram не подтвердил результат. Проверь, у кого сейчас подарок. Повторная отправка этого экземпляра закрыта.",
  }[state]);
}

async function giftAdmin(env, msg) {
  const db = env.DB;
  const admin = msg.from.id;
  const messageId = msg.message_id;
  const input = msg.text.trim();
  const reply = (text, keyboard = giftAdminMenu) => telegram(env, "sendMessage", {
    chat_id: admin,
    text,
    reply_markup: { keyboard, resize_keyboard: true },
  });

  if (input === "/admin") {
    await reply("Управление подарками materialless. Выбери действие.");
    return;
  }
  if (input === telegramTransferCommand || input.startsWith(telegramTransferCommand + " ")) {
    await prepareTelegramTransfer(env, admin, messageId, input, reply);
    return;
  }
  const telegramConfirmation = input.match(/^Передать Telegram ([a-f0-9-]{36})$/);
  if (telegramConfirmation) {
    await confirmTelegramTransfer(env, admin, messageId, telegramConfirmation[1], reply);
    return;
  }
  if (input === "Отмена" || input === "/cancel" || Object.hasOwn(giftAdminActions, input)) {
    const action = giftAdminActions[input];
    if (!action) {
      await db.prepare(
        "UPDATE ml_gift_telegram_transfers SET state = 'cancelled', message_id = ? " +
        "WHERE admin_id = ? AND state = 'confirm' AND message_id < ?"
      ).bind(messageId, admin, messageId).run();
    }
    const changed = await db.prepare(
      "INSERT INTO ml_gift_admin_drafts (admin_id, message_id, code, kind, state, expires_at) VALUES (?, ?, ?, ?, ?, ?) " +
      "ON CONFLICT(admin_id) DO UPDATE SET message_id = excluded.message_id, code = excluded.code, " +
      "kind = excluded.kind, state = excluded.state, expires_at = excluded.expires_at, target = NULL, " +
      "amount = NULL, model_id = NULL, title = NULL, icon = NULL, price = NULL, edition_size = NULL " +
      "WHERE excluded.message_id > ml_gift_admin_drafts.message_id RETURNING code"
    ).bind(admin, messageId, crypto.randomUUID(), action?.kind ?? "credit",
      action ? "input" : "cancelled", now() + 300).first();
    if (changed) {
      if (action) await reply(action.prompt, [["Отмена"]]);
      else await reply("Операция отменена.");
    }
    return;
  }

  const confirmation = input.match(/^Подтвердить ([a-f0-9-]{36})$/);
  if (confirmation) {
    try {
      // The state change and its D1 trigger run in one statement, even across Worker instances.
      const applied = await db.prepare(
        "UPDATE ml_gift_admin_drafts SET state = 'done' WHERE admin_id = ? AND code = ? " +
        "AND state = 'confirm' AND expires_at > ? AND message_id < ? RETURNING code"
      ).bind(admin, confirmation[1], now(), messageId).first();
      await reply(applied ? "Готово." : "Подтверждение уже обработано, отменено или истекло.");
    } catch (error) {
      const name = Object.keys(giftAdminErrors).find(code => String(error).includes(code));
      if (!name) throw error;
      await reply(giftAdminErrors[name]);
    }
    return;
  }

  if (input.startsWith("/")) return;
  const draft = await db.prepare(
    "SELECT code, kind FROM ml_gift_admin_drafts WHERE admin_id = ? AND state = 'input' AND expires_at > ? AND message_id < ?"
  ).bind(admin, now(), messageId).first();
  if (!draft) return;
  const values = parseGiftAdminInput(draft.kind, input);
  if (!values) {
    const action = Object.values(giftAdminActions).find(action => action.kind === draft.kind);
    await reply("Проверь формат. " + action.prompt, [["Отмена"]]);
    return;
  }
  const saved = await db.prepare(
    "UPDATE ml_gift_admin_drafts SET message_id = ?, state = 'confirm', expires_at = ?, target = ?, amount = ?, " +
    "model_id = ?, title = ?, icon = ?, price = ?, edition_size = ? WHERE admin_id = ? AND code = ? " +
    "AND state = 'input' AND expires_at > ? AND message_id < ? RETURNING code"
  ).bind(messageId, now() + 300, values.target ?? null, values.amount ?? null, values.model ?? null,
    values.title ?? null, values.icon ?? null, values.price ?? null, values.edition ?? null,
    admin, draft.code, now(), messageId).first();
  if (saved) await reply(values.summary, [[`Подтвердить ${saved.code}`], ["Отмена"]]);
}

async function gifts(request, env, url) {
  const path = url.pathname;
  const method = request.method;
  const db = env.DB;
  if (method === "GET" && path === "/v1/gifts/catalog") {
    const { results } = await db.prepare(
      "SELECT m.id, m.title, " + modelIcon + " AS icon, " + modelSource + " AS source_slug, " +
      "m.price, m.edition_size, m.issued FROM ml_gift_models m ORDER BY m.price, m.id"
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
          allowed_updates: ["message", "business_connection"],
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
