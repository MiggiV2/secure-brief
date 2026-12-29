import assert from 'node:assert/strict';
import { afterEach, beforeEach, test } from 'node:test';
import {
  ApiError,
  confirmRead,
  createLetter,
  deleteLetter,
  getLetter,
  getOwnLetter,
  openLetterRemote,
  updateLetter,
} from '../../main/resources/META-INF/resources/js/api.js';

const ID = '3f0c2f7e-0000-4000-8000-000000000001';
const originalFetch = globalThis.fetch;
let requests;
let respond;

const json = (status, body, headers = {}) =>
  new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json', ...headers } });

beforeEach(() => {
  requests = [];
  globalThis.fetch = async (url, options = {}) => {
    requests.push({ url, ...options, headers: new Headers(options.headers) });
    return respond();
  };
});

afterEach(() => {
  globalThis.fetch = originalFetch;
});

test('createLetter posts exactly the contract fields and never the master key', async () => {
  const created = { id: ID, manageToken: 'manage', openAt: '2030-01-01T00:00:00Z', expiresAt: '2030-04-01T00:00:00Z' };
  respond = () => json(201, created);
  const payload = {
    id: ID,
    envelope: 'e',
    letter: 'l',
    accessToken: 'a',
    openAt: '2030-01-01T00:00:00Z',
    retentionDays: 90,
    burnAfterReading: false,
  };
  assert.deepEqual(await createLetter({ ...payload, masterKey: 'top-secret' }), created);
  const [request] = requests;
  assert.equal(request.url, '/api/letters');
  assert.equal(request.method, 'POST');
  assert.equal(request.headers.get('Content-Type'), 'application/json');
  assert.deepEqual(JSON.parse(request.body), payload);
});

test('createLetter sends the bot check token only when there is one', async () => {
  // given
  respond = () => json(201, {});

  // when
  await createLetter({ id: ID }, 'human');
  await createLetter({ id: ID });

  // then
  assert.equal(requests[0].headers.get('X-Turnstile-Token'), 'human');
  assert.equal(requests[1].headers.has('X-Turnstile-Token'), false);
});

test('getLetter reads the state without tokens', async () => {
  respond = () => json(200, { state: 'SEALED' });
  assert.deepEqual(await getLetter(ID), { state: 'SEALED' });
  assert.equal(requests[0].url, `/api/letters/${ID}`);
  assert.equal(requests[0].method, 'GET');
  assert.equal(requests[0].headers.get('X-Access-Token'), null);
});

test('openLetterRemote sends the access token as header', async () => {
  respond = () => json(200, { letter: 'blob' });
  assert.deepEqual(await openLetterRemote(ID, 'access'), { letter: 'blob' });
  assert.equal(requests[0].url, `/api/letters/${ID}/open`);
  assert.equal(requests[0].method, 'POST');
  assert.equal(requests[0].headers.get('X-Access-Token'), 'access');
});

test('confirmRead and deleteLetter handle empty responses', async () => {
  respond = () => new Response(null, { status: 204 });
  assert.equal(await confirmRead(ID, 'access'), undefined);
  assert.equal(await deleteLetter(ID, 'manage'), undefined);
  assert.equal(requests[0].url, `/api/letters/${ID}/read`);
  assert.equal(requests[0].method, 'POST');
  assert.equal(requests[0].headers.get('X-Access-Token'), 'access');
  assert.equal(requests[1].url, `/api/letters/${ID}`);
  assert.equal(requests[1].method, 'DELETE');
  assert.equal(requests[1].headers.get('X-Manage-Token'), 'manage');
});

test('ids are escaped in the path', async () => {
  respond = () => json(200, {});
  await getLetter('../x?y#z');
  assert.equal(requests[0].url, '/api/letters/..%2Fx%3Fy%23z');
});

test('requests carry no cookies, no referrer and bypass the cache', async () => {
  respond = () => json(200, {});
  await getLetter(ID);
  assert.equal(requests[0].credentials, 'omit');
  assert.equal(requests[0].referrerPolicy, 'no-referrer');
  assert.equal(requests[0].cache, 'no-store');
});

test('SEALED exposes openAt', async () => {
  respond = () => json(403, { code: 'SEALED', message: 'sealed', openAt: '2030-01-01T00:00:00Z' });
  await assert.rejects(openLetterRemote(ID, 'access'), (error) => {
    assert.ok(error instanceof ApiError);
    assert.equal(error.status, 403);
    assert.equal(error.code, 'SEALED');
    assert.equal(error.message, 'sealed');
    assert.equal(error.openAt, '2030-01-01T00:00:00Z');
    return true;
  });
});

test('RATE_LIMITED exposes retryAfter in seconds', async () => {
  respond = () => json(429, { code: 'RATE_LIMITED', message: 'slow down' }, { 'Retry-After': '42' });
  await assert.rejects(getLetter(ID), { status: 429, code: 'RATE_LIMITED', retryAfter: 42 });
});

test('error responses without a JSON body derive the code from the status', async () => {
  const expectedCodes = { 400: 'VALIDATION', 404: 'NOT_FOUND', 413: 'TOO_LARGE', 429: 'RATE_LIMITED', 502: 'UNKNOWN' };
  for (const [status, code] of Object.entries(expectedCodes)) {
    respond = () => new Response('<html></html>', { status: Number(status) });
    await assert.rejects(getLetter(ID), { name: 'ApiError', status: Number(status), code });
  }
});

test('connection failures become an ApiError with status 0', async () => {
  respond = () => {
    throw new TypeError('fetch failed');
  };
  await assert.rejects(getLetter(ID), { name: 'ApiError', status: 0, code: 'NETWORK' });
});

test('getOwnLetter asks for the ciphertext with the manage token', async () => {
  // given
  respond = () => json(200, { letter: 'l' });

  // when
  const own = await getOwnLetter(ID, 'manage');

  // then
  assert.deepEqual(own, { letter: 'l' });
  assert.equal(requests[0].url, `/api/letters/${ID}/letter`);
  assert.equal(requests[0].headers.get('X-Manage-Token'), 'manage');
});

test('updateLetter puts exactly the contract fields and never the master key', async () => {
  // given
  const payload = { envelope: 'e', letter: 'l', openAt: '2030-01-01T00:00:00Z', retentionDays: 7, burnAfterReading: true };
  respond = () => json(200, { openAt: payload.openAt });

  // when
  await updateLetter(ID, 'manage', { ...payload, masterKey: 'top-secret', accessToken: 'a' });

  // then
  const [request] = requests;
  assert.equal(request.method, 'PUT');
  assert.equal(request.url, `/api/letters/${ID}`);
  assert.equal(request.headers.get('X-Manage-Token'), 'manage');
  assert.deepEqual(JSON.parse(request.body), payload);
});
