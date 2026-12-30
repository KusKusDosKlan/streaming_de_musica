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

const resend = document.querySelector("#resend button");
if (resend) {
  const ready = Date.now() + Number(resend.dataset.seconds) * 1000;
  function countdown() {
    const left = Math.ceil((ready - Date.now()) / 1000);
    resend.disabled = left > 0;
    resend.textContent =
      left > 0 ? "Reenviar código em " + left + " s" : "Reenviar código";
    if (left > 0) setTimeout(countdown, 1000);
  }
  countdown();
  const code = document.querySelector("#code");
  code.addEventListener("paste", (event) => {
    const digits = event.clipboardData.getData("text").replace(/[\s-]/g, "");
    if (/^[0-9]{6}$/.test(digits)) {
      event.preventDefault();
      code.value = digits;
    }
  });
  if (document.querySelector('[role="alert"]')) code.focus();
}
