const intro = document.querySelector("#intro");
const reveal = document.querySelector("#reveal");
reveal?.addEventListener("click", () => {
  const field = document.querySelector("#password");
  field.type = field.type === "password" ? "text" : "password";
  reveal.textContent = field.type === "password" ? "Mostrar" : "Ocultar";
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
