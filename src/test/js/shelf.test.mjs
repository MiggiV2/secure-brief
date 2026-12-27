import assert from 'node:assert/strict';
import { beforeEach, test } from 'node:test';

import { createShelf, goneReason, groupByState } from '../../main/resources/META-INF/resources/js/shelf.js';

const NOW = Date.parse('2030-06-01T12:00:00Z');
const entry = (id, changes = {}) => ({
  id,
  masterKey: 'AAECAwQFBgcICQoLDA0ODw',
  manageToken: 'manage',
  to: 'Clara',
  from: 'Jonas',
  paper: 'rose',
  openAt: '2030-06-02T08:00:00Z',
  expiresAt: '2030-06-16T08:00:00Z',
  burnAfterReading: false,
  ...changes,
});

let values;
let shelf;

beforeEach(() => {
  values = new Map();
  shelf = createShelf({
    getItem: (key) => values.get(key) ?? null,
    setItem: (key, value) => values.set(key, value),
    removeItem: (key) => values.delete(key),
  });
});

test('remembers letters across page loads', () => {
  // when
  shelf.remember(entry('a'));
  shelf.remember(entry('b'));

  // then
  assert.deepEqual(shelf.all().map(({ id }) => id), ['a', 'b']);
  assert.deepEqual(shelf.find('b'), entry('b'));
});

test('remembers the same letter only once', () => {
  // given
  shelf.remember(entry('a'));

  // when
  shelf.remember(entry('a', { to: 'Mats' }));

  // then
  assert.deepEqual(shelf.all().map(({ to }) => to), ['Mats']);
});

test('updates and forgets single letters', () => {
  // given
  shelf.remember(entry('a'));
  shelf.remember(entry('b'));

  // when
  shelf.update('a', { to: 'Oma' });
  shelf.forget('b');

  // then
  assert.deepEqual(shelf.all(), [entry('a', { to: 'Oma' })]);
});

test('leaves nothing behind when cleared', () => {
  // given
  shelf.remember(entry('a'));

  // when
  shelf.clear();

  // then
  assert.equal(values.size, 0);
});

for (const broken of ['{', '{}', 'null', '[null, 7, {"id": "x"}]']) {
  test(`ignores unusable stored data ${broken}`, () => {
    // given
    values.set('secure-brief/letters', broken);

    // when & then
    assert.deepEqual(shelf.all(), []);
  });
}

test('is empty when the browser blocks storage', () => {
  // given
  const blocked = createShelf({
    getItem() {
      throw new Error('blocked');
    },
  });

  // when & then
  assert.deepEqual(blocked.all(), []);
});

test('groups letters by state, next opening first', () => {
  // given
  const entries = [
    entry('later', { openAt: '2030-07-01T08:00:00Z', expiresAt: '2030-07-15T08:00:00Z' }),
    entry('open', { openAt: '2030-06-01T12:00:00Z' }),
    entry('soon'),
    entry('expired', { openAt: '2030-05-01T08:00:00Z', expiresAt: '2030-06-01T12:00:00Z' }),
    entry('deleted', { gone: 'deleted' }),
  ];

  // when
  const { sealed, open, gone } = groupByState(entries, NOW);

  // then
  assert.deepEqual(sealed.map(({ id }) => id), ['soon', 'later']);
  assert.deepEqual(open.map(({ id }) => id), ['open']);
  assert.deepEqual(gone.map((item) => [item.id, item.gone]), [['expired', 'expired'], ['deleted', 'deleted']]);
});

test('explains why a letter is gone', () => {
  // given
  const opened = { openAt: '2030-06-01T08:00:00Z' };

  // when & then
  assert.equal(goneReason(entry('a', { ...opened, burnAfterReading: true }), NOW), 'read');
  assert.equal(goneReason(entry('a', opened), NOW), 'deleted');
  assert.equal(goneReason(entry('a', { burnAfterReading: true }), NOW), 'deleted');
  assert.equal(goneReason(entry('a', { ...opened, expiresAt: '2030-06-01T12:00:00Z', burnAfterReading: true }), NOW), 'expired');
});
