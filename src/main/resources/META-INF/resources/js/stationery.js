const PAPERS = ["cream", "butter", "rose", "sage", "sky", "kraft"];
const INKS = ["night", "sepia", "wine", "forest", "violet"];
const FONTS = ["caveat", "kalam", "dancing", "apple", "newsreader", "elite"];
const SIZE = { min: 18, max: 34, fallback: 24 };

const oneOf = (allowed, value) => (allowed.includes(value) ? value : allowed[0]);

export const normalizePaper = (value) => oneOf(PAPERS, value);

export function normalizeSize(value) {
  const size = Number(value);
  return Number.isFinite(size) && size > 0 ? Math.min(SIZE.max, Math.max(SIZE.min, size)) : SIZE.fallback;
}

export function applyStationery(element, { paper, ink, font, size }) {
  element.dataset.paper = normalizePaper(paper);
  element.dataset.ink = oneOf(INKS, ink);
  element.dataset.font = oneOf(FONTS, font);
  element.style.setProperty("--size", `${normalizeSize(size)}px`);
}

export function initialOf(name) {
  const [first] = new Intl.Segmenter().segment((name ?? "").trim());
  return first ? first.segment.toLocaleUpperCase() : "♥";
}

export function addressee(name, messages) {
  return name ? `${messages.msgLetterFor} ${name}` : messages.msgForYou;
}

export function sender(name, messages) {
  return name ? `${messages.msgLetterFrom} ${name}` : "";
}

export function showEnvelope(root, { to, from, paper }, messages) {
  root.querySelector("#envelope").dataset.paper = normalizePaper(paper);
  root.querySelector("#envelope-to").textContent = addressee(to, messages);
  root.querySelector("#envelope-from").textContent = sender(from, messages);
  for (const slot of root.querySelectorAll("[data-initial]")) {
    slot.textContent = initialOf(from);
  }
}

export function formatDate(iso, lang) {
  return new Intl.DateTimeFormat(lang, { dateStyle: "full", timeStyle: "short" }).format(new Date(iso));
}

export function formatUnit(value, unit, lang) {
  return new Intl.NumberFormat(lang, { style: "unit", unit, unitDisplay: "long" }).format(value);
}

export function formatDuration(milliseconds, lang) {
  const totalSeconds = Math.max(0, Math.ceil(milliseconds / 1000));
  const parts = [
    [Math.floor(totalSeconds / 86400), "day"],
    [Math.floor(totalSeconds / 3600) % 24, "hour"],
    [Math.floor(totalSeconds / 60) % 60, "minute"],
    [totalSeconds % 60, "second"],
  ];
  const first = parts.findIndex(([value]) => value > 0);
  const visible = first === -1 ? parts.slice(-1) : parts.slice(first, first + 2);
  return visible.map(([value, unit]) => formatUnit(value, unit, lang)).join(" ");
}

export function describeError(error, messages, lang) {
  if (error.status === 429) {
    return `${messages.msgErrorRate} ${formatDuration((Number(error.retryAfter) || 60) * 1000, lang)}.`;
  }
  if (error.status === 413) {
    return messages.msgErrorTooLarge ?? messages.msgErrorGeneric;
  }
  return messages.msgErrorGeneric;
}
