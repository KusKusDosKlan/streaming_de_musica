// Converte os pixels da própria capa em um tema. Não depende do catálogo.
const CoverTheme = (() => {
  const linear = (x) =>
    x <= 0.04045 ? x / 12.92 : ((x + 0.055) / 1.055) ** 2.4;
  const gamma = (x) =>
    x <= 0.0031308 ? 12.92 * x : 1.055 * x ** (1 / 2.4) - 0.055;
  const bound = (x) => Math.max(0, Math.min(1, x));
  function lab(rgb) {
    const [r, g, b] = rgb.map((x) => linear(x / 255));
    const l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
    const m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
    const s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
    return [
      0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s,
      1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s,
      0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s,
    ];
  }
  // Reduz o croma se necessário para manter o matiz na gama sRGB.
  function hex([L, a, b]) {
    let rgb;
    for (let k = 0; k < 40; k++) {
      let l = (L + 0.3963377774 * a + 0.2158037573 * b) ** 3,
        m = (L - 0.1055613458 * a - 0.0638541728 * b) ** 3,
        s = (L - 0.0894841775 * a - 1.291485548 * b) ** 3;
      rgb = [
        4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
        -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
        -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s,
      ];
      if (rgb.every((x) => x >= -0.000001 && x < 1.000001)) break;
      a *= 0.9;
      b *= 0.9;
    }
    return (
      "#" +
      rgb
        .map((x) =>
          Math.round(gamma(bound(x)) * 255)
            .toString(16)
            .padStart(2, "0"),
        )
        .join("")
    );
  }
  const dist = (p, q) =>
    (p[0] - q[0]) ** 2 + (p[1] - q[1]) ** 2 + (p[2] - q[2]) ** 2;
  const chroma = (p) => Math.hypot(p[1], p[2]);
  function extract(bytes) {
    const cells = new Map();
    let count = 0,
      sum = 0;
    for (let i = 0; i < bytes.length; i += 4) {
      const w = bytes[i + 3] / 255;
      if (!w) continue;
      const key =
        (bytes[i] >> 3) * 1024 + (bytes[i + 1] >> 3) * 32 + (bytes[i + 2] >> 3);
      if (!cells.has(key)) cells.set(key, { rgb: [0, 0, 0], w: 0 });
      const cell = cells.get(key);
      for (let j = 0; j < 3; j++) cell.rgb[j] += bytes[i + j] * w;
      cell.w += w;
      count += w;
    }
    if (!count) return null;
    const pts = Array.from(cells.values(), (c) => ({
      p: lab(c.rgb.map((v) => v / c.w)),
      w: c.w / count,
    })).sort((a, b) => b.w - a.w);
    for (const t of pts) sum += t.w * t.p[0];
    // Agrupamento perceptual com inicialização determinística. Cores opostas não se anulam.
    let seeds = [pts[0].p];
    while (seeds.length < 7) {
      let best = 0,
        pick;
      for (const t of pts) {
        const d = Math.min(...seeds.map((x) => dist(x, t.p)));
        if (d < 0.0014) continue;
        const score = d * Math.sqrt(t.w);
        if (score > best) {
          best = score;
          pick = t.p;
        }
      }
      if (!pick) break;
      seeds.push(pick);
    }
    let groups;
    for (let step = 0; step < 6; step++) {
      groups = seeds.map(() => ({ p: [0, 0, 0], w: 0 }));
      for (const t of pts) {
        let n = 0,
          d = Infinity;
        for (let i = 0; i < seeds.length; i++) {
          const v = dist(seeds[i], t.p);
          if (v < d) {
            d = v;
            n = i;
          }
        }
        const g = groups[n];
        g.w += t.w;
        for (let j = 0; j < 3; j++) g.p[j] += t.p[j] * t.w;
      }
      groups = groups.filter((g) => g.w > 0);
      seeds = groups.map((g) => (g.p = g.p.map((k) => k / g.w)));
    }
    const score = (g) =>
      Math.sqrt(g.w) *
      (0.028 + chroma(g.p)) *
      (0.72 + 0.28 * Math.sin(Math.PI * g.p[0]));
    groups.sort((a, b) => score(b) - score(a));
    let primary = groups[0].p;
    const alt = (g) =>
      Math.hypot(primary[1] - g.p[1], primary[2] - g.p[2]) * score(g);
    const other = groups
      .slice(1)
      .filter((g) => g.w > 0.018 && chroma(g.p) > 0.018)
      .sort((a, b) => alt(b) - alt(a))[0];
    return { primary, secondary: other?.p || primary, lightness: sum };
  }
  function theme(data) {
    const {
      primary: p,
      secondary: q,
      lightness: y,
    } = data || {
      primary: [0.5, 0, 0],
      secondary: [0.5, 0, 0],
      lightness: 0.5,
    };
    function tone(x, L, c) {
      const k = chroma(x);
      const scale = k < 0.0005 ? 0 : Math.min(1.5, c / k);
      return hex([L, x[1] * scale, x[2] * scale]);
    }
    const base = (L, c) => tone(p, L, c),
      other = (L, c) => tone(q, L, c);
    return {
      source: hex(p),
      companion: hex(q),
      ink: base(0.115 + 0.11 * y, 0.052),
      tint: base(0.365 + 0.07 * y, 0.14),
      accent: base(0.797 + 0.095 * y, 0.135),
      light: base(0.94 + 0.035 * y, 0.045),
      mid: base(0.62 + 0.105 * y, 0.17),
      dark: base(0.33 + 0.09 * y, 0.125),
      second: other(0.58 + 0.09 * y, 0.172),
      bezel: base(0.81 + 0.11 * y, 0.043),
      face: base(0.918 + 0.065 * y, 0.024),
      rim: base(0.6 + 0.15 * y, 0.035),
      low: base(0.36 + 0.105 * y, 0.035),
      glow: other(0.36 + 0.05 * y, 0.102),
      tone: base(0.285 + 0.055 * y, 0.092),
      veil: (0.26 + 0.3 * y).toFixed(3),
    };
  }
  function read(img) {
    const canvas = document.createElement("canvas");
    canvas.width = canvas.height = 80;
    const c = canvas.getContext("2d", { willReadFrequently: true });
    c.imageSmoothingQuality = "high";
    c.drawImage(img, 0, 0, 80, 80);
    return extract(c.getImageData(0, 0, 80, 80).data);
  }
  return { read, theme, extract };
})();

(() => {
  const style = document.documentElement.style;
  let request = 0;
  const cache = new Map();
  const picker = document.querySelector("#trocar-capa");

  function apply(data, url) {
    for (const [name, value] of Object.entries(CoverTheme.theme(data))) {
      style.setProperty("--lp-" + name, value);
    }
    const bg = document.querySelector("#fundo-capa");
    if (url) bg.src = url;
    else bg.removeAttribute("src");
    bg.hidden = !url;
  }

  async function update() {
    const ticket = ++request;
    const src = current?.art;
    picker.disabled = !current;
    if (!src || src === mark) return apply(null, null);
    if (cache.has(src)) return apply(cache.get(src), src);
    const img = new Image();
    if (
      new URL(src, location.href).protocol === "https:" &&
      new URL(src, location.href).origin !== location.origin
    )
      img.crossOrigin = "anonymous";
    img.referrerPolicy = "no-referrer";
    let timer;
    try {
      img.src = src;
      await Promise.race([
        img.decode(),
        new Promise((_, reject) => {
          timer = setTimeout(
            () => reject(new Error("Tempo de leitura excedido")),
            6000,
          );
        }),
      ]);
      // Uma capa que demorou a carregar não pode alterar a faixa seguinte.
      if (ticket !== request) return;
      const colors = CoverTheme.read(img);
      if (colors) {
        if (cache.size >= 40) cache.delete(cache.keys().next().value);
        cache.set(src, colors);
      }
      apply(colors, colors ? src : null);
    } catch {
      if (ticket === request) apply(null, null);
    } finally {
      clearTimeout(timer);
    }
  }
  for (const img of document.querySelectorAll("#label, #current img"))
    img.addEventListener("error", () => {
      if (img.getAttribute("src") !== mark) img.src = mark;
    });

  let temp;
  picker.addEventListener("change", async () => {
    const file = picker.files[0],
      owner = current;
    picker.value = "";
    if (!owner || !file) return;
    if (
      file.size > 16 * 1024 * 1024 ||
      !/^image\/(jpeg|webp|avif|png)$/.test(file.type)
    ) {
      return toast("Escolha uma capa JPG, PNG, WebP ou AVIF de até 16 MB.");
    }
    const url = URL.createObjectURL(file),
      img = new Image();
    img.src = url;
    try {
      await img.decode();
    } catch {
      URL.revokeObjectURL(url);
      return toast("Não foi possível abrir esta imagem.");
    }
    if (current !== owner) return URL.revokeObjectURL(url);
    if (temp) URL.revokeObjectURL(temp);
    temp = url;
    current = { ...owner, art: url };
    $("#current img").src = $("#label").src = url;
    update();
    document.dispatchEvent(new Event("player:cover"));
  });
  document.addEventListener("player:track", () => {
    if (temp) {
      URL.revokeObjectURL(temp);
      temp = null;
    }
    update();
  });
  update();
})();
