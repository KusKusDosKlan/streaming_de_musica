const intro = document.querySelector("#intro");
const reveal = document.querySelector("#reveal");
if (reveal) {
  reveal.hidden = false;
  const field = document.querySelector("#password");
  reveal.addEventListener("click", () => {
    const show = field.type === "password";
    field.type = show ? "text" : "password";
    reveal.classList.toggle("shown", show);
    reveal.setAttribute("aria-label", show ? "Ocultar senha" : "Mostrar senha");
  });
  if (field.autocomplete === "new-password") {
    field.addEventListener("input", () => {
      const bytes = new TextEncoder().encode(field.value).length;
      field.setCustomValidity(
        bytes > 72
          ? "A senha ultrapassa 72 bytes. Use menos caracteres especiais."
          : "",
      );
    });
  }
}
const handle = document.querySelector('[name="handle"]');
handle?.addEventListener("input", () => {
  handle.setCustomValidity(
    handle.validity.patternMismatch
      ? document.querySelector("#handle-help").textContent
      : "",
  );
});
function dismiss() {
  intro.hidden = true;
  document.querySelector("main").inert = false;
}
if (
  location.pathname === "/login" &&
  !location.search &&
  !matchMedia("(prefers-reduced-motion: reduce)").matches
) {
  try {
    if (!sessionStorage.getItem("vinil-intro")) {
      sessionStorage.setItem("vinil-intro", "1");
      intro.hidden = false;
      document.querySelector("main").inert = true;
      intro.addEventListener("click", dismiss);
      document.addEventListener("keydown", (e) => {
        if (e.key === "Escape") dismiss();
      });
      setTimeout(dismiss, 2300);
    }
  } catch {
    dismiss();
  }
}
