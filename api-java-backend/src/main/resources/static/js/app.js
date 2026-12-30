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
// Fichas visuais, separadas das faixas autorais disponíveis para reprodução.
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
  art: mark,
  src:
    row.dataset.demo != null ? "/preview/" + row.dataset.demo + ".mp3" : null,
}));
let index = 0,
  current = null,
  collection = 0,
  onlyLikes = false,
  localUrl,
  notice;
let likes = new Set();
try {
  likes = new Set(JSON.parse(localStorage.getItem("vinil:" + me) || "[]"));
} catch {}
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
    onlyLikes = false;
    filter();
    for (let i = 0; i < tracks.length; i++)
      tracks[i].row.style.order =
        (i + tracks.length - (collection % tracks.length)) % tracks.length;
  }
  if (active === "conversas") refresh().catch(report);
  document.title = titles[active];
  window.scrollTo(0, 0);
}
function filter() {
  const phrase = $("#filter").value.toLocaleLowerCase();
  $("#starred").setAttribute("aria-pressed", onlyLikes);
  for (const t of tracks) {
    t.row.hidden =
      (onlyLikes && !likes.has(t.id)) ||
      !(t.title + " " + t.artist).toLocaleLowerCase().includes(phrase);
    t.row.querySelector(".like").setAttribute("aria-pressed", likes.has(t.id));
  }
  $("#empty").hidden = tracks.some((t) => !t.row.hidden);
}
$("#filter").oninput = filter;
$("#starred").onclick = () => {
  onlyLikes = !onlyLikes;
  filter();
};
for (const btn of all("[data-set]"))
  btn.onclick = () => (location.hash = "biblioteca/" + btn.dataset.set);
const release = $("#release");
function showRecord(item) {
  $("#sleeve").src = item.cover;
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
function discover() {
  const q = normalize($("#search").value);
  const chosen = records.filter(
    (r) =>
      (genre === "Todos" || r.genre === genre) &&
      normalize(r.title + " " + r.artist).includes(q),
  );
  $("#covers").replaceChildren();
  $("#more").hidden = chosen.length <= 5 || !!q || genre !== "Todos";
  $("#more").textContent = expanded ? "Mostrar menos" : "Ver todos";
  $("#more").setAttribute("aria-expanded", expanded);
  for (const item of chosen.slice(
    0,
    expanded || q || genre !== "Todos" ? chosen.length : 5,
  )) {
    const b = button("", () => showRecord(item));
    b.append(
      picture(item.cover),
      el("b", item.title),
      el("small", item.artist),
    );
    $("#covers").append(b);
  }
  $("#no-sleeves").hidden = !!chosen.length;
  for (const b of all("#genres button"))
    b.setAttribute("aria-pressed", b.textContent === genre);
  for (const b of all("#quick button"))
    b.hidden = !normalize(
      b.textContent + " " + b.querySelector("small").textContent,
    ).includes(q);
  $("#quick-empty").hidden =
    !tracks.length || !!$("#quick button:not([hidden])");
}
for (const name of ["Todos", ...new Set(records.map((r) => r.genre))]) {
  const b = button(name, () => {
    genre = name;
    discover();
  });
  $("#genres").append(b);
}
$("#search").addEventListener("input", discover);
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
  like.onclick = () => {
    if (!likes.delete(t.id)) likes.add(t.id);
    try {
      localStorage.setItem("vinil:" + me, JSON.stringify([...likes]));
    } catch {}
    filter();
    syncLike();
  };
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
