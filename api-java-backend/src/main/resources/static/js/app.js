"use strict";
const $ = (selector) => document.querySelector(selector);
const all = (selector) => [...document.querySelectorAll(selector)];
const me = Number(document.body.dataset.me);
const person = document.body.dataset.name;
const audio = $("#audio");
const mark = "/art/disco.svg";
const selections = [
  "À meia-luz",
  "A dois",
  "Na estrada",
  "Manhã calma",
  "Jazz de madrugada",
  "Vozes de veludo",
  "Som de domingo",
  "Depois das onze",
  "Só nós dois",
];
// Estas fichas mostram capas e créditos. As prévias de áudio pertencem a outras faixas.
const records = [
  {
    title: "Margem",
    artist: "Adriana Calcanhotto",
    genre: "MPB",
    cover: "/art/capas/margem.webp",
    author: "Murilo Avesso",
    license: "CC0 1.0",
    url: "https://commons.wikimedia.org/wiki/File:Adriana_Calcanhotto_Margem.png",
    licenseUrl: "https://creativecommons.org/publicdomain/zero/1.0/",
  },
  {
    title: "Jazz Sabbath",
    artist: "Jazz Sabbath",
    genre: "Jazz",
    cover: "/art/capas/jazz-sabbath.webp",
    author: "HovenBlackstock",
    license: "CC BY-SA 4.0",
    url: "https://commons.wikimedia.org/wiki/File:JazzSabbathCover.jpg",
    licenseUrl: "https://creativecommons.org/licenses/by-sa/4.0/",
  },
  {
    title: "Episodes",
    artist: "Karcius",
    genre: "Rock",
    cover: "/art/capas/episodes.webp",
    author: "Patricia Nadeau e David Lavigne / Sylvain.Auclair",
    license: "CC BY-SA 4.0",
    url: "https://commons.wikimedia.org/wiki/File:KarciusEPISODEScover3000x3000.jpg",
    licenseUrl: "https://creativecommons.org/licenses/by-sa/4.0/",
  },
  {
    title: "What We Bring",
    artist: "Ben Wendel",
    genre: "Jazz",
    cover: "/art/capas/what-we-bring.webp",
    author: "Ben Wendel",
    license: "CC BY-SA 4.0",
    url: "https://commons.wikimedia.org/wiki/File:What_We_Bring_Album_Cover.jpg",
    licenseUrl: "https://creativecommons.org/licenses/by-sa/4.0/",
  },
  {
    title: "Manifesto Musical",
    artist: "Henrique e Juliano",
    genre: "Sertanejo",
    cover: "/art/capas/manifesto.webp",
    author: "Henrique e Juliano",
    license: "CC BY 3.0",
    url: "https://commons.wikimedia.org/wiki/File:Manifesto_Musical_(Álbum_Capa).jpg",
    licenseUrl: "https://creativecommons.org/licenses/by/3.0/",
  },
  {
    title: "1,000 Hours",
    artist: "Green Day",
    genre: "Punk",
    cover: "/art/capas/hours.webp",
    author: "Green Day",
    license: "Domínio público",
    url: "https://commons.wikimedia.org/wiki/File:1,000_Hours_Cover.jpg",
    licenseUrl: null,
  },
  {
    title: "The First Day",
    artist: "Karcius",
    genre: "Rock",
    cover: "/art/capas/first-day.webp",
    author: "Michael Cloutier",
    license: "CC BY-SA 4.0",
    url: "https://commons.wikimedia.org/wiki/File:KarciusTFDcover3000x3000.jpg",
    licenseUrl: "https://creativecommons.org/licenses/by-sa/4.0/",
  },
  {
    title: "Ghosts V: Together",
    artist: "Nine Inch Nails",
    genre: "Ambient",
    cover: "/art/capas/ghosts.webp",
    author: "The Null Corporation",
    license: "Domínio público",
    url: "https://commons.wikimedia.org/wiki/File:Ghosts_V_Together_(album_cover).jpg",
    licenseUrl: null,
  },
  {
    title: "Keep the Blue",
    artist: "Justin Chart",
    genre: "Jazz",
    cover: "/art/capas/keep.webp",
    author: "BBWritersInc",
    license: "CC0 1.0",
    url: "https://commons.wikimedia.org/wiki/File:Justin_Chart_-_Keep_the_Blue_album_cover.jpg",
    licenseUrl: "https://creativecommons.org/publicdomain/zero/1.0/",
  },
  {
    title: "Belgrave",
    artist: "Belgrave",
    genre: "Rock",
    cover: "/art/capas/belgrave.webp",
    author: "Belgrave",
    license: "CC BY-SA 3.0",
    url: "https://commons.wikimedia.org/wiki/File:Front_Final.jpg",
    licenseUrl: "https://creativecommons.org/licenses/by-sa/3.0/",
  },
];
const tracks = all("#tracks article").map((row, i) => ({
  ...row.dataset,
  row,
  art: row.dataset.art || (row.dataset.demo != null ? "/art/previa-" + row.dataset.demo + ".svg" : mark),
  src: row.dataset.audio || null,
}));
let index = 0,
  current = null,
  collection = 0,

  localUrl,
  notice;
let likes = new Set();
function toast(message) {
  const box = $("#toast");
  clearTimeout(notice);
  box.hidden = false;
  box.textContent = message;
  notice = setTimeout(() => (box.hidden = true), 4200);
}
function el(tag, text, cls) {
  const node = document.createElement(tag);
  if (text != null) node.textContent = text;
  if (cls) node.className = cls;
  return node;
}
function picture(src) {
  const img = el("img");
  img.referrerPolicy = "no-referrer";
  img.onerror = () => { img.onerror = null; img.src = mark; };
  img.src = src;
  img.alt = "";
  return img;
}
function button(text, action) {
  const b = el("button", text);
  b.type = "button";
  b.onclick = action;
  return b;
}

function route() {
  const section = location.hash.slice(1).split("/")[0];
  const titles = {
    inicio: "Olá, " + person,
    pesquisa: "Buscar",
    biblioteca: "Biblioteca",
    perfil: "Meu perfil",
    conversas: "Conversas",
    vitrola: "Vitrola",
  };
  const active = Object.hasOwn(titles, section) ? section : "inicio";
  for (const panel of all("main>section")) panel.hidden = panel.id !== active;
  const jamView = location.hash === "#conversas/jam";
  $("#jam-tip").hidden = !jamView;
  $("#greeting").textContent = jamView ? "Jam" : titles[active];
  all("nav a").forEach((a) => {
    if (a.hash === (jamView ? "#conversas/jam" : "#" + active))
      a.setAttribute("aria-current", "page");
    else a.removeAttribute("aria-current");
  });
  if (active === "biblioteca") {
    const n = Number(location.hash.split("/")[1]);
    collection = selections[n] ? n : 0;
    $("#list-title").textContent = selections[n] || "Todas as faixas";
    $("#filter").value = "";
    renderShelf().catch(report);
    filter();
    for (let i = 0; i < tracks.length; i++)
      tracks[i].row.style.order =
        (i + tracks.length - (collection % tracks.length)) % tracks.length;
  }
  if (active === "pesquisa") {
    $("#search").focus();
    searchMusic();
  }
  if (active === "conversas") refresh().catch(report);
  document.title = titles[active];
  window.scrollTo(0, 0);
}
function filter() {
  const phrase = $("#filter").value.toLocaleLowerCase();
  for (const t of tracks) {
    t.row.hidden =
      !(t.title + " " + t.artist).toLocaleLowerCase().includes(phrase);
    t.row.querySelector(".like").setAttribute("aria-pressed", likes.has(t.id));
  }
  $("#empty").hidden = tracks.some((t) => !t.row.hidden);
}
$("#filter").oninput = filter;
for (const btn of all("[data-set]"))
  btn.onclick = () => (location.hash = "biblioteca/" + btn.dataset.set);
const release = $("#release");
function showRecord(item) {
  $("#stamp").src = $("#sleeve").src = item.cover;
  $("#release-title").textContent = item.title;
  $("#performer").textContent = item.artist;
  $("#genre").textContent = item.genre;
  const source = el("a", "Wikimedia Commons");
  source.href = item.url;
  source.target = "_blank";
  source.rel = "noopener noreferrer";
  const rights = item.licenseUrl
    ? el("a", item.license)
    : el("span", item.license);
  if (item.licenseUrl) {
    rights.href = item.licenseUrl;
    rights.target = "_blank";
    rights.rel = "noopener noreferrer";
  }
  $(".credit").replaceChildren(
    "Capa de " + item.author + ". ",
    rights,
    ". Imagem redimensionada. ",
    source,
  );
  release.showModal();
}
const normalize = (s) =>
  s
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLocaleLowerCase("pt-BR")
    .trim();
let genre = "Todos";
let expanded = false;
$("#more").onclick = () => {
  expanded = !expanded;
  discover();
};
function sleeve(item) {
  const card = el("button");
  card.type = "button";
  const wrap = el("span", null, "jacket");
  const disc = el("span", null, "record");
  disc.append(picture(item.cover));
  wrap.append(disc, picture(item.cover));
  card.append(wrap, el("b", item.title), el("small", item.artist));
  card.setAttribute("aria-haspopup", "dialog");
  // O primeiro toque mostra o vinil e o segundo abre a ficha do álbum.
  card.addEventListener("pointerdown", (e) => {
    card.touch = e.pointerType === "touch";
  });
  card.onclick = (e) => {
    if (card.touch && e.detail && !card.classList.contains("unpacked")) {
      all(".unpacked").forEach((other) => other.classList.remove("unpacked"));
      card.classList.add("unpacked");
      return;
    }
    showRecord(item);
  };
  return card;
}
document.addEventListener("pointerdown", (e) => {
  for (const card of all(".unpacked"))
    if (!card.contains(e.target)) card.classList.remove("unpacked");
});
function discover() {
  const chosen = records.filter(
    (r) =>
      genre === "Todos" || r.genre === genre,
  );
  $("#covers").replaceChildren();
  $("#more").hidden = chosen.length <= 5 || genre !== "Todos";
  $("#more").textContent = expanded ? "Mostrar menos" : "Ver todos";
  $("#more").setAttribute("aria-expanded", expanded);
  for (const item of chosen.slice(
    0,
    expanded || genre !== "Todos" ? chosen.length : 5,
  )) {
    $("#covers").append(sleeve(item));
  }
  $("#no-sleeves").hidden = !!chosen.length;
  for (const b of all("#genres button"))
    b.setAttribute("aria-pressed", b.textContent === genre);

}
for (const name of ["Todos", ...new Set(records.map((r) => r.genre))]) {
  const b = button(name, () => {
    genre = name;
    discover();
  });
  $("#genres").append(b);
}
let requestNo = 0, debounce;
function asTrack(song) {
  return {
    ...song,
    id: String(song.id),
    art: song.art || (song.demo != null ? "/art/previa-" + song.demo + ".svg" : mark),
    src: song.audio || null,
  };
}
function songRow(t, onPlay) {
  const line = el("article");
  const playButton = button("", onPlay);
  playButton.className = "track";
  const copy = el("span");
  copy.append(el("b", t.title), el("small", [t.artist, t.album].filter(Boolean).join(" · ")));
  playButton.append(picture(t.art), copy);
  if (!t.src) playButton.append(el("small", "Só ficha"));
  const heart = button("", null);
  heart.className = "like";
  heart.append(el("i", null, "i-heart"));
  bindHeart(heart, t);
  line.append(playButton, heart, addButton(t));
  return line;
}
function playResult(t) {
  if (joined) return toast("Saia da Jam para mudar de faixa.");
  const i = tracks.findIndex((row) => row.id === t.id);
  if (i >= 0) return choose(i, true);
  albumQueue = [];
  select(t);
  location.hash = "vitrola";
  if (t.src) play();
}
async function searchMusic(page = 0) {
  const token = ++requestNo;
  const q = normalize($("#search").value).replace(/\s+/g, " ");
  const matches = records.filter((r) =>
    normalize([r.title, r.artist, r.genre].join(" ")).includes(q));
  if (!page) {
    $("#found").replaceChildren(...matches.map(sleeve));
    $("#found-heading").hidden = !matches.length;
    $("#hits").replaceChildren();
  }
  $("#continue").hidden = true;
  $("#feedback").textContent = "Procurando…";
  try {
    const result = await api("/busca?q=" + encodeURIComponent(q) + "&page=" + page);
    if (token !== requestNo) return;
    for (const song of result.items) {
      const t = asTrack(song);
      $("#hits").append(songRow(t, () => playResult(t)));
    }
    $("#continue").hidden = !result.more;
    $("#continue").onclick = () => searchMusic(page + 1);
    const count = $("#hits").childElementCount;
    $("#hits-heading").hidden = !count;
    $("#feedback").textContent = matches.length || count
      ? "" : "Nada encontrado. Tente outro artista, faixa ou álbum.";
  } catch (e) {
    if (token === requestNo) $("#feedback").textContent = e.message;
  }
}
$("#search").oninput = () => {
  ++requestNo;
  clearTimeout(debounce);
  debounce = setTimeout(searchMusic, 170);
};
for (const [i, name] of selections.entries()) {
  const b = button(name, () => (location.hash = "biblioteca/" + i));
  b.prepend(el("i", null, "i-list-music"));
  $("#sets").append(b);
}
tracks.forEach((t, i) => {
  t.row.querySelector("img").src = t.art;
  t.row.querySelector(".track").onclick = () => choose(i, true);
  const like = t.row.querySelector(".like");
  like.setAttribute("aria-label", "Curtir " + t.title);
  bindHeart(like, t);
  t.row.append(addButton(t));
  if (i >= 6) return;
  const quick = button(null, () => choose(i, true));
  const name = el("span", t.title);
  name.append(el("small", t.artist));
  quick.append(picture(t.art), name, el("i", null, "i-play"));
  $("#quick").append(quick);
});
if (!tracks.length)
  $("#quick").textContent = "O catálogo está vazio. Abra um áudio na vitrola.";

discover();
function time(seconds) {
  const n = Number.isFinite(seconds) ? Math.floor(seconds) : 0;
  return Math.floor(n / 60) + ":" + String(n % 60).padStart(2, "0");
}
function progress() {
  const ratio = audio.duration ? audio.currentTime / audio.duration : 0;
  $("#seek").value = ratio * 100;
  $(".seek time:first-child").textContent = time(audio.currentTime);
  $(".seek time:last-child").textContent = time(audio.duration);
  $(".arm").style.setProperty("--angle", 21 + ratio * 15 + "deg");
}
function playing(on) {
  document.body.classList.toggle("playing", on);
  $("#toggle i").className = on ? "i-pause" : "i-play";
  $("#toggle").setAttribute("aria-label", on ? "Pausar" : "Reproduzir");
}
function play() {
  if (!current?.src) {
    location.hash = "vitrola";
    toast("Selecione um arquivo de áudio na vitrola.");
    return;
  }
  audio.play().catch((e) => {
    if (e.name !== "AbortError")
      toast("Não foi possível reproduzir esse áudio.");
  });
}
function syncLike() {
  const saved = !!current && likes.has(current.id);
  $("#deck-add").hidden = !current?.id;
  $("#deck-like").hidden = !current?.id;
  $("#deck-like").setAttribute("aria-pressed", saved);
  $("#deck-like span").textContent = saved ? "Curtida" : "Curtir";
}
$("#deck-like").onclick = () => changeHeart(current).catch(report);
function select(t) {
  audio.pause();
  current = t;
  syncLike();
  if (t.src) audio.src = t.src;
  else audio.removeAttribute("src");
  audio.load();
  document.body.dataset.track = t.demo ?? "local";
  $("#current img").src = $("#label").src = t.art;
  $("#large-title").textContent = $("#current b").textContent = t.title;
  $("#large-artist").textContent = $("#current small").textContent = t.artist;
  $("#preview-note").textContent = t.id
    ? t.src
      ? t.demo != null ? "Prévia instrumental de 22 segundos" : "Faixa do catálogo"
      : "Somente metadados"
    : "Arquivo local";
  progress();
  document.dispatchEvent(new Event("player:track"));
}
function choose(i, open = false) {
  if (!joined) albumQueue = [];
  if (joined)
    return toast(
      "Use a fila em Conversas ou saia da Jam para trocar de faixa.",
    );
  if (!tracks.length) {
    location.hash = "vitrola";
    return;
  }
  index = (i + tracks.length) % tracks.length;
  select(tracks[index]);
  if (open) location.hash = "vitrola";
  play();
}
if (tracks.length) select(tracks[0]);
$("#listen").onclick = () => choose(0, true);
$("#next").onclick = () => stepQueue(1);
$("#prev").onclick = () => stepQueue(-1);
$("#toggle").onclick = () => (audio.paused ? play() : audio.pause());
audio.onplaying = () => playing(true);
for (const event of ["pause", "ended", "waiting", "emptied", "error"])
  audio.addEventListener(event, () => playing(false));
audio.ontimeupdate = audio.onloadedmetadata = progress;
$("#seek").oninput = (e) => {
  if (audio.duration)
    audio.currentTime = (audio.duration * e.target.value) / 100;
};
$("#local").onchange = (e) => {
  if (joined) {
    e.target.value = "";
    return toast("Saia da Jam para abrir um arquivo pessoal.");
  }
  const file = e.target.files[0];
  if (!file) return;
  if (localUrl) URL.revokeObjectURL(localUrl);
  albumQueue = [];
  localUrl = URL.createObjectURL(file);
  select({
    title: file.name,
    artist: "Neste dispositivo",
    art: mark,
    src: localUrl,
  });
  play();
};

async function api(path = "", payload) {
  const options =
    payload === undefined
      ? {}
      : {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            "X-CSRF-TOKEN": $("meta[name=csrf]").content,
          },
          body: JSON.stringify(payload),
        };
  const response = await fetch("/social" + path, options);
  if (response.redirected) {
    location.href = "/login?expirou";
    throw Error("Entre novamente.");
  }
  const raw = await response.text();
  let data;
  try {
    data = raw ? JSON.parse(raw) : null;
  } catch {
    throw Error("Reabra a página para atualizar sua sessão.");
  }
  if (!response.ok) throw Error(data?.message || "Tente novamente.");
  return data;
}
const report = (e) => toast(e.message || "Verifique sua conexão.");
for (const a of all(".avatar")) a.textContent = person[0].toUpperCase();
const avatar = new Image();
avatar.onload = () =>
  all(".avatar").forEach((a) => {
    a.textContent = "";
    a.style.backgroundImage = "url(/social/foto)";
  });
avatar.src = "/social/foto";
$("#edit").onsubmit = async (e) => {
  e.preventDefault();
  const fields = e.target.elements;
  try {
    let photo = null;
    if ($("#photo").files.length) {
      const img = await createImageBitmap($("#photo").files[0]);
      const canvas = el("canvas");
      canvas.width = canvas.height = 384;
      const side = Math.min(img.width, img.height);
      canvas
        .getContext("2d")
        .drawImage(
          img,
          (img.width - side) / 2,
          (img.height - side) / 2,
          side,
          side,
          0,
          0,
          384,
          384,
        );
      img.close();
      photo = canvas.toDataURL("image/jpeg", 0.88).split(",")[1];
    }
    await api("/perfil", {
      name: fields.namedItem("name").value,
      bio: fields.bio.value,
      photo,
    });
    location.reload();
  } catch (error) {
    report(error);
  }
};

let room = null,
  last = "",
  snapshot = "";
async function refresh() {
  const data = await api();
  if (snapshot === JSON.stringify(data)) return;
  snapshot = JSON.stringify(data);
  $("#contacts").replaceChildren();
  $("#members").replaceChildren();
  $("#rooms").replaceChildren();
  for (const u of data.contacts) {
    const text = u.name + " " + (u.handle ? "@" + u.handle : "#" + u.id);
    $("#contacts").append(button(text, () => openChat([u.id])));
    const label = el("label", text),
      box = el("input");
    box.type = "checkbox";
    box.value = u.id;
    label.prepend(box);
    $("#members").append(label);
  }
  if (!data.contacts.length)
    $("#contacts").textContent = "Adicione alguém pelo ID ou nome.";
  for (const r of data.rooms)
    $("#rooms").append(button(r.title, () => enter(r)));
  if (!data.rooms.length) $("#rooms").textContent = "Nenhuma conversa ainda.";
}
$("#add").onsubmit = async (e) => {
  e.preventDefault();
  try {
    await api("/contatos", { query: $("#query").value });
    $("#query").value = "";
    toast("Contato salvo.");
    await refresh();
  } catch (error) {
    report(error);
  }
};
$("#group").onsubmit = (e) => {
  e.preventDefault();
  const ids = all("#members :checked").map((box) => Number(box.value));
  if (ids.length < 2) return toast("Selecione pelo menos dois contatos.");
  openChat(ids, e.target.elements.namedItem("title").value);
};
async function openChat(people, title = null) {
  try {
    const id = await api("/salas", { people, title });
    await refresh();
    enter(JSON.parse(snapshot).rooms.find((r) => r.id === id));
  } catch (error) {
    report(error);
  }
}
function enter(r) {
  if (room !== r.id && joined && jam?.host === me)
    return toast("Encerre sua Jam antes de mudar de conversa.");
  if (room !== r.id) resetJam();
  room = r.id;
  last = "";
  $("#room-name").textContent = r.title;
  $("#history").replaceChildren();
  if ($("#jam")) pollJam().catch(report);
  $("#send").hidden = false;
  $("#body").value = "";
  $("#body").focus({ preventScroll: true });
  if (matchMedia("(max-width:720px)").matches)
    $(".thread").scrollIntoView({ block: "start" });
  read().catch(report);
}
async function read() {
  const id = room;
  const messages = await api("/salas/" + id);
  if (room !== id || last === JSON.stringify(messages)) return;
  last = JSON.stringify(messages);
  const log = $("#history");
  log.replaceChildren();
  for (const m of messages.reverse()) {
    const p = el("p", null, m.sender === me ? "mine" : "");
    p.append(el("small", m.name));
    const playlist = selections.indexOf(m.body.slice(10));
    if (m.body.startsWith("Playlist: ") && playlist >= 0)
      p.append(
        button(m.body, () => (location.hash = "biblioteca/" + playlist)),
      );
    else p.append(document.createTextNode(m.body));
    if (m.track != null) {
      const i = tracks.findIndex((t) => Number(t.id) === m.track);
      if (i >= 0)
        p.append(button("Ouvir " + tracks[i].title, () => choose(i, true)));
      else p.append("Faixa indisponível nesta página.");
    }
    log.append(p);
  }
  log.scrollTop = log.scrollHeight;
}
async function send(body, track = null) {
  try {
    await api("/salas/" + room, { body, track });
    $("#body").value = "";
    await read();
  } catch (error) {
    report(error);
  }
}
$("#send").onsubmit = (e) => {
  e.preventDefault();
  if ($("#body").value.trim()) send($("#body").value);
};
$("#share").onclick = () =>
  current?.id
    ? send("", Number(current.id))
    : toast("Escolha uma faixa do catálogo.");
$("#share-list").onclick = () => {
  const pick = $("#picker");
  $("#picker-title").textContent = "Enviar seleção de músicas";
  const sendText = (text) => { pick.close(); send(text); };
  $("#picker [role=alert]").textContent = "";
  $("#list-choices").replaceChildren(
    button("Seleção da casa · " + selections[collection],
      () => sendText("Playlist: " + selections[collection])),
    ...shelf.lists.map((list) => button(list.name, async () => {
      try {
        const songs = await api(library + "/lists/" + list.id);
        const text = ["Playlist: " + list.name, ...songs.map((t) => t.title + " — " + t.artist)].join("\n");
        if (text.length > 1500) throw Error("Esta seleção excede o limite da mensagem.");
        sendText(text);
      } catch (e) { $("#picker [role=alert]").textContent = e.message; }
    })),
    el("small", "Envia os nomes das músicas como texto, mantendo sua lista privada."),
  );
  pick.showModal();
};
setInterval(async () => {
  if (document.hidden || $("#conversas").hidden) return;
  try {
    if (!$("#group").parentElement.open) await refresh();
    if (room) await read();
  } catch {
    last = "";
  }
}, 2500);
$(".skip-content").onclick = (e) => {
  e.preventDefault();
  $("#main-content").focus();
};
window.addEventListener("hashchange", route);
refreshShelf().catch(report);
route();

// A Jam compartilha comandos e posição. Cada navegador reproduz sua própria cópia da prévia.
let jam = null,
  joined = false,
  busy = false;
const playable = tracks.filter((t) => t.demo != null && t.src);
const byId = (id) => playable.find((t) => Number(t.id) === id);
function resetJam() {
  if (joined) audio.pause();
  joined = false;
  jam = null;
  $("#toggle").disabled = $("#seek").disabled = false;
  if ($("#jam")) $("#jam").hidden = true;
}
function paintJam(state) {
  if (!state && joined) {
    audio.pause();
    toast("A Jam terminou.");
  }
  jam = state;
  const host = state?.host === me;
  joined = !!state && (host || joined);
  if (joined) albumQueue = [];
  for (const selector of ["#toggle", "#seek"])
    $(selector).disabled = joined && !host;
  $("#jam").hidden = false;
  $("#invite").textContent = host
    ? "Encerrar Jam"
    : joined
      ? "Sair da Jam"
      : state
        ? "Entrar na Jam"
        : "Convidar para Jam";
  $("#advance").hidden = !host;
  $("#enqueue").hidden = $("#pick").hidden = !joined;
  $("#queue").textContent = state
    ? "Fila · " +
      state.queue.map((id) => byId(id)?.title || "Indisponível").join(" → ")
    : "";
  if (!joined) return;
  const t = byId(state.queue[0]);
  if (!t) return;
  // Testar uma capa cria uma cópia da faixa. A Jam só deve reiniciar se o áudio mudar.
  if (t.id !== current?.id || t.src !== current?.src) {
    index = tracks.indexOf(t);
    select(t);
  }
  if (!host && Math.abs(audio.currentTime - state.position) > 1.4)
    audio.currentTime = state.position;
  if (state.playing && audio.paused) play();
  else if (!state.playing && !audio.paused) audio.pause();
}
async function command(action, track) {
  const id = room;
  const payload = action
    ? { action, track, position: audio.currentTime, playing: !audio.paused }
    : undefined;
  const state = await api("/salas/" + id + "/jam", payload);
  if (id === room) paintJam(state);
}
async function pollJam() {
  if (!room || busy || !playable.length) return;
  busy = true;
  try {
    if (joined && jam?.host === me)
      await command(audio.ended ? "next" : "sync");
    else await command();
  } finally {
    busy = false;
  }
}
if ($("#jam")) {
  for (const t of playable) $("#pick").append(new Option(t.title, t.id));
  $("#invite").onclick = async () => {
    try {
      if (!jam) {
        await command(
          "create",
          Number((current?.id && current.src ? current : playable[0]).id),
        );
        await read();
      } else if (jam.host === me) await command("stop");
      else {
        joined = !joined;
        if (!joined) audio.pause();
        paintJam(jam);
      }
    } catch (e) {
      report(e);
    }
  };
  $("#enqueue").onclick = () =>
    command("add", Number($("#pick").value)).catch(report);
  $("#advance").onclick = () => command("next").catch(report);
  setInterval(() => {
    if (joined || !$("#conversas").hidden) pollJam().catch(report);
  }, 1100);
}
