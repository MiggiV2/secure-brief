import { createLetter, deleteLetter } from "./api.js";
import { generateMasterKey, sealLetter } from "./crypto.js";
import { applyStationery, describeError, formatDate, formatUnit, initialOf, showEnvelope } from "./stationery.js";

const DAY = 86_400_000;
const RETENTION_CHOICES = [1, 7, 14, 30, 90, 180, 365];

const app = document.querySelector("#app");
const messages = app.dataset;
const lang = document.documentElement.lang;
const form = document.querySelector("#write");
const sheet = document.querySelector("#sheet");
const text = document.querySelector("#text");
const to = document.querySelector("#to");
const from = document.querySelector("#from");
const openAt = document.querySelector("#open-at");
const errorLine = document.querySelector("#error");
const sealButton = document.querySelector("#seal-button");
const sealLabel = document.querySelector("#seal-label");

let sealed = false;

const chosen = (name) => form.elements[name].value;

const stationery = () => ({
  paper: chosen("paper"),
  ink: chosen("ink"),
  font: chosen("font"),
  size: Number(document.querySelector("#size").value),
});

function toLocalInput(date) {
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}

function tomorrowMorning() {
  const date = new Date();
  date.setDate(date.getDate() + 1);
  date.setHours(8, 0, 0, 0);
  return date;
}

function fillRetention() {
  const max = Number(messages.maxRetentionDays);
  const fallback = Number(messages.defaultRetentionDays);
  const days = [...new Set([...RETENTION_CHOICES, fallback])].filter((d) => d <= max).sort((a, b) => a - b);
  const select = document.querySelector("#retention");
  for (const day of days) {
    select.add(new Option(formatUnit(day, "day", lang), day, day === fallback, day === fallback));
  }
}

function growText() {
  if (CSS.supports("field-sizing", "content")) return;
  text.style.height = "auto";
  text.style.height = `${text.scrollHeight}px`;
}

function refreshSheet() {
  applyStationery(sheet, stationery());
  growText();
}

function refreshInitial() {
  form.querySelector("[data-initial]").textContent = initialOf(from.value);
}

function readOpenAt() {
  const date = new Date(openAt.value);
  if (Number.isNaN(date.getTime())) throw new RangeError(messages.msgErrorDate);
  if (date.getTime() > Date.now() + Number(messages.maxOpenDelayDays) * DAY) {
    throw new RangeError(messages.msgErrorDateFar);
  }
  return date;
}

function compose() {
  if (!text.value.trim()) {
    text.focus();
    throw new RangeError(messages.msgErrorEmpty);
  }
  const names = { v: 1, to: to.value.trim(), from: from.value.trim() };
  const style = stationery();
  return {
    openAt: readOpenAt(),
    envelope: { ...names, paper: style.paper },
    letter: { ...names, text: text.value, ...style },
  };
}

function showSealed({ id, manageToken }, masterKey, draft) {
  sealed = true;
  form.reset();
  form.hidden = true;
  const stage = document.querySelector("#sealed");
  const link = `${location.origin}/b/${id}#${masterKey}`;
  const linkInput = document.querySelector("#link");
  linkInput.value = link;
  showEnvelope(stage, draft.envelope, messages);
  document.querySelector("#sealed-when").textContent =
    draft.openAt.getTime() <= Date.now()
      ? messages.msgSealedOpensNow
      : `${messages.msgSealedOpens} ${formatDate(draft.openAt, lang)}.`;
  stage.hidden = false;
  scrollTo({ top: 0 });
  document.querySelector("#sealed-headline").focus();

  linkInput.addEventListener("focus", () => linkInput.select());
  document.querySelector("#copy").addEventListener("click", (event) => copyLink(event.currentTarget, linkInput));
  offerShare(link);
  document.querySelector("#withdraw").addEventListener("click", () => withdraw(id, manageToken));
}

async function copyLink(button, linkInput) {
  const label = button.textContent;
  try {
    await navigator.clipboard.writeText(linkInput.value);
  } catch {
    linkInput.focus();
    return;
  }
  button.textContent = messages.msgCopied;
  button.disabled = true;
  setTimeout(() => {
    button.textContent = label;
    button.disabled = false;
  }, 2000);
}

function offerShare(link) {
  if (!navigator.share) return;
  const share = document.querySelector("#share");
  share.hidden = false;
  share.addEventListener("click", () => navigator.share({ title: messages.msgLetterTitle, url: link }).catch(() => {}));
}

async function withdraw(id, manageToken) {
  if (!confirm(messages.msgWithdrawConfirm)) return;
  const errorSlot = document.querySelector("#sealed-error");
  errorSlot.textContent = "";
  try {
    await deleteLetter(id, manageToken);
    document.querySelector("#link-box").hidden = true;
    document.querySelector("#withdraw-box").hidden = true;
    document.querySelector("#sealed-when").hidden = true;
    document.querySelector("#envelope").hidden = true;
    document.querySelector("#sealed-headline").textContent = messages.msgWithdrawn;
    document.querySelector("#sealed-headline").focus();
  } catch (error) {
    errorSlot.textContent = describeError(error, messages, lang);
  }
}

async function seal(event) {
  event.preventDefault();
  errorLine.textContent = "";
  let draft;
  try {
    draft = compose();
  } catch (error) {
    errorLine.textContent = error.message;
    return;
  }
  const label = sealLabel.textContent;
  sealButton.disabled = true;
  sealLabel.textContent = messages.msgSealing;
  try {
    const masterKey = generateMasterKey();
    const blobs = await sealLetter(masterKey, draft);
    const created = await createLetter({
      ...blobs,
      openAt: draft.openAt.toISOString(),
      retentionDays: Number(document.querySelector("#retention").value),
      burnAfterReading: document.querySelector("#burn").checked,
    });
    showSealed(created, masterKey, draft);
  } catch (error) {
    errorLine.textContent = describeError(error, messages, lang);
  } finally {
    sealButton.disabled = false;
    sealLabel.textContent = label;
  }
}

fillRetention();
openAt.value = toLocalInput(tomorrowMorning());
refreshSheet();
refreshInitial();
document.querySelector("#zone").textContent = `(${Intl.DateTimeFormat().resolvedOptions().timeZone})`;

form.addEventListener("submit", seal);
document.querySelector(".tray").addEventListener("input", refreshSheet);
text.addEventListener("input", growText);
from.addEventListener("input", refreshInitial);
addEventListener("beforeunload", (event) => {
  if (!sealed && text.value.trim()) event.preventDefault();
});
