import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { DatabaseSync } from "node:sqlite";
import { test } from "node:test";

const source = readFileSync(new URL("./worker.js", import.meta.url), "utf8");
const { default: worker } = await import("data:text/javascript;base64," + Buffer.from(source).toString("base64"));
const schema = readFileSync(new URL("./gifts.sql", import.meta.url), "utf8");
const freshId = () => crypto.randomUUID();

function database() {
    const sqlite = new DatabaseSync(":memory:");
    sqlite.exec("CREATE TABLE sessions (token_hash TEXT, telegram_user_id INTEGER)");
    sqlite.exec(schema);
    sqlite.exec(schema);
    function statement(query, args) {
        return {
            async run() { return sqlite.prepare(query).run(...args); },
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
    return { sqlite, call, operate };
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
