import { createLetter, deleteLetter, getOwnLetter, updateLetter } from "./api.js";
import { generateMasterKey, openLetter, sealLetter } from "./crypto.js";
import { browserShelf } from "./shelf.js";
import {
  applyStationery,
  copyText,
  describeError,
  describeLength,
  formatDate,
  formatUnit,
  initialOf,
  letterLink,
  showEnvelope,
} from "./stationery.js";
import { createBotCheck } from "./turnstile.js";

const DAY = 86_400_000;
const RETENTION_CHOICES = [1, 7, 14, 30, 90, 180, 365];

const app = document.querySelector("#app");
const messages = app.dataset;
const lang = document.documentElement.lang;
const form = document.querySelector("#write");
const sheet = document.querySelector("#sheet");
const text = document.querySelector("#text");
const textLength = document.querySelector("#text-length");
const to = document.querySelector("#to");
const from = document.querySelector("#from");
const openAt = document.querySelector("#open-at");
const errorLine = document.querySelector("#error");
const sealButton = document.querySelector("#seal-button");
const sealLabel = document.querySelector("#seal-label");

const shelf = browserShelf();
const checkForBot = createBotCheck({ siteKey: messages.turnstileSiteKey, container: "#bot-check", lang });
const editId = new URLSearchParams(location.hash.slice(1)).get("edit");
const editing = shelf.find(editId);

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

function lengthNotice() {
  return describeLength(text.value.length, Number(text.dataset.maxLength), messages, lang);
}

function refreshText() {
  growText();
  const notice = lengthNotice();
  textLength.textContent = notice.text;
  textLength.classList.toggle("is-over", notice.tooLong);
  text.setAttribute("aria-invalid", notice.tooLong);
}

function refreshSheet() {
  applyStationery(sheet, stationery());
  refreshText();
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
  if (lengthNotice().tooLong) throw new RangeError(messages.msgErrorTooLarge);
  const names = { v: 1, to: to.value.trim(), from: from.value.trim() };
  const style = stationery();
  return {
    openAt: readOpenAt(),
    retentionDays: Number(document.querySelector("#retention").value),
    burnAfterReading: document.querySelector("#burn").checked,
    envelope: { ...names, paper: style.paper },
    letter: { ...names, text: text.value, ...style },
  };
}

function showSealed({ id, manageToken, expiresAt }, masterKey, draft) {
  sealed = true;
  form.reset();
  form.hidden = true;
  const stage = document.querySelector("#sealed");
  const link = letterLink(masterKey);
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
  const entry = { id, masterKey, manageToken, expiresAt, ...summaryOf(draft) };
  document.querySelector("#remember").addEventListener("click", () => remember(entry));
  document.querySelector("#forget").addEventListener("click", () => forget(id));
  remember(entry);
}

function summaryOf({ openAt: date, burnAfterReading, envelope: { to, from, paper } }) {
  return { to, from, paper, openAt: date.toISOString(), burnAfterReading };
}

function remember(entry) {
  const errorSlot = document.querySelector("#sealed-error");
  errorSlot.textContent = "";
  try {
    shelf.remember(entry);
    showRemembered(true);
  } catch {
    errorSlot.textContent = messages.msgRememberFailed;
    showRemembered(false);
  }
}

function forget(id) {
  shelf.forget(id);
  showRemembered(false);
}

function showRemembered(remembered) {
  document.querySelector("#remember-box").hidden = remembered;
  document.querySelector("#remembered").hidden = !remembered;
  document.querySelector("#withdraw-hint").hidden = remembered;
}

async function copyLink(button, linkInput) {
  try {
    await copyText(button, linkInput.value, messages.msgCopied);
  } catch {
    linkInput.focus();
  }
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
    if (shelf.find(id)) shelf.forget(id);
    document.querySelector("#remember-box").hidden = true;
    document.querySelector("#remembered").hidden = true;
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
    await (editing ? replaceLetter(draft) : sendLetter(draft));
  } catch (error) {
    errorLine.textContent = describeError(error, messages, lang);
  } finally {
    sealButton.disabled = false;
    sealLabel.textContent = label;
  }
}

async function sendLetter(draft) {
  const botToken = await checkForBot();
  const masterKey = generateMasterKey();
  const created = await createLetter({ ...(await sealLetter(masterKey, draft)), ...termsOf(draft) }, botToken);
  showSealed(created, masterKey, draft);
}

async function replaceLetter(draft) {
  const { id, masterKey, manageToken } = editing;
  const { expiresAt } = await updateLetter(id, manageToken, {
    ...(await sealLetter(masterKey, draft)),
    ...termsOf(draft),
  });
  shelf.update(id, { ...summaryOf(draft), expiresAt });
  sealed = true;
  location.href = "/letters#updated";
}

function termsOf({ openAt: date, retentionDays, burnAfterReading }) {
  return { openAt: date.toISOString(), retentionDays, burnAfterReading };
}

async function startEditing() {
  document.querySelector("#write-headline").textContent = messages.msgEditHeadline;
  document.querySelector("#write-intro").textContent = messages.msgEditIntro;
  sealLabel.textContent = messages.msgEditSeal;
  form.inert = true;
  if (!editing) {
    refuseEditing(messages.msgErrorGone);
    return;
  }
  if (Date.parse(editing.openAt) <= Date.now()) {
    refuseEditing(messages.msgErrorOpen);
    return;
  }
  try {
    const { letter } = await getOwnLetter(editing.id, editing.manageToken);
    fillForm(await openLetter(editing.masterKey, letter));
    form.inert = false;
  } catch (error) {
    refuseEditing(describeError(error, messages, lang));
  }
}

function refuseEditing(reason) {
  const intro = document.querySelector("#write-intro");
  intro.className = "error";
  intro.textContent = reason;
}

function fillForm(letter) {
  to.value = letter.to;
  from.value = letter.from;
  text.value = letter.text;
  for (const name of ["paper", "ink", "font"]) {
    form.elements[name].value = letter[name];
  }
  document.querySelector("#size").value = letter.size;
  openAt.value = toLocalInput(new Date(editing.openAt));
  document.querySelector("#burn").checked = editing.burnAfterReading;
  selectRetention(Math.round((Date.parse(editing.expiresAt) - Date.parse(editing.openAt)) / DAY));
  refreshSheet();
  refreshInitial();
}

function selectRetention(days) {
  const select = document.querySelector("#retention");
  if (![...select.options].some(({ value }) => Number(value) === days)) {
    select.add(new Option(formatUnit(days, "day", lang), days));
  }
  select.value = days;
}

fillRetention();
openAt.value = toLocalInput(tomorrowMorning());
refreshSheet();
refreshInitial();
document.querySelector("#zone").textContent = `(${Intl.DateTimeFormat().resolvedOptions().timeZone})`;

document.querySelector("#shelf-link").hidden = shelf.all().length === 0;
if (editId) startEditing();
addEventListener("hashchange", () => location.reload());

form.addEventListener("submit", seal);
document.querySelector(".tray").addEventListener("input", refreshSheet);
text.addEventListener("input", refreshText);
from.addEventListener("input", refreshInitial);
addEventListener("beforeunload", (event) => {
  if (!sealed && text.value.trim()) event.preventDefault();
});
