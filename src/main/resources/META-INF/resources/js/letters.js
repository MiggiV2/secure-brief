import { deleteLetter, getLetter } from "./api.js";
import { browserShelf, goneReason, groupByState } from "./shelf.js";
import {
  addressee,
  copyText,
  describeError,
  formatDate,
  formatRemaining,
  initialOf,
  letterLink,
  normalizePaper,
} from "./stationery.js";

const messages = document.querySelector("#app").dataset;
const lang = document.documentElement.lang;
const notice = document.querySelector("#notice");
const shelf = browserShelf();
const GONE_TEXT = { read: messages.msgGoneRead, expired: messages.msgGoneExpired, deleted: messages.msgGoneDeleted };

const fromTemplate = (id) => document.querySelector(id).content.firstElementChild.cloneNode(true);

function letterCard(entry, isOpen) {
  const card = fromTemplate("#letter-card");
  const envelope = card.querySelector(".envelope");
  const name = addressee(entry.to, messages);
  const [remainingUntil, remainingLabel, dateLabel] = isOpen
    ? [entry.expiresAt, messages.msgReadableFor, messages.msgOpenSince]
    : [entry.openAt, messages.msgOpensIn, messages.msgOpensAt];

  envelope.dataset.paper = normalizePaper(entry.paper);
  envelope.querySelector(".envelope-names").textContent = name;
  envelope.querySelector(".wax span").textContent = initialOf(entry.from);
  if (isOpen) {
    envelope.classList.add("is-open");
  } else {
    envelope.href = `/#edit=${entry.id}`;
    envelope.title = messages.msgEdit;
  }
  card.querySelector(".when").textContent =
    `${remainingLabel} ${formatRemaining(Date.parse(remainingUntil) - Date.now(), lang)}`;
  card.querySelector(".date").textContent = `${dateLabel} ${formatDate(entry.openAt, lang)}`;
  card.querySelector(".copy").addEventListener("click", ({ currentTarget }) => copyLink(currentTarget, entry));
  card.querySelector(".trash").addEventListener("click", () => remove(entry, name));
  return card;
}

function pastRow(entry) {
  const row = fromTemplate("#past-row");
  row.querySelector("strong").textContent = addressee(entry.to, messages);
  row.querySelector("span").textContent = GONE_TEXT[entry.gone];
  row.querySelector("button").addEventListener("click", () => {
    shelf.forget(entry.id);
    render();
  });
  return row;
}

function render() {
  const entries = shelf.all();
  const { sealed, open, gone } = groupByState(entries, Date.now());
  fill("#sealed", sealed.map((entry) => letterCard(entry, false)));
  fill("#open", open.map((entry) => letterCard(entry, true)));
  fill("#gone", gone.map(pastRow));
  document.querySelector("#summary").textContent = summarize(sealed);
  document.querySelector("#empty").hidden = entries.length > 0;
  document.querySelector("#note").hidden = entries.length === 0;
}

function fill(selector, items) {
  const section = document.querySelector(selector);
  section.hidden = items.length === 0;
  section.querySelector("ul").replaceChildren(...items);
}

function summarize(sealed) {
  if (sealed.length === 0) return "";
  const waiting = sealed.length === 1 ? messages.msgWaitingOne : messages.msgWaitingMany;
  return `${sealed.length} ${waiting} ${messages.msgNext} ${addressee(sealed[0].to, messages)}.`;
}

async function copyLink(button, { masterKey }) {
  try {
    await copyText(button, letterLink(masterKey), messages.msgCopied);
  } catch {
    notice.textContent = letterLink(masterKey);
  }
}

async function remove({ id, manageToken }, name) {
  if (!confirm(`${name}: ${messages.msgDeleteConfirm}`)) return;
  try {
    await deleteLetter(id, manageToken);
  } catch (error) {
    if (error.status !== 404) {
      notice.textContent = describeError(error, messages, lang);
      return;
    }
  }
  shelf.forget(id);
  notice.textContent = messages.msgDeleted;
  render();
}

async function findGoneLetters() {
  const { sealed, open } = groupByState(shelf.all(), Date.now());
  for (const entry of [...sealed, ...open]) {
    try {
      await getLetter(entry.id);
    } catch (error) {
      if (error.status !== 404) return;
      shelf.update(entry.id, { gone: goneReason(entry, Date.now()) });
      render();
    }
  }
}

document.querySelector("#forget").addEventListener("click", () => {
  if (!confirm(messages.msgForgetConfirm)) return;
  shelf.clear();
  render();
});
addEventListener("storage", render);
addEventListener("pageshow", ({ persisted }) => persisted && render());

if (location.hash === "#updated") {
  notice.textContent = messages.msgUpdated;
  history.replaceState(null, "", location.pathname);
}
render();
setInterval(() => {
  const inUse = document.querySelector(".letters :focus-visible, .letters :disabled");
  if (!inUse) render();
}, 60_000);
findGoneLetters();
