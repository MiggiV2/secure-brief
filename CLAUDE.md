# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

secure-brief lets people write letters that open only at a chosen time: no account, encrypted in the browser, shared through a secret link. The README is German, the UI is German and English, code and commits are English.

## Commands

Requires JDK 25, Docker (Dev Services starts PostgreSQL 18) and Node.js 22+ for the JavaScript tests.

```shell
./mvnw quarkus:dev                                          # http://localhost:8080
./mvnw verify                                               # Java tests + formatter and import checks
./mvnw test -Dtest=LetterResourceTest                       # one test class
./mvnw test -Dtest='LetterResourceTest#methodName'          # one test method
node --test 'src/test/js/**/*.test.mjs'                     # all JavaScript tests, no npm install
node --test src/test/js/crypto.test.mjs                     # one JavaScript test file
./mvnw formatter:format impsort:sort                        # fix what verify rejects
./mvnw verify -Dnative -Dquarkus.native.container-build=true  # native build, also runs the *IT tests
```

`*IT` tests are skipped unless the `native` profile is active.

## Architecture

`docs/CONTRACT.md` is the binding spec for link format, crypto, API, error codes, pages and config. Change it together with the code.

**Trust boundary.** The browser generates a 16-byte master key that exists only in the URL fragment (`/b#<key>`). `js/crypto.js` derives everything from it with HKDF: letter ID, access token, and separate AES-GCM keys for the envelope (names, paper; readable before the opening date) and the letter (withheld until then). The server must never receive the key, names or text. It stores two opaque blobs plus SHA-256 hashes of the access and manage tokens. The opening date is enforced by the server in `LetterService`, not by cryptography.

Consequences that are easy to break:

- Unknown, expired, burned and wrong-token requests must be indistinguishable: always 404 via `LetterException.notFound()`.
- Pages render without database access and identically for every letter, because the server cannot know which letter a `/b` request is for.
- The CSP in `application.properties` allows only same-origin resources: no inline scripts or styles, no external requests. `PageResourceTest` asserts the exact header. The only exception is `/` with Turnstile configured, where `PageResource` adds Cloudflare's origin.
- Changing an HKDF info string, the blob layout or the padding makes existing letters unreadable.

**Backend** (Quarkus, packages by feature under `de.mymiggi.securebrief`):

- `letter`: resource → service → Panache repository. Expiry is checked in every query; the scheduled cleanup only removes rows afterwards.
- `ratelimit`: annotations `@CreateRateLimited` / `@ReadRateLimited` bind the filters. The create limit counts in Postgres (`create_quota`, shared across instances), the read limit in memory per instance. The client IP depends on `quarkus.http.proxy.trusted-proxies`.
- `turnstile`: optional bot check, off unless both keys are set. `@BotChecked` binds the filter to letter creation only; it runs after the rate limit and fails closed. `js/turnstile.js` loads Cloudflare's script on the seal click, not on page load.
- `error`: API errors are `{code, message}`; `SEALED` adds `openAt`. `BodySizeGuard` is a Vert.x filter because oversized bodies are rejected before JAX-RS exception mappers run.
- Metrics: `LetterMetrics` counts created letters (`brief_letter_creations_total`, management port in production). No labels, and HTTP request metrics stay off because paths can contain letter IDs.
- Time always comes from the injected `Clock`; tests control it with `MutableClock`.
- The schema is owned by Flyway (`db/migration`); Hibernate only validates it.

**Frontend** is plain ES modules in `src/main/resources/META-INF/resources/js`, with no build step or dependencies. Each Qute template loads its own entry module (`index.html` → `write.js`, `letter.html` → `read.js`, `letters.html` → `letters.js`) plus the shared `backdrop.js`, which drives the background video using `scene.js`. These modules hold the DOM code; testable logic lives in `crypto.js`, `api.js`, `shelf.js`, `stationery.js` and `scene.js`. "Your letters" (`/letters`) exists only in `localStorage`, managed by `shelf.js`.

**Texts** live in the Qute message bundle: English as `@Message` defaults in `AppMessages`, German in `messages/msg_de.properties`. Add both. Scripts receive translated strings through `data-msg-*` attributes on `#app`. The language comes from `Accept-Language`, falling back to English.

## CI and deployment

The repository lives on Forgejo (`origin`) and is mirrored to GitHub. Only GitHub runs `.github/workflows/build.yml`, which publishes `ghcr.io/miggiv2/secure-brief:sha-<short>` (JVM) and `sha-<short>-native`. Production (<https://brief.ha1nz.de>) runs the native image, pinned by tag in the `simple-cluster-flux` GitOps repository under `clusters/simple-cluster/apps/secure-brief.yaml`.
