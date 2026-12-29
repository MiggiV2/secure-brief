import assert from "node:assert/strict";
import { test } from "node:test";
import { createBotCheck } from "../../main/resources/META-INF/resources/js/turnstile.js";

function fakeApi(react) {
  const api = {
    rendered: [],
    removed: [],
    render(container, options) {
      api.rendered.push({ container, options });
      queueMicrotask(() => react(options));
      return `widget-${api.rendered.length}`;
    },
    remove: (widget) => api.removed.push(widget),
  };
  return api;
}

const checkWith = (api, options = {}) =>
  createBotCheck({ siteKey: "site", container: "#bot-check", lang: "de", loadApi: async () => api, ...options });

test("loads nothing without a site key", async () => {
  // given
  const check = createBotCheck({
    siteKey: undefined,
    loadApi: () => assert.fail("must not load Cloudflare"),
  });

  // when
  const token = await check();

  // then
  assert.equal(token, undefined);
});

test("returns a fresh token for every attempt and cleans up", async () => {
  // given
  let issued = 0;
  const api = fakeApi((options) => options.callback(`token-${(issued += 1)}`));
  const check = checkWith(api);

  // when
  const tokens = [await check(), await check()];

  // then
  assert.deepEqual(tokens, ["token-1", "token-2"]);
  assert.deepEqual(api.removed, ["widget-1", "widget-2"]);
});

test("stays invisible unless Cloudflare needs an interaction", async () => {
  // given
  const api = fakeApi((options) => options.callback("token"));

  // when
  await checkWith(api)();

  // then
  const [{ container, options }] = api.rendered;
  assert.equal(container, "#bot-check");
  assert.equal(options.sitekey, "site");
  assert.equal(options.appearance, "interaction-only");
  assert.equal(options.language, "de");
});

for (const callback of ["error-callback", "timeout-callback", "unsupported-callback"]) {
  test(`fails with BOT_CHECK on ${callback} and cleans up`, async () => {
    // given
    const api = fakeApi((options) => options[callback]("300010"));

    // when & then
    await assert.rejects(checkWith(api)(), { code: "BOT_CHECK" });
    assert.deepEqual(api.removed, ["widget-1"]);
  });
}

test("fails with BOT_CHECK when the script is blocked", async () => {
  // given
  const check = checkWith(null, { loadApi: () => Promise.reject(new Error("blocked")) });

  // when & then
  await assert.rejects(check(), { code: "BOT_CHECK" });
});

test("gives up when the script never finishes loading", { timeout: 1000 }, async () => {
  // given
  const keepAlive = setTimeout(() => {}, 900);
  const check = checkWith(null, { loadApi: () => new Promise(() => {}), patience: 10 });

  // when & then
  await assert.rejects(check(), { code: "BOT_CHECK" });
  clearTimeout(keepAlive);
});

test("gives up when Cloudflare never answers", async () => {
  // given
  const api = fakeApi(() => {});

  // when & then
  await assert.rejects(checkWith(api, { patience: 10 })(), { code: "BOT_CHECK" });
});

test("waits for people who have to interact", async () => {
  // given
  const api = fakeApi((options) => {
    options["before-interactive-callback"]();
    setTimeout(() => options.callback("token"), 40);
  });

  // when
  const token = await checkWith(api, { patience: 10 })();

  // then
  assert.equal(token, "token");
});
