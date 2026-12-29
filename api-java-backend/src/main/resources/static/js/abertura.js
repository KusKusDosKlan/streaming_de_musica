// Carregado ao fim da página para preparar a primeira cena antes da pintura.
(() => {
  const intro = document.getElementById("intro");
  const replay = document.getElementById("replay");
  const gate = document.querySelector("main");
  const reduce = window.matchMedia("(prefers-reduced-motion: reduce)");
  const key = "disco:abertura:4";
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

  const canvas = intro.querySelector(".waves");
  let frame;

  // As fileiras de pontos se afastam do horizonte como sulcos de um disco.
  // A mesma linha do tempo do CSS sincroniza a luz, o giro e a abertura.
  function animateWaves() {
    const ctx = canvas.getContext("2d");
    const swell = canvas.getAnimations?.()[0];
    if (!ctx || !swell) return;
    let width, height, glow;
    function draw() {
      const progress = swell.effect.getComputedTiming().progress;
      if (progress === null || progress >= 0.78) return;
      if (width !== canvas.clientWidth || height !== canvas.clientHeight) {
        width = canvas.clientWidth;
        height = canvas.clientHeight;
        const ratio = Math.min(devicePixelRatio, 2, 2048 / width);
        canvas.width = Math.round(width * ratio);
        canvas.height = Math.round(height * ratio);
        ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
        glow = ctx.createRadialGradient(0, 0, 0, 0, 0, 1);
        glow.addColorStop(0, "#ffdfa1");
        glow.addColorStop(0.12, "#ff874caa");
        glow.addColorStop(0.52, "#e5313d3d");
        glow.addColorStop(1, "#9c0e3000");
      }
      ctx.clearRect(0, 0, width, height);
      const phase = progress * Math.PI * 2;
      const horizon = height * (0.605 + 0.018 * Math.sin(phase));
      ctx.save();
      ctx.translate(width / 2, horizon);
      ctx.scale(width * 0.45, height * 0.17);
      ctx.fillStyle = glow;
      ctx.fillRect(-1, -1, 2, 2);
      ctx.restore();

      const columns = Math.min(180, Math.ceil(width / 7));
      const amplitude = Math.min(height, width * 0.92);
      const rows = 42;
      for (let row = 0; row < rows; row++) {
        const depth = row / rows;
        const step = (width / columns) * (0.68 + depth);
        const radius = 0.85 + depth * 1.1;
        ctx.fillStyle =
          depth < 0.15 ? "#ffe4ad" : depth < 0.44 ? "#ffa36a" : "#e74c61";
        ctx.beginPath();
        for (
          let i = -Math.ceil(width / (2 * step));
          i * step <= width / 2;
          i++
        ) {
          const x = i * step;
          const u = x / width;
          const wave = Math.sin(10 * u + 6 * depth - phase) * Math.sin(5 * u);
          const y =
            horizon +
            height * 0.61 * depth * depth +
            amplitude * (0.7 * u * u + 0.085 * wave);
          ctx.moveTo(width / 2 + x + radius, y);
          ctx.arc(width / 2 + x, y, radius, 0, Math.PI * 2);
        }
        ctx.globalAlpha =
          (0.95 - depth) ** 2 *
          (0.68 + 0.32 * Math.cos(22 * depth - 2 * phase));
        ctx.fill();
      }
      ctx.globalAlpha = 1;
      frame = requestAnimationFrame(draw);
    }
    frame = requestAnimationFrame(draw);
  }

  let timeout;
  let previous;

  function dismiss() {
    if (intro.hidden) return;
    clearTimeout(timeout);
    cancelAnimationFrame(frame);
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
    timeout = setTimeout(dismiss, 3800);
    animateWaves();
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
