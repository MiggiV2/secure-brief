const BASE_PATH = '/api/letters';

const CODE_BY_STATUS = Object.freeze({
  400: 'VALIDATION',
  404: 'NOT_FOUND',
  409: 'CONFLICT',
  413: 'TOO_LARGE',
  429: 'RATE_LIMITED',
});

export class ApiError extends Error {
  constructor({ status, code, message, openAt, retryAfter }, options) {
    super(message, options);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.openAt = openAt;
    this.retryAfter = retryAfter;
  }
}

export function createLetter({ id, envelope, letter, accessToken, openAt, retentionDays, burnAfterReading }, botToken) {
  return request('POST', BASE_PATH, {
    headers: { 'Content-Type': 'application/json', ...(botToken && { 'X-Turnstile-Token': botToken }) },
    body: JSON.stringify({ id, envelope, letter, accessToken, openAt, retentionDays, burnAfterReading }),
  });
}

export function getLetter(id) {
  return request('GET', letterPath(id));
}

export function openLetterRemote(id, accessToken) {
  return request('POST', `${letterPath(id)}/open`, { headers: { 'X-Access-Token': accessToken } });
}

export function confirmRead(id, accessToken) {
  return request('POST', `${letterPath(id)}/read`, { headers: { 'X-Access-Token': accessToken } });
}

export function getOwnLetter(id, manageToken) {
  return request('GET', `${letterPath(id)}/letter`, { headers: { 'X-Manage-Token': manageToken } });
}

export function updateLetter(id, manageToken, { envelope, letter, openAt, retentionDays, burnAfterReading }) {
  return request('PUT', letterPath(id), {
    headers: { 'Content-Type': 'application/json', 'X-Manage-Token': manageToken },
    body: JSON.stringify({ envelope, letter, openAt, retentionDays, burnAfterReading }),
  });
}

export function deleteLetter(id, manageToken) {
  return request('DELETE', letterPath(id), { headers: { 'X-Manage-Token': manageToken } });
}

function letterPath(id) {
  return `${BASE_PATH}/${encodeURIComponent(id)}`;
}

async function request(method, path, { headers, body } = {}) {
  const response = await send(path, {
    method,
    headers: { Accept: 'application/json', ...headers },
    body,
    cache: 'no-store',
    credentials: 'omit',
    referrerPolicy: 'no-referrer',
  });
  if (!response.ok) {
    throw await toApiError(response);
  }
  return response.status === 204 ? undefined : response.json();
}

async function send(path, options) {
  try {
    return await fetch(path, options);
  } catch (cause) {
    throw new ApiError({ status: 0, code: 'NETWORK', message: 'Connection failed' }, { cause });
  }
}

async function toApiError(response) {
  const body = await response.json().catch(() => null);
  return new ApiError({
    status: response.status,
    code: body?.code ?? CODE_BY_STATUS[response.status] ?? 'UNKNOWN',
    message: body?.message ?? `HTTP ${response.status}`,
    openAt: body?.openAt,
    retryAfter: parseRetryAfter(response.headers.get('Retry-After')),
  });
}

function parseRetryAfter(value) {
  const seconds = Number.parseInt(value, 10);
  return Number.isNaN(seconds) ? undefined : seconds;
}
