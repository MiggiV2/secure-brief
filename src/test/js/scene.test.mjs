import assert from 'node:assert/strict';
import { test } from 'node:test';

import { chooseScene } from '../../main/resources/META-INF/resources/js/scene.js';

const visitor = { reducedMotion: false, saveData: false, phone: false, tablet: false };

test('plays the landscape scene on wide screens', () => {
  // when
  const scene = chooseScene(visitor);

  // then
  assert.equal(scene, 'desk');
});

test('plays the portrait scene on phones', () => {
  // when
  const scene = chooseScene({ ...visitor, phone: true, tablet: true });

  // then
  assert.equal(scene, 'phone');
});

test('keeps the still image on tablets', () => {
  // when
  const scene = chooseScene({ ...visitor, tablet: true });

  // then
  assert.equal(scene, null);
});

for (const preference of ['reducedMotion', 'saveData']) {
  test(`never loads a video with ${preference}`, () => {
    // when
    const scenes = [false, true].map((phone) => chooseScene({ ...visitor, phone, [preference]: true }));

    // then
    assert.deepEqual(scenes, [null, null]);
  });
}
