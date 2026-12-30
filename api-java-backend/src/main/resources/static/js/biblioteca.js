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
  if (list.id) {
    $("#list-actions").append(
      button("Editar", () => editList(list)),
      button("Excluir", () => deleteList(list)),
    );
  }
  if (!items.length)
    $("#saved-songs").textContent = list.id ? "Adicione a primeira música pelo botão +." : "Curta uma música para guardá-la aqui.";
  for (const song of items) {
    const row = songRow(song, () => playQueue(items, song));
    if (list.id) row.append(orderControls(list, items, song));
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

function addButton(t) {
  const add = button("", () => pickList(t));
  add.setAttribute("aria-label", "Adicionar " + t.title + " à playlist");
  add.append(el("i", null, "i-plus"));
  add.className = "add-song";
  return add;
}

function pickList(t) {
  const sheet = $("#picker");
  sheet.querySelector("[role=alert]").textContent = "";
  $("#picker-title").textContent = "Adicionar à playlist";
  $("#list-choices").replaceChildren(
    el("p", t.title + " · " + t.artist),
    button("+ Nova playlist", () => {
      sheet.close();
      editList(null, t);
    }),
    ...shelf.lists.map((list) => {
      const pick = button(list.name, async () => {
        pick.disabled = true;
        try {
          await appendSong(list, t);
          sheet.close();
          toast("Adicionada a " + list.name + ".");
        } catch (e) {
          sheet.querySelector("[role=alert]").textContent = e.message;
        } finally {
          pick.disabled = false;
        }
      });
      pick.prepend(coverFor(list));
      return pick;
    }),
  );
  sheet.showModal();
}

async function appendSong(list, song) {
  const items = await api(library + "/lists/" + list.id);
  if (items.some((item) => String(item.id) === song.id))
    throw Error("Essa música já está na playlist.");
  await saveOrder(list, [...items, song]);
}

async function saveOrder(list, items) {
  if (items.length > 250) throw Error("Limite de 250 músicas por playlist.");
  await api(library + "/lists/" + list.id + "/tracks", {
    tracks: items.map((t) => Number(t.id)), revision: list.revision,
  });
  await refreshShelf();
}

function orderControls(list, items, song) {
  const group = el("div", null, "reorder");
  const at = items.indexOf(song);
  function move(label, symbol, delta, disabled) {
    const b = button(symbol, async () => {
      const changed = items.slice();
      changed.splice(at, 1);
      if (delta) changed.splice(at + delta, 0, song);
      b.disabled = true;
      try {
        await saveOrder(list, changed);
        toast(delta ? "Ordem salva." : "Música removida da playlist.");
      } catch (e) {
        report(e);
        b.disabled = false;
      }
    });
    b.setAttribute("aria-label", label + " " + song.title);
    b.title = label;
    b.disabled = disabled;
    return b;
  }
  group.append(
    move("Subir", "↑", -1, at === 0),
    move("Descer", "↓", 1, at === items.length - 1),
    move("Remover", "×", 0, false),
  );
  return group;
}

function editList(list, track) {
  const sheet = $("#editor");
  const form = $("#editor-form");
  const fields = form.elements;
  const error = sheet.querySelector("[role=alert]");
  error.textContent = "";
  $("#editor-title").textContent = list ? "Editar playlist" : "Nova playlist";
  fields.namedItem("title").value = list?.name || "";
  fields.description.value = list?.description || "";
  fields.tint.value = list?.color || "#8b2441";
  let art = list?.art || null;
  const choices = [
    { title: "Usar cor", cover: null },
    ...["À meia-luz", "Baía azul", "Do lado de cá"].map((title, i) => ({
      title, cover: "/art/previa-" + i + ".svg",
    })),
    ...records,
  ];
  function preview() {
    $("#mock-cover").replaceChildren(coverFor({ id: 1, art, color: fields.tint.value }));
    $("#attribution").replaceChildren();
    const record = records.find((r) => r.cover === art);
    if (record) {
      const link = el("a", record.author + " · " + record.license);
      link.href = record.url;
      link.target = "_blank";
      link.rel = "noopener noreferrer";
      $("#attribution").append(link);
    }
    all("#pictures button").forEach((b, i) =>
      b.setAttribute("aria-pressed", choices[i].cover === art));
  }
  $("#pictures").replaceChildren(...choices.map((item) => {
    const b = button("", () => { art = item.cover; preview(); });
    b.setAttribute("aria-label", item.title);
    b.append(item.cover ? picture(item.cover) : el("i", null, "i-list-music"));
    return b;
  }));
  fields.tint.oninput = preview;
  preview();
  form.onsubmit = async (event) => {
    event.preventDefault();
    const submit = form.querySelector("[type=submit]");
    submit.disabled = true;
    try {
      const id = await api(library + "/lists" + (list ? "/" + list.id : ""), {
        name: fields.namedItem("title").value.trim(), description: fields.description.value,
        color: fields.tint.value, art, revision: list?.revision || 0,
      });
      sheet.close();
      await refreshShelf();
      if (track) await appendSong({ id, revision: 0 }, track);
      location.hash = "biblioteca/lista-" + (list?.id || id);
    } catch (e) {
      if (sheet.open) error.textContent = e.message;
      else report(e);
    } finally {
      submit.disabled = false;
    }
  };
  sheet.showModal();
  fields.namedItem("title").focus();
}

function deleteList(list) {
  const dialog = $("#deletion");
  $("#delete-title").textContent = "Excluir “" + list.name + "”?";
  dialog.querySelector("[role=alert]").textContent = "";
  $("#confirm-delete").onclick = async () => {
    try {
      await api(library + "/lists/" + list.id + "/delete?revision=" + list.revision, {});
      dialog.close();
      location.hash = "biblioteca";
      await refreshShelf();
    } catch (e) {
      dialog.querySelector("[role=alert]").textContent = e.message;
    }
  };
  dialog.showModal();
}

document.addEventListener("DOMContentLoaded", () => {
  $("#create-list").onclick = () => editList(null);
  $("#deck-add").onclick = () => pickList(current);
  for (const b of all("[data-dismiss]")) b.onclick = () => b.closest("dialog").close();
});
