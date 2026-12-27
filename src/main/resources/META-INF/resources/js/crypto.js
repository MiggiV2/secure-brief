const VERSION = 1;
const MASTER_KEY_BYTES = 16;
const DERIVED_KEY_BYTES = 32;
const LETTER_ID_BYTES = 16;
const IV_BYTES = 12;
const TAG_BYTES = 16;
const LENGTH_PREFIX_BYTES = 4;
const PADDING_BLOCK_BYTES = 1024;
const MASTER_KEY_PATTERN = /^[A-Za-z0-9_-]{22}$/;
const BASE64URL_PATTERN = /^[A-Za-z0-9_-]+$/;

const INFO = Object.freeze({
  envelope: 'secure-brief/v1/envelope',
  letter: 'secure-brief/v1/letter',
  access: 'secure-brief/v1/access',
  id: 'secure-brief/v1/id',
});

const encoder = new TextEncoder();
const decoder = new TextDecoder('utf-8', { fatal: true });

export class DecryptionError extends Error {
  constructor(message, options) {
    super(message, options);
    this.name = 'DecryptionError';
  }
}

export function generateMasterKey() {
  return toBase64Url(crypto.getRandomValues(new Uint8Array(MASTER_KEY_BYTES)));
}

export async function sealLetter(masterKey, { envelope, letter }) {
  const baseKey = await importMasterKey(masterKey);
  const [id, sealedEnvelope, sealedLetter, accessToken] = await Promise.all([
    letterIdFrom(baseKey),
    seal(baseKey, INFO.envelope, envelope),
    seal(baseKey, INFO.letter, letter),
    accessTokenFrom(baseKey),
  ]);
  return { id, envelope: sealedEnvelope, letter: sealedLetter, accessToken };
}

export async function deriveLetterId(masterKey) {
  return letterIdFrom(await importMasterKey(masterKey));
}

export async function deriveAccessToken(masterKey) {
  return accessTokenFrom(await importMasterKey(masterKey));
}

export async function openEnvelope(masterKey, blob) {
  return open(await importMasterKey(masterKey), INFO.envelope, blob);
}

export async function openLetter(masterKey, blob) {
  return open(await importMasterKey(masterKey), INFO.letter, blob);
}

async function importMasterKey(masterKey) {
  if (typeof masterKey !== 'string' || !MASTER_KEY_PATTERN.test(masterKey)) {
    throw new DecryptionError('Invalid master key');
  }
  return crypto.subtle.importKey('raw', fromBase64Url(masterKey), 'HKDF', false, ['deriveKey', 'deriveBits']);
}

async function accessTokenFrom(baseKey) {
  return toBase64Url(await deriveBytes(baseKey, INFO.access, DERIVED_KEY_BYTES));
}

async function letterIdFrom(baseKey) {
  const bytes = await deriveBytes(baseKey, INFO.id, LETTER_ID_BYTES);
  const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('');
  return hex.replace(/^(.{8})(.{4})(.{4})(.{4})(.{12})$/, '$1-$2-$3-$4-$5');
}

async function deriveBytes(baseKey, info, length) {
  return new Uint8Array(await crypto.subtle.deriveBits(hkdfParams(info), baseKey, length * 8));
}

async function seal(baseKey, info, content) {
  const key = await deriveContentKey(baseKey, info, 'encrypt');
  const iv = crypto.getRandomValues(new Uint8Array(IV_BYTES));
  const ciphertext = new Uint8Array(await crypto.subtle.encrypt(gcmParams(iv, info), key, encodeContent(content)));
  const blob = new Uint8Array(IV_BYTES + ciphertext.length);
  blob.set(iv);
  blob.set(ciphertext, IV_BYTES);
  return toBase64Url(blob);
}

async function open(baseKey, info, blob) {
  const data = fromBase64Url(blob);
  if (data.length < IV_BYTES + TAG_BYTES) {
    throw new DecryptionError('Encrypted data is too short');
  }
  const key = await deriveContentKey(baseKey, info, 'decrypt');
  return decodeContent(await decrypt(key, info, data));
}

async function decrypt(key, info, data) {
  try {
    const params = gcmParams(data.subarray(0, IV_BYTES), info);
    return new Uint8Array(await crypto.subtle.decrypt(params, key, data.subarray(IV_BYTES)));
  } catch (cause) {
    throw new DecryptionError('Wrong key or manipulated data', { cause });
  }
}

function deriveContentKey(baseKey, info, usage) {
  return crypto.subtle.deriveKey(hkdfParams(info), baseKey, { name: 'AES-GCM', length: DERIVED_KEY_BYTES * 8 }, false, [usage]);
}

function hkdfParams(info) {
  return { name: 'HKDF', hash: 'SHA-256', salt: new Uint8Array(0), info: encoder.encode(info) };
}

function gcmParams(iv, info) {
  return { name: 'AES-GCM', iv, additionalData: encoder.encode(info), tagLength: TAG_BYTES * 8 };
}

function encodeContent(content) {
  const json = encoder.encode(JSON.stringify({ ...content, v: VERSION }));
  const contentBytes = LENGTH_PREFIX_BYTES + json.length;
  const padded = new Uint8Array(Math.ceil(contentBytes / PADDING_BLOCK_BYTES) * PADDING_BLOCK_BYTES);
  new DataView(padded.buffer).setUint32(0, json.length);
  padded.set(json, LENGTH_PREFIX_BYTES);
  return padded;
}

function decodeContent(padded) {
  const content = parseContent(padded);
  if (content?.v !== VERSION) {
    throw new DecryptionError('Unsupported content version');
  }
  return content;
}

function parseContent(padded) {
  try {
    const length = new DataView(padded.buffer).getUint32(0);
    if (length > padded.length - LENGTH_PREFIX_BYTES) {
      throw new RangeError('Declared length exceeds content');
    }
    return JSON.parse(decoder.decode(padded.subarray(LENGTH_PREFIX_BYTES, LENGTH_PREFIX_BYTES + length)));
  } catch (cause) {
    throw new DecryptionError('Invalid content format', { cause });
  }
}

function toBase64Url(data) {
  let binary = '';
  data.forEach((byte) => {
    binary += String.fromCharCode(byte);
  });
  return btoa(binary).replaceAll('+', '-').replaceAll('/', '_').replace(/=+$/, '');
}

function fromBase64Url(value) {
  if (typeof value !== 'string' || !BASE64URL_PATTERN.test(value) || value.length % 4 === 1) {
    throw new DecryptionError('Invalid base64url data');
  }
  const binary = atob(value.replaceAll('-', '+').replaceAll('_', '/'));
  const data = Uint8Array.from(binary, (character) => character.charCodeAt(0));
  if (toBase64Url(data) !== value) {
    throw new DecryptionError('Non-canonical base64url data');
  }
  return data;
}
