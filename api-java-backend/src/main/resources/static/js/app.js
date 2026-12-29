"use strict";
const $ = (selector) => document.querySelector(selector);
const all = (selector) => [...document.querySelectorAll(selector)];
const me = Number(document.body.dataset.me);
const person = document.body.dataset.name;
const audio = $("#audio");
const art = (n) => "/art/art" + n + ".jpg";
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
const coverIds = [4, 8, 6, 5, 2, 4, 5, 6, 8];
const tracks = all("#tracks article").map((row, i) => ({
  ...row.dataset,
  row,
  art: art([1, 3, 7][i % 3]),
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
  $("#greeting").textContent = titles[active];
  all("nav a").forEach((a) => {
    if (a.hash === "#" + active) a.setAttribute("aria-current", "page");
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
  document.title = titles[active] + " | Vinil";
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
for (let i = 4; i < 9; i++) {
  const b = button(null, () => (location.hash = "biblioteca/" + i));
  const album = el("span", null, "album");
  album.append(el("span", null, "record"), picture(art(coverIds[i])));
  b.append(album, el("span", selections[i]));
  $("#covers").append(b);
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
  };
  if (i >= 3) return;
  const quick = button(null, () => choose(i, true));
  const name = el("span", t.title);
  name.append(el("small", t.artist));
  quick.append(picture(t.art), name);
  $("#quick").append(quick);
});
if (!tracks.length)
  $("#quick").textContent = "O catálogo está vazio. Abra um áudio na vitrola.";

function time(seconds) {
  const n = Number.isFinite(seconds) ? Math.floor(seconds) : 0;
  return Math.floor(n / 60) + ":" + String(n % 60).padStart(2, "0");
}
function progress() {
  const ratio = audio.duration ? audio.currentTime / audio.duration : 0;
  $("#seek").value = ratio * 100;
  $(".seek time:first-child").textContent = time(audio.currentTime);
  $(".seek time:last-child").textContent = time(audio.duration);
  $(".arm").style.setProperty("--angle", 23 + ratio * 18 + "deg");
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
function select(t) {
  audio.pause();
  current = t;
  if (t.src) audio.src = t.src;
  else audio.removeAttribute("src");
  audio.load();
  $("#current img").src = $("#label").src = t.art;
  $("#large-title").textContent = $("#current b").textContent = t.title;
  $("#large-artist").textContent = $("#current small").textContent = t.artist;
  $("#preview-note").textContent = t.id
    ? t.src
      ? "Prévia instrumental de 22 segundos"
      : "Somente metadados"
    : "Arquivo local";
  progress();
}
function choose(i, open = false) {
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
$("#next").onclick = () => choose(index + 1);
$("#prev").onclick = () => choose(index - 1);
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
  localUrl = URL.createObjectURL(file);
  select({
    title: file.name,
    artist: "Neste dispositivo",
    art: art(0),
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
  $("#body").focus();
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
$("#share-list").onclick = () => send("Playlist: " + selections[collection]);
setInterval(async () => {
  if (document.hidden || $("#conversas").hidden) return;
  try {
    if (!$("#group").parentElement.open) await refresh();
    if (room) await read();
  } catch {
    last = "";
  }
}, 2500);
window.addEventListener("hashchange", route);
route();

// Jam de demonstração. Apenas o identificador e a posição da prévia circulam.
let jam = null,
  joined = false,
  busy = false;
const playable = tracks.filter((t) => t.src);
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
  if (t !== current) {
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
