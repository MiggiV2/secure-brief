import { confirmRead, getLetter, openLetterRemote } from "./api.js";
import { DecryptionError, deriveAccessToken, deriveLetterId, openEnvelope, openLetter } from "./crypto.js";
import { addressee, applyStationery, describeError, formatDate, formatDuration, showEnvelope } from "./stationery.js";

const OPENING_MS = matchMedia("(prefers-reduced-motion: reduce)").matches ? 0 : 1500;
const POLL_FLOOR_MS = 1000;

const messages = document.querySelector("#app").dataset;
const lang = document.documentElement.lang;
const masterKey = location.hash.slice(1);
const views = ["loading", "closed", "opened", "failed"];
const envelopeElement = document.querySelector("#envelope");
const openButton = document.querySelector("#open");
const statusLine = document.querySelector("#status");
const countdownLine = document.querySelector("#countdown");

let id;
let info;
let ticking;

const wait = (milliseconds) => new Promise((resolve) => setTimeout(resolve, milliseconds));

function show(view) {
  for (const name of views) {
    document.querySelector(`#${name}`).hidden = name !== view;
  }
}

function fail(title, text, retry = false) {
  clearInterval(ticking);
  document.querySelector("#failed-title").textContent = title;
  document.querySelector("#failed-text").textContent = text;
  document.querySelector("#retry").hidden = !retry;
  show("failed");
  document.querySelector("#failed-title").focus();
}

function handleError(error) {
  if (error instanceof DecryptionError) {
    fail(messages.msgKeyTitle, messages.msgKeyText);
  } else if (error.status === 404 || error.status === 400) {
    fail(messages.msgGoneTitle, messages.msgGoneText);
  } else {
    fail(messages.msgErrorTitle, describeError(error, messages, lang), true);
  }
}

function showReady() {
  clearInterval(ticking);
  envelopeElement.classList.remove("is-waiting");
  statusLine.textContent = messages.msgReadyHint;
  countdownLine.hidden = true;
  openButton.hidden = false;
}

function showCountdown() {
  const clockOffset = Date.parse(info.serverTime) - Date.now();
  const opensAt = Date.parse(info.openAt);
  statusLine.textContent = `${messages.msgSealedUntil} ${formatDate(info.openAt, lang)}`;
  countdownLine.hidden = false;
  envelopeElement.classList.add("is-waiting");
  openButton.hidden = true;
  const tick = () => {
    const remaining = opensAt - Date.now() - clockOffset;
    countdownLine.textContent = formatDuration(remaining, lang);
    if (remaining <= 0) {
      clearInterval(ticking);
      setTimeout(load, POLL_FLOOR_MS);
    }
  };
  clearInterval(ticking);
  ticking = setInterval(tick, 1000);
  tick();
}

async function load() {
  try {
    id = await deriveLetterId(masterKey);
    info = await getLetter(id);
    const envelope = await openEnvelope(masterKey, info.envelope);
    showEnvelope(document.querySelector("#closed"), envelope, messages);
    document.querySelector("#burn-hint").hidden = !info.burnAfterReading;
    show("closed");
    if (info.state === "OPEN") showReady();
    else showCountdown();
  } catch (error) {
    handleError(error);
  }
}

function renderLetter(letter) {
  const sheet = document.querySelector("#sheet");
  applyStationery(sheet, letter);
  document.querySelector("#letter-to").textContent = letter.to ? addressee(letter.to, messages) : "";
  document.querySelector("#letter-text").textContent = letter.text;
  document.querySelector("#letter-from").textContent = letter.from ?? "";
}

async function settleFate(accessToken) {
  const fate = document.querySelector("#fate");
  if (!info.burnAfterReading) {
    fate.textContent = `${messages.msgReadableUntil} ${formatDate(info.expiresAt, lang)}`;
    return;
  }
  try {
    await confirmRead(id, accessToken);
    fate.textContent = messages.msgBurned;
  } catch {
    fate.textContent = messages.msgBurnFailed;
  }
}

async function breakSeal() {
  const errorLine = document.querySelector("#open-error");
  errorLine.textContent = "";
  openButton.disabled = true;
  try {
    const accessToken = await deriveAccessToken(masterKey);
    const { letter: blob } = await openLetterRemote(id, accessToken);
    renderLetter(await openLetter(masterKey, blob));
    envelopeElement.classList.add("is-opening");
    await wait(OPENING_MS);
    show("opened");
    document.querySelector("#sheet").focus({ preventScroll: true });
    await settleFate(accessToken);
  } catch (error) {
    if (error.code === "SEALED") await load();
    else if (error.status === 404 || error instanceof DecryptionError) handleError(error);
    else errorLine.textContent = describeError(error, messages, lang);
  } finally {
    openButton.disabled = false;
  }
}

openButton.addEventListener("click", breakSeal);
document.querySelector("#print").addEventListener("click", () => print());
document.querySelector("#retry").addEventListener("click", () => {
  show("loading");
  load();
});
addEventListener("hashchange", () => location.reload());
load();
