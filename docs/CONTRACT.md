# Vertrag: Krypto, API, Konfiguration

Sicherheitsstufe „praktisch“: Verschlüsselung im Browser, der Server hält den Brief-Chiffretext
bis zum Öffnungstermin zurück. Der Server sieht nie Schlüssel, Namen oder Text.

## Link

`https://<host>/b#<masterKey>`: masterKey = 16 Zufallsbytes (128 Bit), base64url ohne Padding, 22 Zeichen.
Das Fragment wird nie an den Server gesendet. Die Brief-ID steht nicht im Link, der Browser leitet sie aus dem
masterKey ab; der masterKey lässt sich aus der ID nicht zurückrechnen.

## Krypto (Web Crypto, keine Abhängigkeiten)

HKDF-SHA-256 aus masterKey, leeres Salt, `info`:

| info | Ergebnis |
| --- | --- |
| `secure-brief/v1/envelope` | AES-256-GCM-Schlüssel für den Umschlag |
| `secure-brief/v1/letter` | AES-256-GCM-Schlüssel für den Brief |
| `secure-brief/v1/access` | 32 Byte Zugriffsnachweis (`accessToken`, base64url) |
| `secure-brief/v1/id` | 16 Byte Brief-ID, als UUID formatiert |

- IV: 12 Zufallsbytes je Blob. AAD: der jeweilige info-String.
- Blob-Format: base64url(IV || Chiffretext || Tag), ein einziger String.
- Klartext ist UTF-8-JSON. Vor dem Verschlüsseln: 4 Byte Länge (big endian) + JSON + Nullbytes,
  aufgefüllt auf das nächste Vielfache von 1024 Byte (verschleiert die Länge).
- Umschlag-JSON: `{v:1, to, from, paper}`; Brief-JSON: `{v:1, to, from, text, font, paper, ink, size}`

Der Umschlag darf vor dem Termin ausgeliefert werden (eigener Schlüssel), der Brief nicht.

## API (JSON)

| Aufruf | Antwort |
| --- | --- |
| `POST /api/letters` `{id, envelope, letter, accessToken, openAt, retentionDays, burnAfterReading}`, mit Bot-Prüfung Header `X-Turnstile-Token` | 201 `{id, manageToken, openAt, expiresAt}` |
| `GET /api/letters/{id}` | 200 `{state:"SEALED"\|"OPEN", openAt, expiresAt, serverTime, burnAfterReading, envelope}` |
| `POST /api/letters/{id}/open`, Header `X-Access-Token` | 200 `{letter}`; 403 `{code:"SEALED", openAt}` vor dem Termin |
| `POST /api/letters/{id}/read`, Header `X-Access-Token` | 204; löscht den Brief, falls burnAfterReading und Termin erreicht, sonst ohne Wirkung |
| `GET /api/letters/{id}/letter`, Header `X-Manage-Token` | 200 `{letter}`, auch vor dem Termin (zum Bearbeiten) |
| `PUT /api/letters/{id}` `{envelope, letter, openAt, retentionDays, burnAfterReading}`, Header `X-Manage-Token` | 200 `{openAt, expiresAt}`; 409 ab dem Öffnungstermin |
| `DELETE /api/letters/{id}`, Header `X-Manage-Token` | 204 |

- Zeiten: ISO-8601 UTC. Fehlerkörper immer `{code, message}`, bei SEALED zusätzlich `openAt`.
- Codes: `VALIDATION` 400, `SEALED` 403, `BOT_CHECK` 403, `NOT_FOUND` 404, `CONFLICT` 409 (ID existiert bereits oder Brief ist schon offen), `TOO_LARGE` 413, `RATE_LIMITED` 429 (mit `Retry-After`), `INTERNAL` 500. Übrige 4xx wie 405 und 415 tragen `VALIDATION`.
- Ausnahme: Ein zu großer Body ohne `Content-Length` (chunked) ergibt 413 ohne Fehlerkörper.
- Unbekannt, abgelaufen, verbrannt und falsches Token sind ununterscheidbar: 404.
- Der Server speichert nur SHA-256 von accessToken und manageToken, Vergleich in konstanter Zeit.
- openAt darf jetzt oder in der Vergangenheit liegen (sofort lesbar). expiresAt = max(jetzt, openAt) + retentionDays.
- `/api`-Antworten: `Cache-Control: no-store`.

## Seiten (Qute)

`GET /` schreiben, `GET /b` öffnen, `GET /letters` eigene Briefe (rendern immer gleich, ohne DB-Zugriff).
Bearbeiten: `/#edit=<id>`.
Link-Vorschau: `/` und `/b` liefern Open-Graph-Tags mit absoluter Bild-URL aus dem Host der Anfrage. Die Vorschau ist für
alle Briefe gleich. Kein `og:url`, weil dort der Schlüssel aus dem Fragment fehlen würde.
Der Brieftext darf höchstens 12.000 Zeichen haben. Das prüft nur die Schreibseite, vor dem Versiegeln und ohne den Text zu
kürzen; der Server begrenzt den Chiffretext.
Statische Dateien unter `src/main/resources/META-INF/resources/`: `js/`, `css/`, `fonts/`, `media/`.
Kein Inline-Skript, kein Inline-Style, keine externen Requests. Einzige Ausnahme ist die Bot-Prüfung auf `/`, falls eingeschaltet.

## Bot-Prüfung (optional)

Cloudflare Turnstile, nur aktiv, wenn Site Key und Secret Key gesetzt sind. Sie gilt nur für `POST /api/letters`.

- Nur `/` erlaubt dann zusätzlich `https://challenges.cloudflare.com` in `script-src` und `frame-src`.
- Das Skript lädt erst beim Klick auf „Brief versiegeln“. Jeder Versuch holt ein neues Token.
- Der Server prüft das Token bei Cloudflare (`siteverify`), nach dem Rate-Limit und vor dem Speichern. Die Client-IP schickt er
  nicht mit.
- Fehlt das Token, lehnt Cloudflare es ab oder ist Cloudflare nicht erreichbar: 403 `BOT_CHECK`, kein Brief wird angelegt.

## Gemerkte Briefe (nur im Browser)

`localStorage`, Schlüssel `secure-brief/letters`, automatisch nach dem Versiegeln, abwählbar mit „Nicht merken“: Liste aus
`{id, masterKey, manageToken, to, from, paper, openAt, expiresAt, burnAfterReading, gone?}`. Der Brieftext wird nicht
gespeichert. Beim Bearbeiten bleiben masterKey, ID und Link gleich, jeder Blob bekommt einen neuen IV.

## Konfiguration (Präfix `brief`)

| Property | Env | Default |
| --- | --- | --- |
| `brief.rate-limit.enabled` | `BRIEF_RATE_LIMIT_ENABLED` | true |
| `brief.rate-limit.create.max` / `.window` | `BRIEF_RATE_LIMIT_CREATE_MAX` / `_WINDOW` | 10 / 1h |
| `brief.rate-limit.read.max` / `.window` | `BRIEF_RATE_LIMIT_READ_MAX` / `_WINDOW` | 120 / 1m |
| `brief.rate-limit.max-tracked-clients` | `BRIEF_RATE_LIMIT_MAX_TRACKED_CLIENTS` | 50000 |
| `brief.turnstile.site-key` / `.secret-key` | `BRIEF_TURNSTILE_SITE_KEY` / `_SECRET_KEY` | leer (aus) |
| `brief.cleanup.interval` | `BRIEF_CLEANUP_INTERVAL` | 1h |
| `brief.letter.max-ciphertext-bytes` | `BRIEF_LETTER_MAX_CIPHERTEXT_BYTES` | 65536 |
| `brief.letter.max-open-delay` | `BRIEF_LETTER_MAX_OPEN_DELAY` | 3650d |
| `brief.letter.default-retention-days` / `max-retention-days` | entsprechend | 14 / 365 |

`create` zählt `POST /api/letters`, `read` alle übrigen `/api/letters/**`-Aufrufe. Schlüssel ist die
Client-IP; IPv6 wird auf /64 zusammengefasst.
`create` zählt in Postgres (Tabelle `create_quota`, SHA-256 des Schlüssels) und gilt über alle Instanzen zusammen, `read`
zählt im Speicher je Instanz. `max-tracked-clients` betrifft nur `read`.

## Metriken

`GET /q/metrics` (Prometheus) liegt in Produktion nur auf dem Management-Port 9000. `brief_letter_creations_total` zählt
erfolgreich erstellte Briefe je Instanz seit deren Start, ohne Labels; Bearbeiten und abgelehnte Anfragen zählen nicht.
HTTP-Request-Metriken sind abgeschaltet, weil ihre Pfad-Labels Brief-IDs enthalten könnten.

## Sprache

Deutsch und Englisch, ausgewählt über `Accept-Language` (Fallback Englisch). Texte liegen im Qute Message Bundle
`de.mymiggi.securebrief.page.AppMessages` (Englisch als Default, Deutsch in `messages/msg_de.properties`).
Die Seiten setzen `Vary: Accept-Language`.
