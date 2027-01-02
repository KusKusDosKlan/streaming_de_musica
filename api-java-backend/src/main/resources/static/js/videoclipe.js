"use strict";
(() => {
  const movie = $("#movie"),
    info = $("#clip-info"),
    panel = $("#theater"),
    file = $("#video-file");
  let local, loaded;
  function visible() {
    return !$("#vitrola").hidden && !$("#clip").hidden && !document.hidden;
  }
  function sync(force = false) {
    // O áudio é o único relógio da reprodução, inclusive durante uma Jam.
    if (!visible() || !loaded || movie.error) return movie.pause();
    if (movie.readyState < 1) return;
    const position = audio.currentTime;
    if (position >= movie.duration) {
      movie.pause();
      info.textContent = "O clipe terminou. O áudio continua disponível.";
      return;
    }
    if (force || Math.abs(movie.currentTime - position) > 0.3)
      movie.currentTime = position;
    if (audio.paused || audio.ended || audio.seeking || audio.readyState < 3) {
      movie.pause();
      return;
    }
    if (movie.paused)
      movie.play().catch((err) => {
        if (err.name !== "AbortError" && visible())
          info.textContent = "O navegador não conseguiu reproduzir este clipe.";
      });
  }
  function update() {
    if (!visible()) return movie.pause();
    const url = local || current?.video;
    panel.hidden = !url;
    if (!url) {
      info.textContent = "Videoclipe indisponível para esta faixa.";
      return;
    }
    if (loaded !== url) {
      loaded = url;
      movie.muted = true;
      movie.src = url;
    }
    info.textContent = "";
    sync(true);
  }
  function clear() {
    movie.pause();
    if (local) URL.revokeObjectURL(local);
    local = null;
    loaded = null;
    movie.removeAttribute("src");
    movie.load();
    file.disabled = !current;
    update();
  }
  movie.onerror = () => {
    if (!loaded) return;
    panel.hidden = true;
    info.textContent =
      "Não foi possível abrir o clipe. O áudio continua disponível.";
  };
  movie.onloadedmetadata = () => sync(true);
  movie.onclick = () => $("#toggle").click();
  $("#zoom").onclick = async () => {
    try {
      if (document.fullscreenElement) await document.exitFullscreen();
      else await panel.requestFullscreen();
    } catch {
      toast("Tela cheia indisponível neste navegador.");
    }
  };
  document.addEventListener("fullscreenchange", () => {
    $("#zoom").setAttribute(
      "aria-label",
      ($("#zoom").title =
        document.fullscreenElement === panel
          ? "Sair da tela cheia"
          : "Ampliar videoclipe"),
    );
  });
  file.onchange = () => {
    const f = file.files[0];
    file.value = "";
    if (!f || !current) return;
    if (!movie.canPlayType(f.type))
      return toast("Escolha um MP4 ou WebM compatível.");
    if (local) URL.revokeObjectURL(local);
    local = URL.createObjectURL(f);
    $('[data-mode="clip"]').click();
  };
  for (const event of [
    "playing",
    "pause",
    "waiting",
    "ended",
    "seeking",
    "seeked",
    "timeupdate",
  ]) {
    audio.addEventListener(event, () => {
      if (event === "waiting") movie.pause();
      else {
        if (
          event === "seeked" &&
          !movie.error &&
          movie.currentTime <= movie.duration
        )
          info.textContent = "";
        sync(event === "seeked");
      }
    });
  }
  document.addEventListener("player:mode", update);
  document.addEventListener("player:track", clear);
  window.addEventListener("hashchange", update);
  document.addEventListener("visibilitychange", update);
  clear();
})();
