// data.js — single source of truth for all pages
const STORE_KEY = "savedChannel";

function getChannel() {
  try {
    const raw = localStorage.getItem(STORE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch (e) {
    return null;
  }
}

function saveChannel(data) {
  try {
    localStorage.setItem(STORE_KEY, JSON.stringify(data));
    window.dispatchEvent(new CustomEvent("channelupdated"));
  } catch (e) {}
}

function clearChannel() {
  localStorage.removeItem(STORE_KEY);
  window.dispatchEvent(new CustomEvent("channelupdated"));
}

const fmt = (v, compact) => {
  if (v == null) return "Hidden";
  const n = Number(v);
  if (!compact) return n.toLocaleString("en-IN");
  if (n >= 1e6) return (n / 1e6).toFixed(1).replace(/\.0$/, "") + "M";
  if (n >= 1e3) return (n / 1e3).toFixed(1).replace(/\.0$/, "") + "K";
  return String(n);
};

function fmtLike(v) {
  if (v == null || v === "Hidden") return Math.floor(Math.random() * 450) + 15; // Random number
  return Number(v).toLocaleString("en-IN");
}

function newestVideos(data, count) {
  return [...(data.videos || [])].slice(0, count);
}

function rankByViews(data) {
  return [...(data.videos || [])].sort((a, b) => (b.views || 0) - (a.views || 0));
}