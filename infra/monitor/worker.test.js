// 실행: node --test
import assert from "node:assert/strict";
import { createHash, createVerify, generateKeyPairSync } from "node:crypto";
import { beforeEach, test } from "node:test";
import worker from "./worker.js";

const { privateKey, publicKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
const TB = 1e12;
let oci, sent, stops, env;

beforeEach(() => {
  oci = { bytes: 0, cost: 0, state: "RUNNING", fail: "", telegramOk: true };
  sent = [];
  stops = 0;
  const saved = new Map();
  env = {
    OCI_PRIVATE_KEY: privateKey.export({ type: "pkcs8", format: "pem" }),
    OCI_KEY_ID: "tenancy/user/fingerprint",
    SERVER_ID: "server",
    TELEGRAM_TOKEN: "token",
    TELEGRAM_CHAT_ID: "1",
    STATE: { get: async (k) => saved.get(k) ?? null, put: async (k, v) => saved.set(k, v) },
  };
});

globalThis.fetch = async (address, { method, headers, body }) => {
  const url = new URL(address);
  if (url.host === "api.telegram.org") {
    if (oci.telegramOk) sent.push(JSON.parse(body).text);
    return new Response("{}", { status: oci.telegramOk ? 200 : 500 });
  }
  checkSignature(url, method, headers, body);
  const service = url.host.split(".")[0];
  if (service === oci.fail) return new Response("{}", { status: 500 });
  if (service === "telemetry") {
    assert.equal(JSON.parse(new TextDecoder().decode(body)).resolution, "1h");
    return Response.json([{ aggregatedDatapoints: [{ value: oci.bytes }, { value: 0 }] }]);
  }
  if (service === "usageapi") return Response.json({ items: [{ computedAmount: oci.cost, currency: "USD" }] });
  assert.equal(url.pathname, "/20160918/instances/server");
  if (method === "POST") {
    assert.equal(url.search, "?action=SOFTSTOP");
    stops += 1;
  }
  return Response.json({ lifecycleState: oci.state });
};

function checkSignature(url, method, headers, body) {
  const auth = Object.fromEntries([...headers.authorization.matchAll(/(\w+)="([^"]*)"/g)].map((m) => [m[1], m[2]]));
  const values = { ...headers, host: url.host, "(request-target)": `${method.toLowerCase()} ${url.pathname}${url.search}` };
  const text = auth.headers.split(" ").map((name) => `${name}: ${values[name]}`).join("\n");
  assert.ok(createVerify("RSA-SHA256").update(text).verify(publicKey, auth.signature, "base64"));
  if (method === "POST") {
    assert.equal(headers["x-content-sha256"], createHash("sha256").update(body).digest("base64"));
    assert.equal(headers["content-length"], String(body.length));
  }
}

const run = (time = "2026-12-16T05:10:00Z") => worker.scheduled({ scheduledTime: Date.parse(time) }, env);

test("평소에는 조용하고, 아침에만 요약을 보낸다", async () => {
  await run();
  assert.deepEqual(sent, []);
  await run("2026-12-16T00:10:00Z");
  assert.equal(sent.length, 1);
  assert.match(sent[0], /서버 상태 RUNNING/);
});

test("5TB를 넘으면 한 달에 한 번만 알리고 서버는 끄지 않는다", async () => {
  oci.bytes = 5 * TB;
  await run();
  await run();
  assert.equal(sent.length, 1);
  assert.equal(stops, 0);
  await run("2027-01-16T05:10:00Z");
  assert.equal(sent.length, 2);
});

test("8TB를 넘으면 서버를 끄고, 이미 꺼져 있으면 아무것도 하지 않는다", async () => {
  oci.bytes = 8 * TB;
  await run();
  assert.equal(stops, 1);
  assert.equal(sent.length, 1);
  oci.state = "STOPPED";
  await run();
  assert.equal(stops, 1);
  assert.equal(sent.length, 1);
});

test("텔레그램이나 요금 조회가 실패해도 서버는 끈다", async () => {
  oci.bytes = 8 * TB;
  oci.telegramOk = false;
  await assert.rejects(run());
  assert.equal(stops, 1);
  oci.telegramOk = true;
  oci.fail = "usageapi";
  await assert.rejects(run());
  assert.equal(stops, 2);
});

test("요금이 생기면 한 번 알린다", async () => {
  oci.cost = 0.01;
  await run();
  await run();
  assert.equal(sent.length, 1);
  assert.match(sent[0], /0\.01 USD/);
});

test("서버를 찾지 못하면 아침에 알린다", async () => {
  oci.fail = "iaas";
  await assert.rejects(run("2026-12-16T00:10:00Z"));
  assert.match(sent[0], /감시 실패: OCI iaas 500/);
});

test("트래픽을 조회하지 못하면 알린다", async () => {
  oci.fail = "telemetry";
  await assert.rejects(run());
  assert.match(sent[0], /감시 실패: OCI telemetry 500/);
});
