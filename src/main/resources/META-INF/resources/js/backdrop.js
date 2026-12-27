import { chooseScene } from './scene.js';

const SOURCES = {
  desk: [
    ['/media/desk.webm', 'video/webm; codecs="av01.0.08M.10"'],
    ['/media/desk.mp4', 'video/mp4'],
  ],
  phone: [
    ['/media/phone.webm', 'video/webm; codecs="av01.0.08M.10"'],
    ['/media/phone.mp4', 'video/mp4'],
  ],
};

const video = document.querySelector('#backdrop');
const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
const phone = matchMedia('(max-width: 40rem)');
const tablet = matchMedia('(max-width: 60rem)');
let current = null;

function play() {
  const scene = chooseScene({
    reducedMotion: reducedMotion.matches,
    saveData: Boolean(navigator.connection?.saveData),
    phone: phone.matches,
    tablet: tablet.matches,
  });
  if (scene !== current) {
    current = scene;
    video.replaceChildren(...(SOURCES[scene] ?? []).map(toSource));
    video.load();
  }
  if (scene) {
    video.play().catch(() => {});
  }
}

function toSource([src, type]) {
  const source = document.createElement('source');
  source.src = src;
  source.type = type;
  return source;
}

for (const query of [reducedMotion, phone, tablet]) {
  query.addEventListener('change', play);
}
play();
