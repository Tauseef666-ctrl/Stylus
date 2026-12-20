(() => {
  const root = document.documentElement;
  const picks = [...document.querySelectorAll("[data-ink-pick]")];
  const groups = [...document.querySelectorAll(".ink-bar, .swatch-grid")];
  const labels = [...document.querySelectorAll("[data-ink-label]")];
  const meta = document.getElementById("meta-theme-color");
  const themes = new Map();

  document.querySelectorAll(".swatch-grid .swatch").forEach((el) => {
    themes.set(el.dataset.inkPick, {
      name: el.querySelector(".swatch-name").textContent.trim(),
      hex: el.style.getPropertyValue("--chip").trim(),
    });
  });

  const select = (key, persist = true) => {
    const theme = themes.get(key);
    if (!theme) return;
    root.dataset.ink = key;
    picks.forEach((el) => {
      const on = el.dataset.inkPick === key;
      el.setAttribute("aria-pressed", String(on));
      if (el.closest(".ink-bar, .swatch-grid")) el.tabIndex = on ? 0 : -1;
    });
    labels.forEach((el) => {
      el.textContent = theme.name;
    });
    if (meta) meta.content = theme.hex;
    if (persist) {
      try {
        localStorage.setItem("stylus-site-ink", key);
      } catch {}
    }
  };

  groups.forEach((group) => {
    const buttons = [...group.querySelectorAll("[data-ink-pick]")];
    group.addEventListener("click", (event) => {
      const button = event.target.closest("[data-ink-pick]");
      if (button) select(button.dataset.inkPick);
    });
    group.addEventListener("keydown", (event) => {
      const step = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[event.key];
      const isEdge = event.key === "Home" || event.key === "End";
      if (!step && !isEdge) return;
      const index = buttons.indexOf(document.activeElement);
      if (index < 0) return;
      event.preventDefault();
      const next =
        event.key === "Home"
          ? 0
          : event.key === "End"
            ? buttons.length - 1
            : (index + step + buttons.length) % buttons.length;
      buttons[next].focus();
      select(buttons[next].dataset.inkPick);
    });
  });

  let saved = null;
  try {
    saved = localStorage.getItem("stylus-site-ink");
  } catch {}
  select(saved && themes.has(saved) ? saved : root.dataset.ink || "spotify", false);
})();
