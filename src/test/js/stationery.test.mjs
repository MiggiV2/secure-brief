import assert from "node:assert/strict";
import { test } from "node:test";
import {
  addressee,
  applyStationery,
  describeError,
  describeLength,
  formatDuration,
  formatRemaining,
  initialOf,
  normalizePaper,
  normalizeSize,
  sender,
} from "../../main/resources/META-INF/resources/js/stationery.js";

const messages = {
  msgLetterFor: "Für",
  msgLetterFrom: "von",
  msgForYou: "Für dich",
  msgErrorRate: "Zu viele Anfragen, wieder in",
  msgErrorTooLarge: "Zu lang",
  msgErrorOpen: "Schon offen",
  msgErrorGone: "Weg",
  msgErrorBot: "Kein Mensch",
  msgErrorGeneric: "Fehler",
  msgLengthLeft: "Noch %s Zeichen",
  msgLengthOver: "%s Zeichen zu lang",
};

function stubElement() {
  const properties = {};
  return { dataset: {}, properties, style: { setProperty: (name, value) => (properties[name] = value) } };
}

test("clamps the writing size to the allowed range", () => {
  // given
  const inputs = [24, "30", 1, 9999];

  // when
  const sizes = inputs.map(normalizeSize);

  // then
  assert.deepEqual(sizes, [24, 30, 18, 34]);
});

test("falls back to the default size for unusable values", () => {
  // given
  const inputs = [undefined, null, NaN, "24px; color: red", -5, 0, Infinity];

  // when
  const sizes = inputs.map(normalizeSize);

  // then
  assert.deepEqual(sizes, inputs.map(() => 24));
});

test("accepts only known papers", () => {
  // given
  const inputs = ["sage", "url(https://evil.example)", undefined];

  // when
  const papers = inputs.map(normalizePaper);

  // then
  assert.deepEqual(papers, ["sage", "cream", "cream"]);
});

test("applies known stationery unchanged", () => {
  // given
  const element = stubElement();

  // when
  applyStationery(element, { paper: "kraft", ink: "wine", font: "elite", size: 20 });

  // then
  assert.deepEqual(element.dataset, { paper: "kraft", ink: "wine", font: "elite" });
  assert.deepEqual(element.properties, { "--size": "20px" });
});

test("replaces unknown stationery from a foreign letter with defaults", () => {
  // given
  const element = stubElement();

  // when
  applyStationery(element, { paper: "<b>", ink: "__proto__", font: 7, size: "1px;x" });

  // then
  assert.deepEqual(element.dataset, { paper: "cream", ink: "night", font: "caveat" });
  assert.deepEqual(element.properties, { "--size": "24px" });
});

test("takes the first visible character as initial", () => {
  // given
  const names = [" michael", "émile", "👩‍👧 Mama", "", undefined];

  // when
  const initials = names.map(initialOf);

  // then
  assert.deepEqual(initials, ["M", "É", "👩‍👧", "♥", "♥"]);
});

test("addresses letters with and without names", () => {
  // given
  const name = "Joline";

  // when
  const lines = [addressee(name, messages), addressee("", messages), sender(name, messages), sender("", messages)];

  // then
  assert.deepEqual(lines, ["Für Joline", "Für dich", "von Joline", ""]);
});

test("shows the two largest units of a duration", () => {
  // given
  const durations = [2 * 86_400_000 + 3 * 3_600_000 + 60_000, 3_600_000, 61_000, 500, -1];

  // when
  const texts = durations.map((duration) => formatDuration(duration, "de"));

  // then
  assert.deepEqual(texts, ["2 Tage 3 Stunden", "1 Stunde 0 Minuten", "1 Minute 1 Sekunde", "1 Sekunde", "0 Sekunden"]);
});

test("mentions the text length only close to the limit and beyond", () => {
  // given
  const lengths = [0, 10_999, 11_000, 12_000, 12_001, 13_250];

  // when
  const notices = lengths.map((length) => describeLength(length, 12_000, messages, "de"));

  // then
  assert.deepEqual(notices, [
    { text: "", tooLong: false },
    { text: "", tooLong: false },
    { text: "Noch 1.000 Zeichen", tooLong: false },
    { text: "Noch 0 Zeichen", tooLong: false },
    { text: "1 Zeichen zu lang", tooLong: true },
    { text: "1.250 Zeichen zu lang", tooLong: true },
  ]);
});

test("describes errors for people", () => {
  // given
  const { msgErrorTooLarge, ...withoutTooLarge } = messages;

  // when
  const texts = [
    describeError({ status: 429, retryAfter: 90 }, messages, "de"),
    describeError({ status: 429 }, messages, "de"),
    describeError({ status: 413 }, messages, "de"),
    describeError({ status: 413 }, withoutTooLarge, "de"),
    describeError({ status: 0 }, messages, "de"),
    describeError({ status: 409 }, messages, "de"),
    describeError({ status: 404 }, messages, "de"),
    describeError({ status: 404 }, { msgErrorGeneric: "Fehler" }, "de"),
    describeError({ status: 403, code: "BOT_CHECK" }, messages, "de"),
    describeError({ code: "BOT_CHECK" }, messages, "de"),
  ];

  // then
  assert.deepEqual(texts, [
    "Zu viele Anfragen, wieder in 1 Minute 30 Sekunden.",
    "Zu viele Anfragen, wieder in 1 Minute 0 Sekunden.",
    "Zu lang",
    "Fehler",
    "Fehler",
    "Schon offen",
    "Weg",
    "Fehler",
    "Kein Mensch",
    "Kein Mensch",
  ]);
});

test("shortens the remaining time to what matters", () => {
  // given
  const minute = 60_000;
  const inputs = [360 * 1440 + 90, 2 * 1440, 1440 + 61, 125, 60, 59, 0.2].map((minutes) => minutes * minute);

  // when
  const texts = inputs.map((milliseconds) => formatRemaining(milliseconds, "de"));

  // then
  assert.deepEqual(texts, ["360 Tage", "2 Tage", "1 Tag 1 Stunde", "2 Stunden 5 Minuten", "1 Stunde", "59 Minuten", "1 Minute"]);
});
