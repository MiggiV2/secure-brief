const SOURCES = [
  ["/media/desk.webm", 'video/webm; codecs="av01.0.08M.10"'],
  ["/media/desk.mp4", "video/mp4"],
];

const video = document.querySelector("#backdrop");
const stillPreferred = matchMedia("(prefers-reduced-motion: reduce), (max-width: 60rem)");

function play() {
  if (stillPreferred.matches || navigator.connection?.saveData) {
    video.pause();
    return;
  }
  if (!video.childElementCount) {
    for (const [src, type] of SOURCES) {
      const source = document.createElement("source");
      source.src = src;
      source.type = type;
      video.append(source);
    }
    video.load();
  }
  video.play().catch(() => {});
}

stillPreferred.addEventListener("change", play);
play();
