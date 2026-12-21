import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { DatabaseSync } from "node:sqlite";
import { test } from "node:test";

const source = readFileSync(new URL("./worker.js", import.meta.url), "utf8");
const { default: worker } = await import("data:text/javascript;base64," + Buffer.from(source).toString("base64"));
const schema = readFileSync(new URL("./gifts.sql", import.meta.url), "utf8");
const adminSchema = readFileSync(new URL("./gifts-admin.sql", import.meta.url), "utf8");
const freshId = () => crypto.randomUUID();

function database() {
    const sqlite = new DatabaseSync(":memory:");
    sqlite.exec("CREATE TABLE sessions (token_hash TEXT, telegram_user_id INTEGER)");
    sqlite.exec(schema);
    sqlite.exec(schema);
    function statement(query, args) {
        return {
            async run() { return { meta: sqlite.prepare(query).run(...args) }; },
            async first() { return sqlite.prepare(query).get(...args); },
            async all() { return { results: sqlite.prepare(query).all(...args) }; },
        };
    }
    const DB = {
        prepare(query) { return { bind(...args) { return statement(query, args); }, ...statement(query, []) }; },
        async batch(statements) {
            sqlite.exec("BEGIN");
            try {
                const results = [];
                for (const statement of statements) results.push(await statement.all());
                sqlite.exec("COMMIT");
                return results;
            } catch (error) {
                sqlite.exec("ROLLBACK");
                throw error;
            }
        },
    };
    return { sqlite, DB };
}

async function setup() {
    const { sqlite, DB } = database();
    const tokens = [null, "one", "two"];
    for (let id = 1; id < tokens.length; id++) {
        const hash = Buffer.from(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(tokens[id]))).toString("hex");
        sqlite.prepare("INSERT INTO sessions VALUES (?, ?)").run(hash, id);
    }
    async function call(path, id = 0, body) {
        const response = await worker.fetch(new Request("https://worker.test/v1/gifts/" + path, {
            method: body ? "POST" : "GET",
            headers: id ? { Authorization: "Bearer " + tokens[id] } : {},
            body: body && JSON.stringify(body),
        }), { DB });
        return { status: response.status, ...(await response.json()) };
    }
    async function operate(id, kind, fields = {}, operation_id = freshId()) {
        return call("operate", id, { kind, operation_id, ...fields });
    }
    return { sqlite, DB, call, operate };
}

test("unlimited gifts, verified owners, replay-safe transfers and badge removal", async () => {
    const { call, operate } = await setup();
    assert.equal((await operate(0, "mint", { model: "comet" })).status, 401);
    assert.equal((await operate(1, "credit", { target: 1, credit: 5000 })).status, 400);
    const mintId = freshId();
    for (let i = 0; i < 2; i++) {
        assert.equal((await operate(1, "mint", { model: "comet", title: "Test", source_slug: "Gift-5" }, mintId)).ok, true);
    }
    assert.equal((await operate(1, "mint", { model: "comet" })).ok, true);
    const owner = await call("users/1");
    assert.equal(owner.gifts.length, 2);
    const gift = owner.gifts.find(g => g.title === "Test").id;
    assert.equal((await operate(2, "send", { gift, target: 1 })).error, "not_owner");
    assert.equal((await operate(1, "wear", { gift })).ok, true);
    assert.equal((await call("users/1?badge=1")).badge.id, gift);
    const move = freshId();
    assert.equal((await operate(1, "send", { gift, target: 2 }, move)).ok, true);
    assert.equal((await operate(1, "send", { gift, target: 2 }, move)).ok, true);
    assert.equal((await call("users/1?badge=1")).badge, null);
    assert.equal((await call("users/2")).gifts[0].owner_id, 2);
    assert.equal((await operate(2, "wear", { gift })).ok, true);
    assert.equal((await operate(2, "remove")).ok, true);
    assert.equal((await call("users/2?badge=1")).badge, null);
});

test("limited edition, points and history update together with one welcome grant", async () => {
    const { sqlite, call, operate } = await setup();
    sqlite.prepare("UPDATE ml_gift_models SET edition_size = 1 WHERE id = 'aurora'").run();
    const purchase = freshId();
    assert.equal((await operate(1, "buy", { model: "aurora" }, purchase)).ok, true);
    assert.equal((await operate(1, "buy", { model: "aurora" }, purchase)).ok, true);
    assert.equal((await operate(2, "buy", { model: "aurora" })).error, "sold_out");
    assert.equal((await operate(2, "buy", { model: "prism" })).error, "insufficient_points");
    const balance = await call("me", 1);
    assert.equal(balance.balance, 40);
    assert.deepEqual(balance.history.map(row => row.delta), [-60, 100]);
    assert.equal((await call("me", 2)).balance, 100);
    const sold = (await call("users/1")).gifts[0];
    assert.equal(sold.edition_number, 1);
    assert.equal(sold.edition_size, 1);
    assert.equal((await call("users/2")).gifts.length, 0);
});

test("public collections can be paged without repeating gifts", async () => {
    const { call, operate } = await setup();
    for (let i = 0; i < 33; i++) assert.equal((await operate(1, "mint", { model: "moon" })).ok, true);
    const first = await call("users/1");
    const rest = await call("users/1?before=" + first.before);
    assert.equal(first.gifts.length, 30);
    assert.equal(rest.gifts.length, 3);
    assert.equal(new Set([...first.gifts, ...rest.gifts].map(g => g.id)).size, 33);
    assert.equal(rest.before, null);
});

test("private bot admin authorizes each operation and shares balances and editions with the store", async t => {
    const { sqlite, DB, call, operate } = await setup();
    sqlite.exec(adminSchema);
    sqlite.exec(adminSchema);
    const admin = 5712345678;
    const env = { DB, TELEGRAM_WEBHOOK_SECRET: "test-secret", GIFT_ADMIN_TELEGRAM_ID: String(admin) };
    const replies = [];
    t.mock.method(globalThis, "fetch", async (url, options) => {
        assert.ok(url.endsWith("/sendMessage"));
        replies.push(JSON.parse(options.body));
        return Response.json({ ok: true });
    });

    let messageId = 0;
    async function send(text, {
        user = admin, chat = user, type = "private", secret = env.TELEGRAM_WEBHOOK_SECRET, id = ++messageId,
    } = {}) {
        return worker.fetch(new Request("https://worker.test/telegram/webhook", {
            method: "POST",
            headers: { "X-Telegram-Bot-Api-Secret-Token": secret },
            body: JSON.stringify({ message: { text, message_id: id, from: { id: user }, chat: { id: chat, type } } }),
        }), env);
    }

    async function draft(action, details) {
        assert.equal((await send(action)).status, 200);
        assert.deepEqual(replies.at(-1).reply_markup.keyboard, [["Отмена"]]);
        assert.equal((await send(details)).status, 200);
        const reply = replies.at(-1);
        assert.equal(reply.chat_id, admin);
        const confirmation = reply.reply_markup.keyboard[0][0];
        assert.match(confirmation, /^Подтвердить /);
        return confirmation;
    }

    assert.equal((await send("/admin", { secret: "wrong" })).status, 403);
    await send("/admin", { user: 2 });
    await send("/admin", { type: "group" });
    await send("/admin", { chat: 2 });
    delete env.GIFT_ADMIN_TELEGRAM_ID;
    await send("/admin");
    assert.equal(replies.length, 0);
    env.GIFT_ADMIN_TELEGRAM_ID = String(admin);
    await send("/admin");
    assert.match(replies.at(-1).text, /Управление подарками/);
    await send("Начислить баллы", { user: 2 });
    assert.equal(sqlite.prepare("SELECT count(*) AS total FROM ml_gift_admin_drafts").get().total, 0);
    sqlite.exec("CREATE TABLE link_requests (code TEXT, telegram_user_id INTEGER, expires_at INTEGER, confirmed INTEGER)");
    sqlite.exec("INSERT INTO link_requests VALUES ('test-link', 2, unixepoch() + 300, 0)");
    await send("/start test-link", { user: 2 });
    assert.equal(sqlite.prepare("SELECT confirmed FROM link_requests").get().confirmed, 1);
    assert.equal(replies.at(-1).chat_id, 2);

    const credit = await draft("Начислить баллы", "2 250");
    await send(credit, { user: 2 });
    assert.equal((await call("me", 2)).balance, 100);
    await Promise.all([send(credit), send(credit)]);
    assert.equal((await call("me", 2)).balance, 350);
    assert.deepEqual((await call("me", 2)).history.map(row => row.delta), [250, 100]);

    const cancelled = await draft("Начислить баллы", "2 300");
    await send("Отмена");
    const next = await draft("Начислить баллы", "2 400");
    await send(cancelled);
    assert.equal((await call("me", 2)).balance, 350);
    sqlite.exec("UPDATE ml_gift_admin_drafts SET expires_at = unixepoch() - 1");
    await send(next);
    assert.equal((await call("me", 2)).balance, 350);

    const create = await draft("Создать серию", "snow | Снежная ночь | https://t.me/nft/Snow-12 | 50 | 2");
    await send(create);
    await send(create);
    const model = (await call("catalog")).models.find(row => row.id === "snow");
    assert.equal(model.edition_size, 2);
    assert.equal(model.price, 50);
    assert.equal(model.source_slug, "Snow-12");
    assert.equal(model.icon, "🎁");
    await send(await draft("Создать серию", "snow | Другая | Moon-31 | 75 | 3"));
    assert.match(replies.at(-1).text, /код уже занят/);

    const issue = await draft("Выдать лимитку", "snow 2");
    await send(issue, { user: 2 });
    assert.equal((await call("users/2")).gifts.length, 0);
    await send(issue);
    await send(issue);
    const received = (await call("users/2")).gifts;
    assert.equal(received.length, 1);
    assert.equal(received[0].edition_number, 1);
    assert.equal(received[0].owner_id, 2);
    assert.equal(received[0].maker_id, admin);
    assert.equal(received[0].source_slug, "Snow-12");
    assert.equal((await call("me", 2)).balance, 350);
    assert.equal((await operate(1, "buy", { model: "snow" })).ok, true);
    assert.equal((await call("users/1")).gifts[0].edition_number, 2);
    await send(await draft("Выдать лимитку", "snow 2"));
    assert.match(replies.at(-1).text, /Тираж закончился/);
    assert.equal((await call("users/2")).gifts.length, 1);
    assert.equal((await operate(2, "wear", { gift: received[0].id })).ok, true);
    assert.equal((await operate(2, "send", { gift: received[0].id, target: 1 })).ok, true);
    assert.equal((await call("users/1")).gifts.length, 2);
});

test("Telegram transfers require the owner's business connection and consume confirmations once", async t => {
    const { sqlite, DB } = await setup();
    sqlite.exec(adminSchema);
    const admin = 109;
    const env = { DB, TELEGRAM_WEBHOOK_SECRET: "test-secret", GIFT_ADMIN_TELEGRAM_ID: String(admin) };
    const replies = [];
    const transfers = [];
    let owner = admin;
    let failTransfer = false;
    t.mock.method(globalThis, "fetch", async (url, options) => {
        const method = url.split("/").at(-1);
        const body = JSON.parse(options.body);
        switch (method) {
            case "sendMessage":
                replies.push(body);
                return Response.json({ ok: true });
            case "getBusinessConnection":
                assert.equal(body.business_connection_id, "stock");
                return Response.json({ ok: true, result: {
                    id: "stock", is_enabled: true, user: { id: owner },
                    rights: { can_transfer_and_upgrade_gifts: true, can_transfer_stars: true },
                } });
            case "getBusinessAccountGifts":
                assert.equal(body.exclude_from_blockchain, true);
                if (!body.offset) return Response.json({ ok: true, result: { gifts: [], next_offset: "next" } });
                return Response.json({ ok: true, result: { gifts: [
                    { type: "unique", gift: { name: "Snow-12" }, owned_gift_id: "one", can_be_transferred: true, transfer_star_count: 7 },
                    { type: "unique", gift: { name: "Snow-15" }, owned_gift_id: "two", can_be_transferred: true, transfer_star_count: 0 },
                    { type: "unique", gift: { name: "Snow-20" }, owned_gift_id: "three", can_be_transferred: true },
                ] } });
            case "transferGift":
                transfers.push(body);
                if (failTransfer) throw new Error("ambiguous response");
                return Response.json({ ok: true, result: true });
            default:
                assert.fail(method);
        }
    });

    async function update(body, secret = env.TELEGRAM_WEBHOOK_SECRET) {
        return worker.fetch(new Request("https://worker.test/telegram/webhook", {
            method: "POST",
            headers: { "X-Telegram-Bot-Api-Secret-Token": secret },
            body: JSON.stringify(body),
        }), env);
    }

    let messageId = 0;
    async function send(text, user = admin) {
        const result = await update({ message: {
            text, message_id: ++messageId, from: { id: user }, chat: { id: user, type: "private" },
        } });
        assert.equal(result.status, 200);
        return replies.at(-1);
    }

    const connection = { id: "stock", is_enabled: true, user: { id: admin } };
    assert.equal((await update({ business_connection: connection }, "wrong")).status, 403);
    await update({ business_connection: { ...connection, user: { id: 2 } } });
    assert.equal(sqlite.prepare("SELECT count(*) AS total FROM ml_gift_telegram_connections").get().total, 0);
    await update({ business_connection: connection });
    owner = 2;
    assert.match((await send("/transfergift Snow-12 222")).text, /подключи бота/);
    owner = admin;
    assert.match((await send("/transfergift Snow-20 222")).text, /доступного для передачи/);
    const offer = await send("/transfergift https://t.me/nft/Snow-12 222");
    assert.match(offer.text, /222[\s\S]*7 Telegram Stars/);
    const confirmation = offer.reply_markup.keyboard[0][0];
    await send(confirmation, 2);
    owner = 2;
    await send(confirmation);
    assert.equal(transfers.length, 0);
    owner = admin;
    await Promise.all([send(confirmation), send(confirmation)]);
    assert.deepEqual(transfers, [{ business_connection_id: "stock", owned_gift_id: "one", new_owner_chat_id: 222, star_count: 7 }]);

    const second = await send("/transfergift Snow-15 333");
    failTransfer = true;
    assert.match((await send(second.reply_markup.keyboard[0][0])).text, /не подтвердил результат/);
    await send(second.reply_markup.keyboard[0][0]);
    assert.match((await send("/transfergift Snow-15 333")).text, /уже есть отправка/);
    assert.deepEqual(transfers.slice(1), [{ business_connection_id: "stock", owned_gift_id: "two", new_owner_chat_id: 333 }]);
});
