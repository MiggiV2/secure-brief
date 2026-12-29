const API_URL = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";
const PATIENCE = 30_000;

export class BotCheckError extends Error {
  constructor(reason) {
    super(`Bot check failed: ${reason}`);
    this.name = "BotCheckError";
    this.code = "BOT_CHECK";
  }
}

export function createBotCheck({ siteKey, container, lang, loadApi = loadTurnstile, patience = PATIENCE }) {
  if (!siteKey) return async () => undefined;
  return async () => {
    const api = await within(patience, loadApi()).catch(() => {
      throw new BotCheckError("script not loaded");
    });
    return solve(api, container, { sitekey: siteKey, language: lang }, patience);
  };
}

function within(milliseconds, promise) {
  let timer;
  const deadline = new Promise((_, reject) => {
    timer = setTimeout(reject, milliseconds, new Error("timed out"));
  });
  return Promise.race([promise, deadline]).finally(() => clearTimeout(timer));
}

async function solve(api, container, options, patience) {
  let widget;
  let timer;
  try {
    return await new Promise((resolve, reject) => {
      const fail = (reason) => reject(new BotCheckError(reason));
      timer = setTimeout(fail, patience, "no answer");
      widget = api.render(container, {
        ...options,
        action: "create-letter",
        appearance: "interaction-only",
        retry: "never",
        "response-field": false,
        callback: resolve,
        "before-interactive-callback": () => clearTimeout(timer),
        "error-callback": (code) => {
          fail(code);
          return true;
        },
        "timeout-callback": () => fail("interaction timed out"),
        "unsupported-callback": () => fail("browser not supported"),
      });
    });
  } finally {
    clearTimeout(timer);
    if (widget !== undefined) api.remove(widget);
  }
}

function loadTurnstile() {
  if (globalThis.turnstile) return Promise.resolve(globalThis.turnstile);
  return new Promise((resolve, reject) => {
    const script = document.createElement("script");
    script.src = API_URL;
    script.addEventListener("load", () => resolve(globalThis.turnstile));
    script.addEventListener("error", () => {
      script.remove();
      reject(new Error("blocked"));
    });
    document.head.append(script);
  });
}
