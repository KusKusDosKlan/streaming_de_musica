"use strict";
const library = "/biblioteca";
let shelf = { lists: [], likes: [] };
let albumQueue = [], queueIndex = 0;
let generation = 0, loadNo = 0, savingHeart = false;

function bindHeart(heart, track) {
  heart.dataset.heart = track.id;
  heart.setAttribute("aria-pressed", likes.has(track.id));
  heart.setAttribute("aria-label", "Curtir " + track.title);
  heart.onclick = () => changeHeart(track).catch(report);
}

async function changeHeart(t) {
  if (savingHeart || !t?.id) return;
  savingHeart = true;
  try {
    const liked = !likes.has(t.id);
    await api(library + "/likes/" + t.id, { liked });
    await refreshShelf();
    toast(liked ? "Adicionada às músicas curtidas." : "Removida das curtidas.");
  } finally {
    savingHeart = false;
  }
}

function coverFor(list) {
  const art = el("span", null, "collection-art");
  if (list.art) art.append(picture(list.art));
  else {
    art.style.setProperty("--color", list.color);
    art.append(el("i", null, list.id ? "i-list-music" : "i-heart"));
  }
  return art;
}

function total(n) {
  return n === 1 ? "1 música" : n + " músicas";
}

async function refreshShelf() {
  const ticket = ++loadNo;
  const data = await api(library);
  if (ticket !== loadNo) return;
  shelf = data;
  likes = new Set(shelf.likes.map((t) => String(t.id)));
  for (const b of all("[data-heart]"))
    b.setAttribute("aria-pressed", likes.has(b.dataset.heart));
  syncLike();
  const favorites = {
    name: "Músicas curtidas", color: "#91314d", size: shelf.likes.length,
    description: "As faixas que você marcou com o coração.",
  };
  shelf.all = [favorites, ...shelf.lists];
  $("#shelves").replaceChildren();
  $("#side-lists").replaceChildren();
  for (const list of shelf.all) {
    const hash = "#biblioteca/" + (list.id ? "lista-" + list.id : "curtidas");
    const tile = el("a");
    tile.href = hash;
    const label = el("span");
    label.append(el("b", list.name), el("small", total(list.size)));
    tile.append(coverFor(list), label);
    $("#shelves").append(tile);
    const side = el("a");
    side.href = hash;
    side.append(coverFor(list), el("span", list.name));
    $("#side-lists").append(side);
  }
  if (!$("#biblioteca").hidden) await renderShelf();
}

function playQueue(items, at) {
  if (joined) return toast("Saia da Jam para ouvir a playlist.");
  albumQueue = items.filter((t) => t.src);
  queueIndex = at ? albumQueue.indexOf(at) : 0;
  if (queueIndex < 0 || !albumQueue.length) {
    albumQueue = [];
    return toast("Esta faixa ainda não tem áudio.");
  }
  select(albumQueue[queueIndex]);
  location.hash = "vitrola";
  play();
}

function stepQueue(step) {
  if (!albumQueue.length) return choose(index + step);
  const n = (queueIndex + step + albumQueue.length) % albumQueue.length;
  playQueue(albumQueue, albumQueue[n]);
}

async function renderShelf() {
  const version = ++generation;
  const part = location.hash.split("/")[1] || "";
  const detail = /^(curtidas|lista-\d+)$/.test(part);
  $("#collection-home").hidden = !!part;
  $("#page-tracks").hidden = detail;
  $("#collection-detail").hidden = !detail;
  if (!detail || !shelf.all) return;
  $("#list-actions").replaceChildren();
  $("#saved-songs").replaceChildren();
  const list = shelf.all.find((p) => (p.id ? "lista-" + p.id : "curtidas") === part);
  if (!list) {
    $("#list-hero").textContent = "Playlist indisponível.";
    return;
  }
  const info = el("div");
  info.append(el("h2", list.name), el("p", list.description), el("small", total(list.size)));
  $("#list-hero").style.setProperty("--color", list.color);
  $("#list-hero").replaceChildren(coverFor(list), info);
  const result = list.id ? await api(library + "/lists/" + list.id) : shelf.likes;
  if (generation !== version || $("#biblioteca").hidden) return;
  const items = result.map(asTrack);
  const listen = button("Reproduzir", () => playQueue(items));
  listen.className = "primary";
  listen.disabled = !items.some((t) => t.src);
  const find = el("a", "Buscar músicas");
  find.href = "#pesquisa";
  $("#list-actions").append(listen, find);
  if (!items.length)
    $("#saved-songs").textContent = list.id ? "Adicione a primeira música pelo botão +." : "Curta uma música para guardá-la aqui.";
  for (const song of items) {
    const row = songRow(song, () => playQueue(items, song));
    $("#saved-songs").append(row);
  }
}

document.addEventListener("DOMContentLoaded", () => {
  $("#audio").addEventListener("ended", () => {
    if (!joined && queueIndex + 1 < albumQueue.length) stepQueue(1);
  });
  let old = [];
  try {
    old = JSON.parse(localStorage.getItem("vinil:" + me) || "[]");
  } catch {}
  if (!Array.isArray(old) || !old.length) return;
  const migrate = $("#import");
  migrate.hidden = false;
  migrate.onclick = async () => {
    migrate.disabled = true;
    try {
      for (const id of new Set(old.filter((n) => /^[1-9]\d*$/.test(n))))
        await api(library + "/likes/" + id, { liked: true });
      await refreshShelf();
      localStorage.removeItem("vinil:" + me);
      migrate.hidden = true;
    } catch (e) {
      report(e);
    } finally {
      migrate.disabled = false;
    }
  };
});
