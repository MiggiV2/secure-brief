# secure-brief

Briefe schreiben, die erst zum gewählten Termin geöffnet werden können: ohne Account, im Browser verschlüsselt,
weitergegeben über einen geheimen Link.

Produktiv: <https://brief.ha1nz.de>

![Brief schreiben: rosa Briefpapier auf einem winterlichen Schreibtisch, daneben Schrift, Papier und Tinte](docs/screenshots/schreiben.webp)

| Bis zum Termin | Danach |
| --- | --- |
| ![Versiegelter Umschlag mit Wachssiegel und Countdown](docs/screenshots/warten.webp) | ![Geöffneter Brief in Handschrift](docs/screenshots/lesen.webp) |

1. Brief schreiben, Papier, Tinte und Schrift wählen, Öffnungstermin festlegen.
2. Der Browser verschlüsselt den Brief und zeigt den geheimen Link. Solange diese Seite offen ist, lässt
   sich der Brief dort zurückziehen.
   Der Browser merkt sich den Brief unter „Deine Briefe“ (`/letters`). Dort lässt er sich bis zum Termin bearbeiten,
   jederzeit löschen und sein Link erneut kopieren. „Nicht merken“ nimmt ihn wieder aus der Liste.
3. Wer den Link hat, sieht bis zum Termin nur den versiegelten Umschlag und kann danach den Brief lesen.

Auf Wunsch wird der Brief nach dem Lesen gelöscht, sonst nach Ablauf der Aufbewahrungsfrist (Standard: 14 Tage nach dem
Termin, höchstens 365). Die Oberfläche ist Deutsch oder Englisch, je nach Browser-Sprache.

## Sicherheitsmodell

- Der Schlüssel entsteht im Browser und steht nur im URL-Fragment (`/b#<schlüssel>`). Browser senden das Fragment
  nicht an den Server. Auch die Brief-ID leitet der Browser daraus ab, deshalb enthält der Link nur den Schlüssel
  (128 Bit, 22 Zeichen).
- Text und Namen werden mit AES-256-GCM verschlüsselt (Web Crypto, Schlüssel per HKDF-SHA-256 abgeleitet). Die Länge wird
  auf 1024-Byte-Blöcke aufgefüllt.
- Der Brief-Chiffretext wird erst ab dem Termin und nur gegen einen aus dem Schlüssel abgeleiteten Zugriffsnachweis
  ausgeliefert. Der Umschlag (Namen, Papier) hat einen eigenen Schlüssel und ist mit dem Link sofort lesbar.
- Zugriffs- und Verwaltungs-Token liegen nur als SHA-256 in der Datenbank.
- Anfragen sind pro Client-IP begrenzt. Optional prüft Cloudflare Turnstile neue Briefe auf Bots.

### Grenzen

- **Die Terminsperre setzt der Server durch, nicht die Kryptografie.** Wer den Server betreibt und den vollständigen Link
  kennt, kommt vor dem Termin an den Brief.
- **Der vollständige Link ist der Schlüssel.** Jeder, der ihn hat, kann ab dem Termin lesen. Er kann im Browser-Verlauf und
  im Chat stehen bleiben. Geht er verloren, ist der Brief nicht wiederherstellbar.
- **Ein bösartiger oder übernommener Server könnte manipuliertes JavaScript ausliefern** und so Schlüssel oder Text
  abgreifen.
- **Mit eingeschalteter Bot-Prüfung läuft beim Versiegeln ein Skript von Cloudflare auf der Schreibseite.** Es könnte
  technisch den Klartext und die Schlüssel gemerkter Briefe lesen, man muss also auch Cloudflare vertrauen. Ohne die
  Prüfung lädt die App nichts von Dritten.
- **Gemerkte Briefe liegen samt Schlüssel unverschlüsselt im Browser-Speicher.** Wer Zugriff auf das Gerät oder das
  Browser-Profil hat, kann sie öffnen, ändern und löschen. Das Merken ist voreingestellt; an fremden
  Geräten sollte man nach dem Versiegeln „Nicht merken“ wählen.
- **Datenbank-Backups können gelöschte Chiffretexte noch einige Zeit enthalten.**
- Löschen nach dem Lesen verhindert keine Kopien oder Screenshots. Der Browser des Empfängers löst es aus: Wer den Link
  hat und die API direkt aufruft, kann den Brief lesen, ohne ihn zu löschen.
- **Der Link beweist nicht, wer geschrieben hat.** Ist ein Brief gelöscht, kann jeder mit dem Link unter derselben Adresse
  einen neuen ablegen.

Format und API sind in [docs/CONTRACT.md](docs/CONTRACT.md) festgelegt.

## Lokale Entwicklung

Voraussetzungen: JDK 25 und Docker (Dev Services startet PostgreSQL), für die JavaScript-Tests Node.js ab Version 22.

```shell
./mvnw quarkus:dev                          # http://localhost:8080
./mvnw verify                               # Java-Tests
node --test 'src/test/js/**/*.test.mjs'     # JavaScript-Tests, ohne npm install
```

## Konfiguration

| Variable | Standard | Bedeutung |
| --- | --- | --- |
| `QUARKUS_DATASOURCE_JDBC_URL` | – | z. B. `jdbc:postgresql://host:5432/secure_brief` |
| `QUARKUS_DATASOURCE_USERNAME` / `QUARKUS_DATASOURCE_PASSWORD` | – | Datenbank-Zugang |
| `QUARKUS_HTTP_PROXY_TRUSTED_PROXIES` | `127.0.0.1` | Adressen oder CIDR-Bereiche der Reverse-Proxys, deren `X-Forwarded-For` gilt |
| `BRIEF_RATE_LIMIT_ENABLED` | `true` | Rate-Limit ein- oder ausschalten |
| `BRIEF_RATE_LIMIT_CREATE_MAX` / `BRIEF_RATE_LIMIT_CREATE_WINDOW` | `10` / `1h` | neue Briefe pro IP und Zeitfenster |
| `BRIEF_RATE_LIMIT_READ_MAX` / `BRIEF_RATE_LIMIT_READ_WINDOW` | `120` / `1m` | übrige API-Aufrufe pro IP und Zeitfenster |
| `BRIEF_RATE_LIMIT_MAX_TRACKED_CLIENTS` | `50000` | höchstens gleichzeitig gezählte Clients beim Limit für übrige API-Aufrufe |
| `BRIEF_LETTER_MAX_CIPHERTEXT_BYTES` | `65536` | maximale Größe des Chiffretexts |
| `BRIEF_LETTER_MAX_OPEN_DELAY` | `3650d` | wie weit der Termin in der Zukunft liegen darf |
| `BRIEF_LETTER_DEFAULT_RETENTION_DAYS` | `14` | Aufbewahrung nach dem Termin |
| `BRIEF_LETTER_MAX_RETENTION_DAYS` | `365` | höchste wählbare Aufbewahrung |
| `BRIEF_TURNSTILE_SITE_KEY` / `BRIEF_TURNSTILE_SECRET_KEY` | – | Bot-Prüfung mit Cloudflare Turnstile, nur aktiv, wenn beide gesetzt sind |
| `BRIEF_CLEANUP_INTERVAL` | `1h` | Abstand, in dem abgelaufene Briefe und Rate-Limit-Zähler gelöscht werden |

IPv6-Adressen werden für das Rate-Limit auf /64 zusammengefasst. Hinter einem Reverse-Proxy muss
`QUARKUS_HTTP_PROXY_TRUSTED_PROXIES` passen, sonst teilen sich alle Besucher ein Limit. Das Limit für neue
Briefe zählt in Postgres und gilt über alle Instanzen zusammen. Das Limit für übrige API-Aufrufe zählt im Speicher und
gilt je Instanz.

### Bot-Prüfung mit Cloudflare Turnstile

Im Cloudflare-Dashboard unter „Turnstile“ ein Widget für die eigene Domain anlegen (geht im Free-Tarif) und beide Schlüssel
als Variablen setzen, den Secret Key als Secret. Der Widget-Modus entscheidet, was Besucher sehen:

- **Invisible**: nie etwas. Wen Cloudflare fälschlich für einen Bot hält, der kann keinen Brief versiegeln.
  Cloudflare verlangt für diesen Modus einen Verweis auf sein
  [Privacy Addendum](https://www.cloudflare.com/turnstile-privacy-policy/) in der eigenen Datenschutzerklärung. Die App
  verlinkt es bei aktiver Prüfung unter „Wie privat ist das?“.
- **Managed**: normalerweise nichts, nur bei Verdacht eine Checkbox.

Der Server braucht ausgehenden Zugriff auf `https://challenges.cloudflare.com`. Ist Cloudflare nicht erreichbar oder blockiert
ein Werbeblocker das Skript, lassen sich keine neuen Briefe anlegen; Lesen und Bearbeiten gehen weiter. Zum Ausprobieren gibt
es [Testschlüssel](https://developers.cloudflare.com/turnstile/troubleshooting/testing/).

## Images

GitHub Actions baut für `linux/amd64` und veröffentlicht auf `ghcr.io/miggiv2/secure-brief`:

| Variante | Tags |
| --- | --- |
| JVM | `latest`, `sha-<short>`, bei `v*`-Tags zusätzlich die Version, z. B. `1.0.0` |
| Native | `latest-native`, `sha-<short>-native`, bei `v*`-Tags zusätzlich z. B. `1.0.0-native` |

Beide laufen ohne Root und lauschen auf Port 8080; Health-Checks liegen auf dem Management-Port 9000
(`/q/health/live`, `/q/health/ready`), Prometheus-Metriken ebenfalls (`/q/metrics`). Bei read-only Root-Dateisystem braucht
Vert.x ein beschreibbares `/tmp`. Lokal bauen:

```shell
./mvnw package -DskipTests
docker build -f src/main/docker/Dockerfile.jvm -t secure-brief:jvm .

./mvnw package -DskipTests -Dnative -Dquarkus.native.container-build=true
docker build -f src/main/docker/Dockerfile.native-micro -t secure-brief:native .
```

Das Repository liegt auf [Forgejo](https://code.mymiggi.de/Miggi/secure-brief) und wird nach
[GitHub](https://github.com/MiggiV2/secure-brief) gespiegelt.

## Gespeicherte Daten

| Ort | Daten | Für den Server lesbar | Löschung |
| --- | --- | --- | --- |
| Tabelle `letter`: `envelope` | Namen von Absender und Empfänger, Papier | nein (Chiffretext) | mit dem Brief |
| Tabelle `letter`: `letter` | Text, Namen, Gestaltung | nein (Chiffretext) | mit dem Brief |
| Tabelle `letter`: `access_token_hash`, `manage_token_hash` | SHA-256 der Tokens | nur der Hash | mit dem Brief |
| Tabelle `letter`: `id`, `open_at`, `expires_at`, `burn_after_reading` | Kennung, Termine, Löschoption | ja | mit dem Brief |
| Tabelle `create_quota` (Rate-Limit für neue Briefe) | SHA-256 der Client-IP (IPv6 nur /64), Anzahl der Aufrufe, Ende des Zeitfensters | ja, bei IPv4 lässt sich die Adresse durch Ausprobieren ermitteln | nach Ablauf des Zeitfensters beim nächsten stündlichen Aufräumlauf |
| Arbeitsspeicher (Rate-Limit für übrige Aufrufe) | Client-IP (IPv6 nur /64) und Anzahl der Aufrufe | ja | nach Ablauf des Zeitfensters beim nächsten stündlichen Aufräumlauf, sonst bei Verdrängung oder Neustart |
| Metrik `brief_letter_creations_total` (Arbeitsspeicher, per Prometheus abrufbar) | Anzahl erstellter Briefe, ohne Kennung oder IP | ja | bei Neustart; in Prometheus nach dessen Aufbewahrungsfrist |
| Browser des Absenders (`localStorage`, voreingestellt) | Schlüssel, Verwaltungs-Token, Namen, Papier, Termine | nein (verlässt den Browser nicht) | „Nicht merken“, „Liste vergessen“, Löschen des Briefs oder der Browserdaten |
| Cloudflare (nur mit Bot-Prüfung, beim Versiegeln) | Client-IP und Browser-Merkmale | nur das Prüfergebnis | nach den Regeln von Cloudflare |

Ein Brief wird gelöscht, wenn seine Frist abläuft (stündlicher Aufräumlauf, ab Ablauf nicht mehr abrufbar), über
„Brief zurückziehen“ direkt nach dem Versiegeln, über „Deine Briefe“ (per API mit dem Verwaltungs-Token) oder, falls gewählt, nach bestätigtem Lesen. In der Datenbank steht
die Client-IP nur als Hash für das Rate-Limit, ohne gespeicherte Verknüpfung zum Brief. Die Tabelle ist `UNLOGGED`: Ihre Änderungen stehen nicht im
WAL, und nach einem Absturz oder Failover ist sie leer. Backups können sie trotzdem enthalten, etwa `pg_dump` (ohne
`--no-unlogged-table-data`) oder Volume-Snapshots.
Ein vorgeschalteter Reverse-Proxy kann eigene Zugriffslogs führen.

## Lizenz

[MIT](LICENSE). Die mitgelieferten Schriften haben eigene Lizenzen, siehe
[LICENSES.md](src/main/resources/META-INF/resources/fonts/LICENSES.md).
