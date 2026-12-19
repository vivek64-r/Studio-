const root = document.documentElement;
const apply = t => root.dataset.theme = t;
try { const t = localStorage.getItem("theme"); if (t) apply(t); } catch (e) {}
document.addEventListener("click", e => {
  if (!e.target.closest('img[alt="AI"]')) return;
  const dark = root.dataset.theme ? root.dataset.theme === "dark" : matchMedia("(prefers-color-scheme: dark)").matches;
  const next = dark ? "light" : "dark";
  apply(next);
  try { localStorage.setItem("theme", next); } catch (e) {}
});
