"use strict";
(() => {
  const icons={
  "grow": '<path d="M9 4H4v5m11-5h5v5M4 15v5h5m11-5v5h-5M4 4l6 6m10 10-6-6"/>',
  "play": "<path class=\"tri\" fill=\"currentColor\" d=\"M6 4.5q0-2.5 2.1-1.2l12.3 7.4q2 1.3 0 2.6L8.1 20.7Q6 22 6 19.5Z\" stroke=\"none\"/>",
  "pause": "<g fill=\"currentColor\" stroke=\"none\"><rect x=\"5\" y=\"3.5\" width=\"5\" height=\"17\" rx=\"1.5\"/><rect x=\"14\" y=\"3.5\" width=\"5\" height=\"17\" rx=\"1.5\"/></g>",
  "next": "<path d=\"M4 5Q4 3 5.7 4L17 11.1q1.4.9 0 1.8L5.7 20Q4 21 4 19Z\" fill=\"currentColor\" stroke=\"none\"/><path d=\"M19 5v14\" stroke-width=\"3\"/>",
  "repeat": "<path d=\"M3 11V9q0-4 4-4h13M17 2l3 3-3 3m4 5v2q0 4-4 4H4m3 3-3-3 3-3\"/>",
  "volume": "<path d=\"M3 9h4l5-4v14l-5-4H3Zm13 0q3 3 0 6m3-9q5 6 0 12\"/>",
  "mute": "<path d=\"M3 9h4l5-4v14l-5-4H3Zm13 0 6 6m0-6-6 6\"/>"
};
  // O componente tem estilos próprios e compartilha a mesma faixa da vitrola.
  const host=$("#mini-host"), shadow=host.attachShadow({mode:"open"});
  shadow.append($("#mini-template").content.cloneNode(true));
  const get=s=>shadow.querySelector(s);
  const mini=get("#floating"), seek=get(".seek"), volume=get("#levels input");
  get(".brand").append($(".brand svg").cloneNode(true));
  icons.prev='<g transform="translate(24 0) scale(-1 1)">'+icons.next+'</g>';
  function icon(target,name){
    target.innerHTML='<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'+icons[name]+'</svg>';
  }
  for(const i of shadow.querySelectorAll("[data-i]"))icon(i,i.dataset.i);
  const minimized = () => !host.hidden;
  const trigger = $("#minimize");
  const footer = $("footer");
  const root = document.documentElement;
  const css = get('link[rel="stylesheet"]');
  css.href = new URL(css.getAttribute("href"), document.baseURI).href;
  let floatingWindow = null;

  // A janela tem outro documento. Só as cores da capa acompanham os controles.
  function copyPalette() {
    if (!floatingWindow) return;
    for (const key of root.style) {
      if (key.startsWith("--lp-")) host.style.setProperty(key, root.style.getPropertyValue(key));
    }
  }
  const palette = new MutationObserver(copyPalette);

  function dock() {
    palette.disconnect();
    floatingWindow = null;
    host.hidden = true;
    host.removeAttribute("data-external");
    host.removeAttribute("style");
    footer.before(host);
    footer.hidden = false;
    levels(false);
    trigger.setAttribute("aria-expanded", "false");
  }

  function restore() {
    const win = floatingWindow;
    if (win) window.focus();
    dock();
    win?.close();
    location.hash = "vitrola";
    requestAnimationFrame(() => trigger.focus({ preventScroll: true }));
  }

  async function openWindow() {
    const pip = window.documentPictureInPicture;
    if (pip?.requestWindow) return pip.requestWindow({ width: 510, height: 208 });
    // Em computadores sem PiP, uma janela comum ainda pode sair da área do site.
    if (!matchMedia("(pointer: fine)").matches) return null;
    return window.open("", "_blank", "popup,width=510,height=208");
  }

  function detach(win) {
    floatingWindow = win;
    const doc = win.document;
    doc.documentElement.lang = "pt-BR";
    doc.title = "Miniplayer";
    host.setAttribute("data-external", "");
    copyPalette();
    palette.observe(root, { attributes: true, attributeFilter: ["style"] });
    // A posição externa é controlada pela barra de título do navegador.
    doc.body.append(host);
    doc.addEventListener("pointerdown", dismissLevels);
    win.addEventListener("pagehide", () => {
      if (floatingWindow === win) dock();
    }, { once: true });
  }

  trigger.onclick = async () => {
    if (minimized()) return restore();
    trigger.disabled = true;
    let win;
    try {
      win = await openWindow();
      if (win && !win.closed) detach(win);
    } catch {
      dock();
      win?.close();
    } finally {
      trigger.disabled = false;
    }
    if (!floatingWindow) {
      toast("Janela externa indisponível. Arraste o miniplayer pela alça dentro da página.");
    } else if (!window.documentPictureInPicture?.requestWindow) {
      toast("Janela comum aberta. Ela pode ficar atrás de outros aplicativos.");
    }
    host.hidden = false;
    footer.hidden = !floatingWindow;
    trigger.setAttribute("aria-expanded", "true");
    location.hash = "biblioteca";
    refresh();
    get(".play").focus({ preventScroll: true });
  };
  get("#open").onclick = get("#return").onclick = restore;
  window.addEventListener("hashchange", () => {
    if (minimized() && location.hash === "#vitrola") restore();
  });
  window.addEventListener("pagehide", () => {
    const win = floatingWindow;
    if (minimized()) dock();
    win?.close();
  });
  function refresh(){
    if(!minimized())return;
    const title=current?.title||"Escolha uma faixa", artist=current?.artist||"";
    get(".name").textContent=title;get(".artist").textContent=artist;
    get(".track").classList.toggle("long",title.length+artist.length>24);
    for(const img of shadow.querySelectorAll("img")){
      img.onerror=()=>{img.onerror=null;img.src=mark};
      img.src=current?.art||mark;
    }
    status();position();
  }
  function status(){
    const active=!audio.paused&&!audio.ended;
    icon(get(".play i"),active?"pause":"play");
    get(".play").setAttribute("aria-label",active?"Pausar":"Reproduzir");
    get(".play").disabled=$("#toggle").disabled;
    seek.disabled=$("#seek").disabled;
    for(const b of shadow.querySelectorAll(".next,.prev,#random"))b.disabled=joined;
    if(joined)audio.loop=false;
    get("#random").setAttribute("aria-pressed",String(audio.loop));
  }
  function position(){
    if(!minimized())return;
    const total=Number.isFinite(audio.duration)?audio.duration:0;
    seek.max=total||1;seek.value=audio.currentTime;
    get(".time").textContent=time(audio.currentTime);
    get(".duration").textContent=time(total);
    mini.style.setProperty("--pos",total?audio.currentTime/total*100+"%":"0%");
    if(!matchMedia("(prefers-reduced-motion:reduce)").matches)
      mini.style.setProperty("--spin",audio.currentTime*200+"deg");
  }
  get(".prev").onclick=()=>$("#prev").click();
  get(".next").onclick=()=>$("#next").click();
  get(".play").onclick=()=>$("#toggle").click();
  get("#random").onclick=()=>{if(!joined)audio.loop=!audio.loop;status()};
  seek.oninput=()=>{if(!$("#seek").disabled && audio.duration)audio.currentTime=+seek.value};
  function levels(show){
    get("#levels").hidden=!show;
    get("#sound").setAttribute("aria-expanded",String(show));
    if(show)volume.focus();
  }
  get("#sound").onclick=()=>levels(get("#levels").hidden);
  get("#silence").onclick=()=>{audio.muted=!audio.muted;if(!audio.volume)audio.volume=.7};
  volume.oninput=()=>{audio.muted=false;audio.volume=+volume.value};
  function sound(){
    volume.value=audio.muted?0:audio.volume;
    for(const target of ["#silence i","#sound i"])icon(get(target),+volume.value?"volume":"mute");
    get("#silence").setAttribute("aria-label",+volume.value?"Silenciar":"Ativar som");
  }
  sound();
  audio.addEventListener("volumechange",sound);
  document.addEventListener("player:track",refresh);
  document.addEventListener("player:cover",refresh);
  for(const event of ["timeupdate","loadedmetadata","seeked"])audio.addEventListener(event,position);
  for(const event of ["playing","pause","ended"])audio.addEventListener(event,status);
  new MutationObserver(status).observe($("#toggle"),{attributes:true,attributeFilter:["disabled"]});
  function dismissLevels(e) {
    if(!e.composedPath().includes(get("#levels"))&&!e.composedPath().includes(get("#sound")))levels(false);
  }
  document.addEventListener("pointerdown", dismissLevels);
  host.onkeydown=e=>{if(e.key==="Escape"){if(get("#levels").hidden)restore();else levels(false)}};
  const grip=get("#grip");
  let drag;
  function move(x,y){
    host.style.transform="none";
    host.style.bottom="auto";
    host.style.left=Math.max(6,Math.min(x,innerWidth-host.offsetWidth-6))+"px";
    host.style.top=Math.max(6,Math.min(y,innerHeight-host.offsetHeight-(innerWidth<=940?74:6)))+"px";
  }
  grip.onpointerdown=e=>{
    if (floatingWindow) return;
    const rect=host.getBoundingClientRect();
    drag=[e.clientX-rect.left,e.clientY-rect.top];grip.setPointerCapture(e.pointerId);
  };
  grip.onpointermove=e=>{if(drag && !floatingWindow)move(e.clientX-drag[0],e.clientY-drag[1])};
  grip.onlostpointercapture=()=>drag=null;
  window.addEventListener("resize", () => {
    if (!floatingWindow) host.removeAttribute("style");
  });
})();
