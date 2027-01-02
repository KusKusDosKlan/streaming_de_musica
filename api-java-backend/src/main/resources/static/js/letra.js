"use strict";
// LRC aceita vários tempos no mesmo verso. O texto sem marcações continua legível.
function parseLyrics(text) {
  const lines = [];
  const offset = Number(text.match(/\[offset:([+-]?\d+)\]/i)?.[1] || 0) / 1000;
  for (const line of text.split(/\r?\n/)) {
    const stamps = /\[(\d{1,4}):([0-5]\d(?:[.:]\d{1,3})?)\]/g;
    const words = line.replace(stamps, "").trim();
    if (!words) continue;
    for (const match of line.matchAll(stamps)) {
      const position =
        Number(match[1]) * 60 + Number(match[2].replace(":", ".")) - offset;
      lines.push({ time: Math.max(0, position), words });
    }
  }
  return lines.sort((a, b) => a.time - b.time);
}

(() => {
  let lines = [],
    active = -1,
    revision = 0,
    request;
  const list = $("#verses"),
    info = $("#lyrics-info"),
    file = $("#lyric-file");

  function mode(id) {
    for (const tab of all("#modos button[data-mode]")) {
      const show = tab.dataset.mode === id;
      tab.setAttribute("aria-pressed", String(show));
      document.getElementById(tab.dataset.mode).hidden = !show;
    }
    document.dispatchEvent(new Event("player:mode"));
    sync(true);
  }
  all("[data-mode]").forEach((b) => (b.onclick = () => mode(b.dataset.mode)));

  function sync(force = false) {
    if ($("#lyrics").hidden || $("#vitrola").hidden) return;
    const found = lines.findLastIndex(
      (l) => l.time <= audio.currentTime + 0.015,
    );
    if (!force && found === active) return;
    list.children[active]?.removeAttribute("aria-current");
    active = found;
    const verse = list.children[found];
    if (!verse) return;
    verse.setAttribute("aria-current", "true");
    const top = verse.offsetTop - (list.clientHeight - verse.offsetHeight) / 2;
    list.scrollTo({
      top,
      behavior:
        force || matchMedia("(prefers-reduced-motion: reduce)").matches
          ? "instant"
          : "smooth",
    });
  }

  function render(text, demo = false) {
    lines = parseLyrics(text);
    active = -1;
    list.scrollTop = 0;
    list.replaceChildren();
    info.textContent = demo
      ? "Versos de exemplo para a prévia instrumental."
      : "";
    if (!lines.length) {
      list.textContent = text.trim() || "Letra indisponível para esta faixa.";
      return;
    }
    for (const line of lines) {
      const b = button(line.words, () => {
        if ($("#seek").disabled)
          return toast("Só o anfitrião controla a posição na Jam.");
        if (Number.isFinite(audio.duration))
          audio.currentTime = Math.min(line.time, audio.duration);
      });
      list.append(b);
    }
    sync(true);
  }

  async function load(local) {
    const token = ++revision;
    request?.abort();
    request = new AbortController();
    render("");
    file.disabled = !current;
    if (!current || (!local && !current.lyrics)) return;
    try {
      let source = local;
      if (!source) {
        const res = await fetch(current.lyrics, { signal: request.signal });
        if (!res.ok || res.redirected) throw Error();
        source = await res.blob();
      }
      if (source.size > 500000) throw Error();
      const text = await source.text();
      if (token === revision)
        render(text, !local && current.lyrics?.startsWith("/preview/"));
    } catch {
      if (token === revision)
        info.textContent = "Use uma letra LRC ou TXT em UTF-8 de até 500 KB.";
    }
  }

  file.onchange = () => {
    const source = file.files[0];
    file.value = "";
    if (source) {
      mode("lyrics");
      load(source);
    }
  };
  document.addEventListener("player:track", () => load());
  for (const e of ["timeupdate", "seeked", "loadedmetadata"])
    audio.addEventListener(e, () => sync());
  window.addEventListener("hashchange", () => sync(true));
  load();
})();
