// Carregado ao fim da página para preparar a primeira cena antes da pintura.
(() => {
  const intro = document.getElementById("intro");
  const replay = document.getElementById("replay");
  const gate = document.querySelector("main");
  const reduce = window.matchMedia("(prefers-reduced-motion: reduce)");
  const key = "disco:abertura:3";
  // A troca é um GET normal. Só guardamos o caminho da próxima tela na aba.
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
          // A aba pode ter atingido o limite de armazenamento.
        }
      });
    }
  } catch {
    // Com armazenamento desativado, a navegação continua sem o efeito.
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
    timeout = setTimeout(dismiss, 3100);
  }

  intro.addEventListener("click", dismiss);
  intro.addEventListener("animationend", (event) => {
    if (event.animationName === "open-sleeve") dismiss();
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
      // O botão de reprodução permanece disponível sem armazenamento.
    }
  }
})();
