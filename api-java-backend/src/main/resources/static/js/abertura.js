// O navegador prepara a abertura assim que termina de ler o conteúdo da página.
(() => {
  const intro = document.getElementById("intro");
  const replay = document.getElementById("replay");
  const gate = document.querySelector("main");
  const reduce = window.matchMedia("(prefers-reduced-motion: reduce)");
  const key = "disco:abertura:5";
  // A navegação usa GET. Apenas o caminho de destino fica salvo nesta aba.
  const turn = "disco:troca";
  try {
    const target = sessionStorage.getItem(turn);
    sessionStorage.removeItem(turn);
    if (target === location.pathname && !location.search) {
      gate.classList.add("turning");
    }
    if (gate.querySelector(".switch")) {
      gate.querySelector(".flip").addEventListener("click", (event) => {
        if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey)
          return;
        try {
          sessionStorage.setItem(turn, event.currentTarget.pathname);
        } catch {
          // Se não houver espaço na aba, prossiga sem salvar a transição.
        }
      });
    }
  } catch {
    // Se o navegador bloquear o armazenamento, abra a página sem a animação.
  }

  let timeout;
  let previous;

  function dismiss() {
    if (intro.hidden) return;
    clearTimeout(timeout);
    intro.hidden = true;
    gate.inert = false;
    document.body.classList.remove("opening");
    if (previous === replay) replay.focus({ preventScroll: true });
  }

  function open() {
    if (reduce.matches || !intro.hidden) return;
    previous = document.activeElement;
    intro.hidden = false;
    gate.inert = true;
    document.body.classList.add("opening");
    intro.focus({ preventScroll: true });
    timeout = setTimeout(dismiss, 3000);
  }

  intro.addEventListener("click", dismiss);
  intro.addEventListener("animationend", (event) => {
    if (event.animationName === "intro-fade") dismiss();
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") dismiss();
  });
  window.addEventListener("pagehide", dismiss);
  replay.addEventListener("click", open);
  function motionPreference() {
    replay.hidden = reduce.matches;
    if (reduce.matches) dismiss();
  }
  reduce.addEventListener("change", motionPreference);
  motionPreference();
  if (location.pathname === "/login" && !location.search && !reduce.matches) {
    try {
      if (!sessionStorage.getItem(key)) {
        sessionStorage.setItem(key, "seen");
        open();
      }
    } catch {
      // Mesmo sem salvar a preferência, ainda é possível rever a abertura.
    }
  }
})();
