import assert from 'node:assert/strict';
import { createCipheriv, hkdfSync } from 'node:crypto';
import { test } from 'node:test';
import {
  DecryptionError,
  deriveAccessToken,
  deriveLetterId,
  generateMasterKey,
  openEnvelope,
  openLetter,
  sealLetter,
} from '../../main/resources/META-INF/resources/js/crypto.js';

const FIXED_KEY = Buffer.from(Array.from({ length: 16 }, (_, index) => index));
const FIXED_MASTER_KEY = 'AAECAwQFBgcICQoLDA0ODw';
const EXPECTED_ACCESS_TOKEN = 'yukhqgv6pgypoL1FDb0OQ84vHG4rFDYbVC9EID_h7kU';
const EXPECTED_LETTER_ID = '8a07cc78-ad12-4641-fce5-787b9d0b186d';
const EXPECTED_ENVELOPE_KEY = 'pxMCKeM2TAmmxEAOI2m28-q7ZWTcCGIVHorV8M6uqQ4';
const EXPECTED_LETTER_KEY = 'BpJtksPE_XcIcLilTS1dxKZ8P2W7SaDCjBMEcFD1W3k';
const IV_BYTES = 12;
const TAG_BYTES = 16;

const envelope = { to: 'Jürgen', from: 'Zoë 💌', paper: 'cream' };
const letter = {
  to: 'Jürgen',
  from: 'Zoë 💌',
  text: 'Grüße aus Köln, „süß“ – 5 €\nZeile zwei 👩‍👩‍👧‍👦🕯️',
  font: 'Caveat',
  paper: 'cream',
  ink: 'blue',
  size: 'medium',
};

const bytes = (blob) => Buffer.from(blob, 'base64url');

function flipByte(blob, index) {
  const data = bytes(blob);
  data[index < 0 ? data.length + index : index] ^= 1;
  return data.toString('base64url');
}

function sealWithNode(keyBase64Url, info, plaintext) {
  const iv = Buffer.alloc(IV_BYTES, 7);
  const cipher = createCipheriv('aes-256-gcm', bytes(keyBase64Url), iv);
  cipher.setAAD(Buffer.from(info));
  return Buffer.concat([iv, cipher.update(plaintext), cipher.final(), cipher.getAuthTag()]).toString('base64url');
}

function frame(json, declaredLength = Buffer.byteLength(json)) {
  const plaintext = Buffer.alloc(1024);
  plaintext.writeUInt32BE(declaredLength, 0);
  plaintext.write(json, 4);
  return plaintext;
}

test('master keys are 16 random bytes in unpadded base64url', () => {
  const keys = Array.from({ length: 50 }, generateMasterKey);
  keys.forEach((key) => {
    assert.match(key, /^[A-Za-z0-9_-]{22}$/);
    assert.equal(bytes(key).length, 16);
  });
  assert.equal(new Set(keys).size, keys.length);
});

test('round trip preserves umlauts and emoji', async () => {
  const masterKey = generateMasterKey();
  const sealed = await sealLetter(masterKey, { envelope, letter });
  assert.deepEqual(await openEnvelope(masterKey, sealed.envelope), { v: 1, ...envelope });
  assert.deepEqual(await openLetter(masterKey, sealed.letter), { v: 1, ...letter });
});

test('round trip survives a long letter', async () => {
  const masterKey = generateMasterKey();
  const text = 'ä💌'.repeat(20000);
  const sealed = await sealLetter(masterKey, { envelope, letter: { ...letter, text } });
  assert.equal((await openLetter(masterKey, sealed.letter)).text, text);
});

test('sealed output contains only ciphertexts, the access token and the derived id', async () => {
  const masterKey = generateMasterKey();
  const sealed = await sealLetter(masterKey, { envelope, letter });
  assert.deepEqual(Object.keys(sealed).sort(), ['accessToken', 'envelope', 'id', 'letter']);
  Object.values(sealed).forEach((value) => assert.match(value, /^[A-Za-z0-9_-]+$/));
  assert.equal(sealed.accessToken, await deriveAccessToken(masterKey));
  assert.equal(sealed.id, await deriveLetterId(masterKey));
  assert.ok(!JSON.stringify(sealed).includes(masterKey));
});

for (const [part, index] of [['IV', 0], ['ciphertext', IV_BYTES], ['tag', -1]]) {
  test(`manipulated ${part} is rejected`, async () => {
    const masterKey = generateMasterKey();
    const sealed = await sealLetter(masterKey, { envelope, letter });
    await assert.rejects(openEnvelope(masterKey, flipByte(sealed.envelope, index)), DecryptionError);
    await assert.rejects(openLetter(masterKey, flipByte(sealed.letter, index)), DecryptionError);
  });
}

test('a different master key is rejected', async () => {
  const sealed = await sealLetter(generateMasterKey(), { envelope, letter });
  await assert.rejects(openEnvelope(generateMasterKey(), sealed.envelope), DecryptionError);
  await assert.rejects(openLetter(generateMasterKey(), sealed.letter), DecryptionError);
});

test('swapped blobs are rejected', async () => {
  const masterKey = generateMasterKey();
  const sealed = await sealLetter(masterKey, { envelope, letter });
  await assert.rejects(openLetter(masterKey, sealed.envelope), DecryptionError);
  await assert.rejects(openEnvelope(masterKey, sealed.letter), DecryptionError);
});

test('malformed master keys are rejected', async () => {
  const sealed = await sealLetter(FIXED_MASTER_KEY, { envelope, letter });
  const nonCanonicalKey = `${FIXED_MASTER_KEY.slice(0, -1)}9`;
  const invalidKeys = ['', 'short', '!'.repeat(22), `${FIXED_MASTER_KEY}=`, `${FIXED_MASTER_KEY}AA`, nonCanonicalKey, null, undefined];
  for (const invalidKey of invalidKeys) {
    await assert.rejects(openEnvelope(invalidKey, sealed.envelope), DecryptionError);
    await assert.rejects(deriveAccessToken(invalidKey), DecryptionError);
    await assert.rejects(deriveLetterId(invalidKey), DecryptionError);
    await assert.rejects(sealLetter(invalidKey, { envelope, letter }), DecryptionError);
  }
});

test('malformed blobs are rejected', async () => {
  const truncated = Buffer.alloc(IV_BYTES + TAG_BYTES).toString('base64url');
  for (const blob of ['', 'A', '***', truncated, null, undefined, {}]) {
    await assert.rejects(openLetter(FIXED_MASTER_KEY, blob), DecryptionError);
  }
});

test('padding hides the length within a 1024 byte block', async () => {
  const sealText = async (text) =>
    bytes((await sealLetter(FIXED_MASTER_KEY, { envelope, letter: { ...letter, text } })).letter).length;
  assert.equal(await sealText('a'), IV_BYTES + 1024 + TAG_BYTES);
  assert.equal(await sealText('a'.repeat(700)), IV_BYTES + 1024 + TAG_BYTES);
  assert.equal(await sealText('a'.repeat(1024)), IV_BYTES + 2048 + TAG_BYTES);
});

test('padding adds no block when the content fits exactly', async () => {
  const jsonLength = (text) => Buffer.byteLength(JSON.stringify({ v: 1, text }));
  const exactText = 'a'.repeat(1020 - jsonLength(''));
  const lengthOf = async (text) =>
    bytes((await sealLetter(FIXED_MASTER_KEY, { envelope, letter: { text } })).letter).length;
  assert.equal(await lengthOf(exactText), IV_BYTES + 1024 + TAG_BYTES);
  assert.equal(await lengthOf(`${exactText}a`), IV_BYTES + 2048 + TAG_BYTES);
});

test('every blob uses a fresh IV', async () => {
  const ivs = [];
  for (let run = 0; run < 100; run += 1) {
    const sealed = await sealLetter(FIXED_MASTER_KEY, { envelope, letter });
    ivs.push(...[sealed.envelope, sealed.letter].map((blob) => bytes(blob).subarray(0, IV_BYTES).toString('hex')));
  }
  assert.equal(new Set(ivs).size, 200);
});

test('HKDF known answers match node:crypto and the access token', async () => {
  const derive = (info) => Buffer.from(hkdfSync('sha256', FIXED_KEY, '', info, 32)).toString('base64url');
  assert.equal(derive('secure-brief/v1/envelope'), EXPECTED_ENVELOPE_KEY);
  assert.equal(derive('secure-brief/v1/letter'), EXPECTED_LETTER_KEY);
  assert.equal(derive('secure-brief/v1/access'), EXPECTED_ACCESS_TOKEN);
  assert.equal(await deriveAccessToken(FIXED_MASTER_KEY), EXPECTED_ACCESS_TOKEN);
  assert.equal(
    Buffer.from(hkdfSync('sha256', FIXED_KEY, '', 'secure-brief/v1/id', 16)).toString('hex'),
    EXPECTED_LETTER_ID.replaceAll('-', ''),
  );
  assert.equal(await deriveLetterId(FIXED_MASTER_KEY), EXPECTED_LETTER_ID);
});

test('blobs built independently with node:crypto can be opened', async () => {
  const envelopeJson = JSON.stringify({ v: 1, ...envelope });
  const letterJson = JSON.stringify({ v: 1, ...letter });
  const envelopeBlob = sealWithNode(EXPECTED_ENVELOPE_KEY, 'secure-brief/v1/envelope', frame(envelopeJson));
  const letterBlob = sealWithNode(EXPECTED_LETTER_KEY, 'secure-brief/v1/letter', frame(letterJson));
  assert.deepEqual(await openEnvelope(FIXED_MASTER_KEY, envelopeBlob), JSON.parse(envelopeJson));
  assert.deepEqual(await openLetter(FIXED_MASTER_KEY, letterBlob), JSON.parse(letterJson));
});

test('authentic blobs with invalid content are rejected', async () => {
  const invalidPlaintexts = [
    frame('{"v":1}', 5000),
    frame('not json'),
    frame('null'),
    frame('{"v":2}'),
    Buffer.alloc(2),
  ];
  for (const plaintext of invalidPlaintexts) {
    const blob = sealWithNode(EXPECTED_LETTER_KEY, 'secure-brief/v1/letter', plaintext);
    await assert.rejects(openLetter(FIXED_MASTER_KEY, blob), DecryptionError);
  }
});
