import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { Resvg } from '@resvg/resvg-js';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT_DIR = path.resolve(__dirname, '..');
const ASSETS_DIR = path.join(ROOT_DIR, 'public', 'assets', 'aistudio');
const FONTS_DIR = path.join(ROOT_DIR, 'app', 'src', 'main', 'res', 'font');

export const SUPPORTED_PAGES = ['dashboard', 'analytics', 'content', 'community', 'earn'];
export const SUPPORTED_THEMES = ['light', 'dark'];
export const SUPPORTED_FORMATS = ['png', 'svg', 'json'];

const SAFE_IMAGE_HOSTS = [
  '.ytimg.com',
  '.ggpht.com',
  '.googleusercontent.com',
];
const EXACT_SAFE_IMAGE_HOSTS = new Set([
  'i.ytimg.com',
  'yt3.ggpht.com',
  'yt3.googleusercontent.com',
]);

const CACHE_TTL_MS = 5 * 60 * 1000;
const MAX_CACHE_ENTRIES = 50;
const MAX_IMAGE_BYTES = 2 * 1024 * 1024;
const IMAGE_FETCH_TIMEOUT_MS = 5000;

const channelCache = new Map();
const screenshotCache = new Map();

function readEnvFileVar(name) {
  const envPath = path.join(ROOT_DIR, '.env');
  if (!fs.existsSync(envPath)) return '';
  try {
    const content = fs.readFileSync(envPath, 'utf8');
    const regex = new RegExp(`^${name}=(.*)$`, 'm');
    const match = content.match(regex);
    if (!match) return '';
    return match[1].trim().replace(/^["']|["']$/g, '');
  } catch {
    return '';
  }
}

export function getEnvValue(name) {
  const fromEnv = (process.env[name] || '').trim();
  if (fromEnv) return fromEnv;
  return readEnvFileVar(name);
}

export function getYouTubeApiKey() {
  const key = getEnvValue('YOUTUBE_API_KEY');
  if (!key || key === 'MY_YOUTUBE_API_KEY') return '';
  return key;
}

export function getConnectApiKey() {
  return getEnvValue('STUDIO_CONNECT_API_KEY');
}

export function getAllowedOrigins() {
  const raw = getEnvValue('ALLOWED_ORIGINS');
  if (!raw) return [];
  return raw
    .split(',')
    .map((s) => s.trim().replace(/\/+$/, ''))
    .filter((s) => {
      try {
        const u = new URL(s);
        return u.protocol === 'https:' || u.protocol === 'http:';
      } catch {
        return false;
      }
    });
}

function getRequestHost(req) {
  const fwdHost = req.headers['x-forwarded-host'];
  if (typeof fwdHost === 'string' && fwdHost.trim()) {
    return fwdHost.split(',')[0].trim().toLowerCase();
  }
  return String(req.headers.host || '').trim().toLowerCase();
}

export function isSameOriginRequest(req) {
  const origin = req.headers.origin;
  const reqHost = getRequestHost(req);
  if (origin && typeof origin === 'string') {
    try {
      const originHost = new URL(origin).host.toLowerCase();
      return Boolean(reqHost && originHost === reqHost);
    } catch {
      return false;
    }
  }
  return req.headers['sec-fetch-site'] === 'same-origin';
}

export function isAllowedExternalOrigin(origin) {
  if (!origin || typeof origin !== 'string') return false;
  const normalized = origin.trim().replace(/\/+$/, '');
  const allowed = getAllowedOrigins();
  return allowed.includes(normalized);
}

export function getCorsHeaders(req) {
  const origin = req.headers.origin;
  const headers = {
    Vary: 'Origin',
  };
  if (origin && (isSameOriginRequest(req) || isAllowedExternalOrigin(origin))) {
    headers['Access-Control-Allow-Origin'] = origin;
    headers['Access-Control-Allow-Methods'] = 'GET, POST, OPTIONS';
    headers['Access-Control-Allow-Headers'] = 'Content-Type, Authorization, X-Studio-Key, X-Requested-With';
    headers['Access-Control-Max-Age'] = '600';
  }
  return headers;
}

function timingSafeCompare(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string') return false;
  const bufA = Buffer.from(a, 'utf8');
  const bufB = Buffer.from(b, 'utf8');
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

export function verifyConnectAuth(req) {
  // Same-origin calls from our own UI (/connect.html and embedded studio pages) are allowed directly.
  if (isSameOriginRequest(req)) {
    return { ok: true, mode: 'same-origin' };
  }

  const configuredKey = getConnectApiKey();
  if (!configuredKey) {
    return {
      ok: false,
      status: 401,
      error:
        'External access requires STUDIO_CONNECT_API_KEY. Set STUDIO_CONNECT_API_KEY and ALLOWED_ORIGINS in AI Studio Settings → Secrets.',
    };
  }

  const authHeader = String(req.headers.authorization || '');
  const bearerMatch = authHeader.match(/^Bearer\s+(.+)$/i);
  const providedKey = bearerMatch
    ? bearerMatch[1].trim()
    : String(req.headers['x-studio-key'] || '').trim();

  if (!providedKey || !timingSafeCompare(providedKey, configuredKey)) {
    return {
      ok: false,
      status: 401,
      error: 'Unauthorized: valid Authorization Bearer token or X-Studio-Key header required.',
    };
  }

  return { ok: true, mode: 'api-key' };
}

function setBoundedCache(map, key, value) {
  if (map.has(key)) map.delete(key);
  while (map.size >= MAX_CACHE_ENTRIES) {
    const oldestKey = map.keys().next().value;
    map.delete(oldestKey);
  }
  map.set(key, { value, expiresAt: Date.now() + CACHE_TTL_MS });
}

function getBoundedCache(map, key) {
  const entry = map.get(key);
  if (!entry) return null;
  if (Date.now() > entry.expiresAt) {
    map.delete(key);
    return null;
  }
  return entry.value;
}

function parseIsoDurationSeconds(duration) {
  if (!duration || typeof duration !== 'string') return 0;
  const m = duration.match(/PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?/);
  if (!m) return 0;
  return (Number(m[1]) || 0) * 3600 + (Number(m[2]) || 0) * 60 + (Number(m[3]) || 0);
}

async function fetchYouTubeJson(endpoint, params, apiKey) {
  const url = new URL(`https://www.googleapis.com/youtube/v3/${endpoint}`);
  for (const [k, v] of Object.entries(params)) {
    if (v !== undefined && v !== null && v !== '') {
      url.searchParams.set(k, String(v));
    }
  }
  url.searchParams.set('key', apiKey);
  const res = await fetch(url.toString(), { signal: AbortSignal.timeout(10000) });
  const data = await res.json();
  if (!res.ok) {
    throw new Error(data?.error?.message || `YouTube API error (HTTP ${res.status})`);
  }
  return data;
}

export async function fetchYouTubeChannelData(rawQuery) {
  const query = String(rawQuery || '').trim();
  if (!query) {
    const err = new Error('Channel name, @handle, or URL is required.');
    err.statusCode = 400;
    throw err;
  }
  if (query.length > 200) {
    const err = new Error('Channel query is too long (max 200 characters).');
    err.statusCode = 400;
    throw err;
  }

  const cacheKey = query.toLowerCase();
  const cached = getBoundedCache(channelCache, cacheKey);
  if (cached) return cached;

  const apiKey = getYouTubeApiKey();
  if (!apiKey) {
    const err = new Error(
      'YOUTUBE_API_KEY is not configured. Add it in AI Studio Settings → Secrets to fetch live YouTube channels.'
    );
    err.statusCode = 400;
    throw err;
  }

  const idMatch = query.match(/UC[\w-]{22}/);
  const handleMatch = query.match(/@[^/?\s]+/);
  let channelParams;
  if (idMatch) {
    channelParams = { id: idMatch[0] };
  } else if (handleMatch) {
    channelParams = { forHandle: handleMatch[0] };
  } else {
    const searchRes = await fetchYouTubeJson(
      'search',
      { part: 'snippet', type: 'channel', q: query, maxResults: 1 },
      apiKey
    );
    const foundId = searchRes?.items?.[0]?.id?.channelId;
    if (!foundId) {
      const err = new Error('Channel not found');
      err.statusCode = 404;
      throw err;
    }
    channelParams = { id: foundId };
  }

  const chRes = await fetchYouTubeJson(
    'channels',
    { part: 'snippet,statistics,contentDetails', ...channelParams },
    apiKey
  );
  const ch = chRes?.items?.[0];
  if (!ch) {
    const err = new Error('Channel not found');
    err.statusCode = 404;
    throw err;
  }

  const uploadsId = ch?.contentDetails?.relatedPlaylists?.uploads;
  const videoIds = [];
  if (uploadsId) {
    const pl = await fetchYouTubeJson(
      'playlistItems',
      { part: 'contentDetails', playlistId: uploadsId, maxResults: 50 },
      apiKey
    );
    for (const item of pl?.items || []) {
      const vid = item?.contentDetails?.videoId;
      if (vid) videoIds.push(vid);
    }
  }

  const videos = [];
  if (videoIds.length > 0) {
    const vRes = await fetchYouTubeJson(
      'videos',
      { part: 'snippet,statistics,contentDetails', id: videoIds.slice(0, 50).join(',') },
      apiKey
    );
    for (const v of vRes?.items || []) {
      videos.push({
        id: v.id,
        title: v?.snippet?.title || 'Untitled video',
        thumb:
          v?.snippet?.thumbnails?.medium?.url ||
          v?.snippet?.thumbnails?.high?.url ||
          v?.snippet?.thumbnails?.default?.url ||
          '',
        date: v?.snippet?.publishedAt || '',
        secs: parseIsoDurationSeconds(v?.contentDetails?.duration),
        views: Number(v?.statistics?.viewCount) || 0,
        likes: v?.statistics?.likeCount != null ? Number(v.statistics.likeCount) : null,
        comments: v?.statistics?.commentCount != null ? Number(v.statistics.commentCount) : 0,
      });
    }
  }

  const stats = ch.statistics || {};
  const result = {
    id: ch.id,
    title: ch?.snippet?.title || 'YouTube Channel',
    customUrl: ch?.snippet?.customUrl || '',
    thumb:
      ch?.snippet?.thumbnails?.medium?.url ||
      ch?.snippet?.thumbnails?.high?.url ||
      ch?.snippet?.thumbnails?.default?.url ||
      '',
    hidden: Boolean(stats.hiddenSubscriberCount),
    subs: stats.subscriberCount != null ? Number(stats.subscriberCount) : null,
    views: Number(stats.viewCount) || videos.reduce((acc, v) => acc + v.views, 0),
    videoCount: Number(stats.videoCount) || videos.length,
    videos,
    fetchedAt: new Date().toISOString(),
  };

  setBoundedCache(channelCache, cacheKey, result);
  return result;
}

export function isAllowedImageUrl(rawUrl) {
  if (!rawUrl || typeof rawUrl !== 'string') return false;
  try {
    const parsed = new URL(rawUrl);
    if (parsed.protocol !== 'https:') return false;
    const host = parsed.hostname.toLowerCase();
    if (EXACT_SAFE_IMAGE_HOSTS.has(host)) return true;
    return SAFE_IMAGE_HOSTS.some((suffix) => host.endsWith(suffix));
  } catch {
    return false;
  }
}

export async function fetchSafeImageBuffer(rawUrl) {
  if (!isAllowedImageUrl(rawUrl)) return null;
  try {
    const res = await fetch(rawUrl, {
      redirect: 'manual',
      signal: AbortSignal.timeout(IMAGE_FETCH_TIMEOUT_MS),
    });
    if (res.status < 200 || res.status >= 300) return null;
    const ct = (res.headers.get('content-type') || '').split(';')[0].trim().toLowerCase();
    if (!ct.startsWith('image/')) return null;
    const contentLength = Number(res.headers.get('content-length') || 0);
    if (contentLength > MAX_IMAGE_BYTES) return null;
    const buf = Buffer.from(await res.arrayBuffer());
    if (buf.length === 0 || buf.length > MAX_IMAGE_BYTES) return null;
    return { contentType: ct, buffer: buf };
  } catch {
    return null;
  }
}

async function fetchSafeImageDataUri(rawUrl) {
  const img = await fetchSafeImageBuffer(rawUrl);
  if (!img) return null;
  return `data:${img.contentType};base64,${img.buffer.toString('base64')}`;
}

let cachedLocalAssets = null;
function getLocalAssetDataUris() {
  if (cachedLocalAssets) return cachedLocalAssets;
  const readPng = (filename) => {
    const filePath = path.join(ASSETS_DIR, filename);
    if (!fs.existsSync(filePath)) return '';
    return `data:image/png;base64,${fs.readFileSync(filePath).toString('base64')}`;
  };
  cachedLocalAssets = {
    logo: readPng('logo_c8b911fc.png'),
    ai: readPng('ai_90f3ce64.png'),
  };
  return cachedLocalAssets;
}

let cachedFontFiles = null;
function getFontFiles() {
  if (cachedFontFiles) return cachedFontFiles;
  const candidates = ['inter.ttf', 'oswald.ttf']
    .map((f) => path.join(FONTS_DIR, f))
    .filter((p) => fs.existsSync(p));
  cachedFontFiles = candidates;
  return cachedFontFiles;
}

function escapeXml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function truncateText(str, maxLen) {
  const s = String(str ?? '').replace(/\s+/g, ' ').trim();
  if (s.length <= maxLen) return s;
  return s.slice(0, Math.max(1, maxLen - 1)).trimEnd() + '…';
}

function formatNum(value, compact = false) {
  if (value == null || Number.isNaN(Number(value))) return 'Hidden';
  const n = Number(value);
  if (!compact) return n.toLocaleString('en-IN');
  if (n >= 1e9) return (n / 1e9).toFixed(1).replace(/\.0$/, '') + 'B';
  if (n >= 1e6) return (n / 1e6).toFixed(1).replace(/\.0$/, '') + 'M';
  if (n >= 1e3) return (n / 1e3).toFixed(1).replace(/\.0$/, '') + 'K';
  return String(Math.round(n));
}

function formatDuration(secs) {
  const total = Math.max(0, Math.floor(Number(secs) || 0));
  const h = Math.floor(total / 3600);
  const m = Math.floor((total % 3600) / 60);
  const s = total % 60;
  if (h > 0) return `${h}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
  return `${m}:${String(s).padStart(2, '0')}`;
}

function formatTimeAgo(dateStr) {
  if (!dateStr) return 'Recent';
  const d = new Date(dateStr);
  if (Number.isNaN(d.getTime())) return 'Recent';
  const diffMs = Math.max(0, Date.now() - d.getTime());
  const hours = Math.floor(diffMs / 3600000);
  const days = Math.floor(hours / 24);
  if (days >= 7) return `${Math.floor(days / 7)} weeks ago`;
  if (days > 0) return `First ${days} days ${hours % 24} hours`;
  if (hours > 0) return `First ${hours} hours`;
  return 'Just now';
}

function paletteForTheme(theme) {
  if (theme === 'dark') {
    return {
      bg: '#0f0f0f',
      card: '#1a1a1a',
      chipBg: '#272727',
      text: '#ffffff',
      muted: '#aaaaaa',
      border: '#2e2e2e',
      green: '#2ba640',
      greenSolid: '#107516',
      teal: '#12c4a4',
      sky: '#00a2e8',
      purple: '#9b6ad6',
      navBorder: '#2a2a2a',
    };
  }
  return {
    bg: '#ffffff',
    card: '#ffffff',
    chipBg: '#f2f2f2',
    text: '#0f0f0f',
    muted: '#606060',
    border: '#e5e5e5',
    green: '#2ba640',
    greenSolid: '#107516',
    teal: '#12c4a4',
    sky: '#00a2e8',
    purple: '#7e22ce',
    navBorder: '#e5e5e5',
  };
}

function renderStatusBadge(x, y, state) {
  if (state === 'up') {
    return `<g transform="translate(${x},${y})">
      <circle cx="8" cy="8" r="8" fill="#107516"/>
      <path d="M8 12V4.5M5 7.5L8 4.5l3 3" fill="none" stroke="#fff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>
    </g>`;
  }
  if (state === 'check') {
    return `<g transform="translate(${x},${y})">
      <circle cx="8" cy="8" r="7" fill="none" stroke="#107516" stroke-width="1.8"/>
      <path d="M4.8 8.2L7 10.4l4.4-4.4" fill="none" stroke="#107516" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>
    </g>`;
  }
  return `<g transform="translate(${x},${y})">
    <circle cx="8" cy="8" r="8" fill="#777777"/>
    <path d="M8 4.5V12M5 9l3 3 3-3" fill="none" stroke="#fff" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>
  </g>`;
}

function renderHeaderSvg(p, avatarUri, localAssets) {
  const logoTag = localAssets.logo
    ? `<image href="${localAssets.logo}" x="16" y="34" width="32" height="32" clip-path="url(#logoClip)"/>`
    : `<rect x="16" y="36" width="30" height="24" rx="6" fill="#e62117"/>`;
  const aiTag = localAssets.ai
    ? `<image href="${localAssets.ai}" x="282" y="38" width="22" height="22" clip-path="url(#aiClip)"/>`
    : `<circle cx="293" cy="49" r="10" fill="${p.chipBg}"/>`;
  const avTag = avatarUri
    ? `<image href="${avatarUri}" x="316" y="36" width="26" height="26" preserveAspectRatio="xMidYMid slice" clip-path="url(#topAvClip)"/>`
    : `<circle cx="329" cy="49" r="13" fill="#606060"/>`;

  return `
  <rect x="0" y="0" width="360" height="28" fill="${p.bg}"/>
  <text x="16" y="19" font-family="Inter, sans-serif" font-size="12" font-weight="600" fill="${p.text}">9:41</text>
  <g transform="translate(284,8)" fill="${p.text}">
    <path d="M1 11h12V1L1 11z" opacity="0.9"/>
    <circle cx="24" cy="9" r="2.2"/>
    <path d="M18 5.5c3.5-3.2 8.5-3.2 12 0" fill="none" stroke="${p.text}" stroke-width="1.6" stroke-linecap="round"/>
    <rect x="37" y="2" width="19" height="9" rx="2" fill="none" stroke="${p.text}" stroke-width="1.3"/>
    <rect x="39" y="4" width="14" height="5" rx="1" fill="${p.text}"/>
  </g>
  <g>
    ${logoTag}
    <text x="53" y="57" font-family="Oswald, Inter, sans-serif" font-size="22" font-weight="700" fill="${p.text}" letter-spacing="-0.5">Studio</text>
    <g transform="translate(216,38)" fill="none" stroke="${p.text}" stroke-width="1.8" stroke-linecap="round">
      <circle cx="11" cy="11" r="9"/>
      <path d="M11 7v8M7 11h8"/>
    </g>
    <g transform="translate(248,38)" fill="none" stroke="${p.text}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
      <path d="M9 4a2 2 0 0 1 4 0c3 1 4 3 4 5.5V13l2 2.5H3L5 13V9.5C5 7 6 5 9 4M9 19h4"/>
      <circle cx="17" cy="4.5" r="3.2" fill="#e33" stroke="none"/>
    </g>
    ${aiTag}
    ${avTag}
  </g>`;
}

function renderBottomNavSvg(p, activePage, y) {
  const tabs = [
    { id: 'dashboard', label: 'Dashboard', x: 36 },
    { id: 'content', label: 'Content', x: 108 },
    { id: 'analytics', label: 'Analytics', x: 180 },
    { id: 'community', label: 'Community', x: 252 },
    { id: 'earn', label: 'Earn', x: 324 },
  ];

  const items = tabs
    .map((t) => {
      const on = t.id === activePage;
      const color = on ? p.text : p.muted;
      let icon = '';
      if (t.id === 'dashboard') {
        icon = `<g transform="translate(${t.x - 10},${y + 10})" fill="${on ? p.text : 'none'}" stroke="${color}" stroke-width="1.6">
          <rect x="1" y="1" width="7" height="9" rx="1.2"/>
          <rect x="11" y="1" width="6" height="5" rx="1.2"/>
          <rect x="1" y="13" width="6" height="4" rx="1.2"/>
          <rect x="10" y="9" width="7" height="8" rx="1.2"/>
        </g>`;
      } else if (t.id === 'content') {
        icon = `<g transform="translate(${t.x - 10},${y + 10})">
          <path d="M2 5v10a2 2 0 0 0 2 2h10" fill="none" stroke="${color}" stroke-width="1.7" stroke-linecap="round"/>
          <rect x="5" y="1" width="13" height="13" rx="2" fill="${on ? p.text : 'none'}" stroke="${color}" stroke-width="1.6"/>
          <path d="M10 5l4 2.5L10 10z" fill="${on ? p.bg : color}"/>
        </g>`;
      } else if (t.id === 'analytics') {
        icon = `<g transform="translate(${t.x - 10},${y + 10})">
          <rect x="1" y="1" width="17" height="17" rx="2.5" fill="${on ? p.text : 'none'}" stroke="${color}" stroke-width="1.6"/>
          <path d="M6 9v5M9.5 6v8M13 10v4" stroke="${on ? p.bg : color}" stroke-width="1.8" stroke-linecap="round"/>
        </g>`;
      } else if (t.id === 'community') {
        icon = `<g transform="translate(${t.x - 10},${y + 10})" fill="none" stroke="${color}" stroke-width="1.6" stroke-linecap="round">
          <circle cx="9.5" cy="6" r="2.8" fill="${on ? p.text : 'none'}"/>
          <path d="M4.5 16v-1a5 5 0 0 1 10 0v1"/>
          <circle cx="3" cy="8" r="1.8"/>
          <circle cx="16" cy="8" r="1.8"/>
        </g>`;
      } else {
        icon = `<g transform="translate(${t.x - 10},${y + 10})">
          <circle cx="9.5" cy="9.5" r="8.5" fill="${on ? p.text : 'none'}" stroke="${color}" stroke-width="1.6"/>
          <text x="9.5" y="13.5" text-anchor="middle" font-family="Inter, sans-serif" font-size="11" font-weight="700" fill="${on ? p.bg : color}">$</text>
        </g>`;
      }
      return `${icon}<text x="${t.x}" y="${y + 44}" text-anchor="middle" font-family="Inter, sans-serif" font-size="9.5" font-weight="${on ? '600' : '400'}" fill="${color}">${t.label}</text>`;
    })
    .join('');

  return `<rect x="0" y="${y}" width="360" height="58" fill="${p.bg}"/>
  <line x1="0" y1="${y}" x2="360" y2="${y}" stroke="${p.navBorder}" stroke-width="1"/>
  ${items}`;
}

export async function generateChannelScreenshot(channel, options = {}) {
  const page = SUPPORTED_PAGES.includes(options.page) ? options.page : 'dashboard';
  const theme = SUPPORTED_THEMES.includes(options.theme) ? options.theme : 'light';
  const format = SUPPORTED_FORMATS.includes(options.format) ? options.format : 'png';
  const width = Math.min(1080, Math.max(360, Number(options.width) || 720));

  const cacheKey = `${channel.id || channel.title}|${page}|${theme}|${format}|${width}`;
  const cached = getBoundedCache(screenshotCache, cacheKey);
  if (cached) return cached;

  const p = paletteForTheme(theme);
  const localAssets = getLocalAssetDataUris();

  const videos = Array.isArray(channel.videos) ? channel.videos : [];
  const rankedVideos = [...videos].sort((a, b) => (b.views || 0) - (a.views || 0));
  const thumbsToFetch = videos.slice(0, 4).map((v) => v.thumb);
  const [avatarUri, ...thumbUris] = await Promise.all([
    fetchSafeImageDataUri(channel.thumb),
    ...thumbsToFetch.map((u) => fetchSafeImageDataUri(u)),
  ]);

  const thumbMap = new Map();
  videos.slice(0, 4).forEach((v, idx) => {
    if (thumbUris[idx]) thumbMap.set(v.id, thumbUris[idx]);
  });

  const height = 720;
  const navY = height - 58;
  let bodySvg = '';
  const clipDefs = [];

  if (page === 'dashboard') {
    const subsLabel = channel.hidden ? 'Hidden' : formatNum(channel.subs, false);
    const totalViews = channel.views || 0;
    const watchHours = Math.round(totalViews / 10);
    const rev = (totalViews / 400).toFixed(2);
    const latest = videos[0];
    const latestRank = latest ? rankedVideos.findIndex((v) => v.id === latest.id) + 1 : 1;
    const latestThumb = latest ? thumbMap.get(latest.id) : null;

    clipDefs.push(`<clipPath id="bigAvClip"><circle cx="50" cy="116" r="32"/></clipPath>`);
    if (latestThumb) {
      clipDefs.push(`<clipPath id="dashThumbClip"><rect x="28" y="358" width="104" height="58" rx="6"/></clipPath>`);
    }

    const bigAv = avatarUri
      ? `<image href="${avatarUri}" x="18" y="84" width="64" height="64" preserveAspectRatio="xMidYMid slice" clip-path="url(#bigAvClip)"/>`
      : `<circle cx="50" cy="116" r="32" fill="#606060"/><text x="50" y="125" text-anchor="middle" font-family="Inter, sans-serif" font-size="24" font-weight="700" fill="#fff">${escapeXml((channel.title || 'C').charAt(0).toUpperCase())}</text>`;

    bodySvg = `
      ${bigAv}
      <text x="96" y="102" font-family="Inter, sans-serif" font-size="15" font-weight="600" fill="${p.text}">${escapeXml(truncateText(channel.title, 24))}</text>
      <text x="96" y="128" font-family="Inter, sans-serif" font-size="23" font-weight="700" fill="${p.text}">${escapeXml(subsLabel)}</text>
      <text x="96" y="145" font-family="Inter, sans-serif" font-size="11.5" fill="${p.muted}">Total subscribers</text>

      <text x="16" y="182" font-family="Inter, sans-serif" font-size="15" font-weight="700" fill="${p.text}">Channel analytics</text>
      <text x="344" y="182" text-anchor="end" font-family="Inter, sans-serif" font-size="11.5" fill="${p.muted}">Last 28 days</text>

      <!-- 4 KPI Cards -->
      <rect x="16" y="194" width="160" height="54" rx="12" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="28" y="213" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">Views</text>
      <text x="28" y="236" font-family="Inter, sans-serif" font-size="16" font-weight="700" fill="${p.text}">${escapeXml(formatNum(totalViews, true))}</text>
      ${renderStatusBadge(146, 221, 'up')}

      <rect x="184" y="194" width="160" height="54" rx="12" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="196" y="213" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">Watch time (hours)</text>
      <text x="196" y="236" font-family="Inter, sans-serif" font-size="16" font-weight="700" fill="${p.text}">${escapeXml(formatNum(watchHours, true))}</text>
      ${renderStatusBadge(314, 221, 'check')}

      <rect x="16" y="256" width="160" height="54" rx="12" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="28" y="275" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">Subscribers</text>
      <text x="28" y="298" font-family="Inter, sans-serif" font-size="16" font-weight="700" fill="${p.text}">${escapeXml(channel.hidden ? 'Hidden' : '+' + formatNum(channel.subs, true))}</text>
      ${renderStatusBadge(146, 283, 'up')}

      <rect x="184" y="256" width="160" height="54" rx="12" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="196" y="275" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">Estimated revenue</text>
      <text x="196" y="298" font-family="Inter, sans-serif" font-size="16" font-weight="700" fill="${p.text}">$${escapeXml(rev)}</text>
      ${renderStatusBadge(314, 283, 'check')}

      <text x="16" y="334" font-family="Inter, sans-serif" font-size="15" font-weight="700" fill="${p.text}">Latest published content</text>
      <rect x="16" y="346" width="328" height="260" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      ${
        latest
          ? `
        ${
          latestThumb
            ? `<image href="${latestThumb}" x="28" y="358" width="104" height="58" preserveAspectRatio="xMidYMid slice" clip-path="url(#dashThumbClip)"/>`
            : `<rect x="28" y="358" width="104" height="58" rx="6" fill="#444"/>`
        }
        <text x="142" y="378" font-family="Inter, sans-serif" font-size="12.5" font-weight="600" fill="${p.text}">${escapeXml(truncateText(latest.title, 26))}</text>
        <text x="142" y="396" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">${escapeXml(formatTimeAgo(latest.date))}</text>
        <line x1="28" y1="428" x2="332" y2="428" stroke="${p.border}" stroke-width="1"/>
        <text x="32" y="452" font-family="Inter, sans-serif" font-size="14" font-weight="700" fill="${p.green}">$</text>
        <text x="86" y="452" font-family="Inter, sans-serif" font-size="12" fill="${p.text}">Views  ${escapeXml(formatNum(latest.views, true))}</text>
        <text x="190" y="452" font-family="Inter, sans-serif" font-size="12" fill="${p.text}">Likes  ${escapeXml(formatNum(latest.likes ?? 0, true))}</text>
        <text x="282" y="452" font-family="Inter, sans-serif" font-size="12" fill="${p.text}">Cmt  ${escapeXml(formatNum(latest.comments, true))}</text>
        <line x1="28" y1="466" x2="332" y2="466" stroke="${p.border}" stroke-width="1"/>
        <text x="28" y="492" font-family="Inter, sans-serif" font-size="12.5" fill="${p.text}">Ranking by views</text>
        <text x="328" y="492" text-anchor="end" font-family="Inter, sans-serif" font-size="12.5" font-weight="600" fill="${p.text}">${latestRank} of ${Math.max(1, videos.length)} ›</text>
        <text x="28" y="522" font-family="Inter, sans-serif" font-size="12.5" fill="${p.text}">Views</text>
        <text x="304" y="522" text-anchor="end" font-family="Inter, sans-serif" font-size="12.5" font-weight="600" fill="${p.text}">${escapeXml(formatNum(latest.views, false))}</text>
        ${renderStatusBadge(312, 510, 'up')}
        <text x="28" y="552" font-family="Inter, sans-serif" font-size="12.5" fill="${p.text}">Average percentage viewed</text>
        <text x="304" y="552" text-anchor="end" font-family="Inter, sans-serif" font-size="12.5" font-weight="600" fill="${p.text}">142.5%</text>
        ${renderStatusBadge(312, 540, 'up')}
        <text x="28" y="582" font-family="Inter, sans-serif" font-size="12.5" fill="${p.text}">Comments</text>
        <text x="328" y="582" text-anchor="end" font-family="Inter, sans-serif" font-size="12.5" font-weight="600" fill="${p.text}">${escapeXml(formatNum(latest.comments, false))}</text>
      `
          : `<text x="180" y="476" text-anchor="middle" font-family="Inter, sans-serif" font-size="13" fill="${p.muted}">No published videos available</text>`
      }
    `;
  } else if (page === 'analytics') {
    const totalViews = channel.views || 0;
    const topList = rankedVideos.slice(0, 4);
    const listRows = topList
      .map((v, idx) => {
        const y = 408 + idx * 54;
        const thumb = thumbMap.get(v.id);
        if (thumb) {
          clipDefs.push(`<clipPath id="anClip${idx}"><rect x="28" y="${y}" width="64" height="36" rx="5"/></clipPath>`);
        }
        return `${
          thumb
            ? `<image href="${thumb}" x="28" y="${y}" width="64" height="36" preserveAspectRatio="xMidYMid slice" clip-path="url(#anClip${idx})"/>`
            : `<rect x="28" y="${y}" width="64" height="36" rx="5" fill="#444"/>`
        }
        <text x="102" y="${y + 22}" font-family="Inter, sans-serif" font-size="12" font-weight="500" fill="${p.text}">${escapeXml(truncateText(v.title, 26))}</text>
        <text x="330" y="${y + 22}" text-anchor="end" font-family="Inter, sans-serif" font-size="12" fill="${p.muted}">${escapeXml(formatNum(v.views, true))}</text>`;
      })
      .join('');

    bodySvg = `
      <text x="20" y="88" font-family="Inter, sans-serif" font-size="12.5" font-weight="600" fill="${p.text}">Overview</text>
      <rect x="20" y="96" width="54" height="2" fill="${p.text}"/>
      <text x="94" y="88" font-family="Inter, sans-serif" font-size="12.5" fill="${p.muted}">Content</text>
      <text x="158" y="88" font-family="Inter, sans-serif" font-size="12.5" fill="${p.muted}">Audience</text>
      <text x="230" y="88" font-family="Inter, sans-serif" font-size="12.5" fill="${p.muted}">Revenue</text>
      <text x="294" y="88" font-family="Inter, sans-serif" font-size="12.5" fill="${p.muted}">Trends</text>
      <line x1="0" y1="98" x2="360" y2="98" stroke="${p.border}" stroke-width="1"/>

      <rect x="16" y="114" width="328" height="218" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="30" y="138" font-family="Inter, sans-serif" font-size="12" fill="${p.muted}">Views · ${escapeXml(truncateText(channel.title, 22))}</text>
      <text x="30" y="170" font-family="Inter, sans-serif" font-size="26" font-weight="700" fill="${p.text}">${escapeXml(formatNum(totalViews, true))}</text>
      ${renderStatusBadge(146, 152, 'up')}
      <text x="30" y="190" font-family="Inter, sans-serif" font-size="12" fill="${p.green}">Last 28 days channel performance</text>
      <line x1="46" y1="210" x2="328" y2="210" stroke="${p.border}" stroke-width="1"/>
      <line x1="46" y1="240" x2="328" y2="240" stroke="${p.border}" stroke-width="1"/>
      <line x1="46" y1="270" x2="328" y2="270" stroke="${p.border}" stroke-width="1"/>
      <line x1="46" y1="300" x2="328" y2="300" stroke="${p.border}" stroke-width="1"/>
      <text x="28" y="213" font-family="Inter, sans-serif" font-size="9" fill="${p.muted}">8</text>
      <text x="28" y="243" font-family="Inter, sans-serif" font-size="9" fill="${p.muted}">4</text>
      <text x="28" y="273" font-family="Inter, sans-serif" font-size="9" fill="${p.muted}">0</text>
      <path d="M46 270 C 80 268, 96 226, 128 242 C 160 258, 178 214, 210 232 C 242 250, 266 220, 294 236 C 310 245, 320 226, 328 228" fill="none" stroke="${p.sky}" stroke-width="2.6" stroke-linecap="round"/>
      <text x="46" y="317" font-family="Inter, sans-serif" font-size="9.5" fill="${p.muted}">28 days ago</text>
      <text x="328" y="317" text-anchor="end" font-family="Inter, sans-serif" font-size="9.5" fill="${p.muted}">Today</text>

      <rect x="16" y="346" width="328" height="290" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="28" y="374" font-family="Inter, sans-serif" font-size="15" font-weight="700" fill="${p.text}">Top content</text>
      <text x="28" y="392" font-family="Inter, sans-serif" font-size="11.5" fill="${p.muted}">Views · Ranked by total views</text>
      ${listRows || `<text x="180" y="490" text-anchor="middle" font-family="Inter, sans-serif" font-size="13" fill="${p.muted}">No videos found</text>`}
    `;
  } else if (page === 'content') {
    const items = videos.slice(0, 5);
    const rows = items
      .map((v, idx) => {
        const y = 132 + idx * 102;
        const thumb = thumbMap.get(v.id);
        if (thumb) {
          clipDefs.push(`<clipPath id="ctClip${idx}"><rect x="16" y="${y}" width="128" height="72" rx="8"/></clipPath>`);
        }
        return `${
          thumb
            ? `<image href="${thumb}" x="16" y="${y}" width="128" height="72" preserveAspectRatio="xMidYMid slice" clip-path="url(#ctClip${idx})"/>`
            : `<rect x="16" y="${y}" width="128" height="72" rx="8" fill="#444"/>`
        }
        <rect x="104" y="${y + 50}" width="34" height="16" rx="4" fill="#000000cc"/>
        <text x="121" y="${y + 62}" text-anchor="middle" font-family="Inter, sans-serif" font-size="9.5" font-weight="600" fill="#fff">${escapeXml(formatDuration(v.secs))}</text>
        <text x="156" y="${y + 18}" font-family="Inter, sans-serif" font-size="12.5" font-weight="600" fill="${p.text}">${escapeXml(truncateText(v.title, 26))}</text>
        <text x="156" y="${y + 38}" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">${escapeXml(formatNum(v.views, true))} views · ${escapeXml(formatTimeAgo(v.date))}</text>
        <text x="156" y="${y + 60}" font-family="Inter, sans-serif" font-size="12" font-weight="700" fill="${p.green}">$</text>
        <text x="174" y="${y + 60}" font-family="Inter, sans-serif" font-size="11.5" fill="${p.muted}">Likes ${escapeXml(formatNum(v.likes ?? 0, true))} · Cmt ${escapeXml(formatNum(v.comments, true))}</text>`;
      })
      .join('');

    bodySvg = `
      <rect x="16" y="80" width="66" height="30" rx="9" fill="${p.chipBg}"/>
      <text x="49" y="99" text-anchor="middle" font-family="Inter, sans-serif" font-size="11.5" font-weight="500" fill="${p.text}">Sort by ⌄</text>
      <rect x="90" y="80" width="76" height="30" rx="9" fill="${p.chipBg}"/>
      <text x="128" y="99" text-anchor="middle" font-family="Inter, sans-serif" font-size="11.5" font-weight="500" fill="${p.text}">Visibility ⌄</text>
      <rect x="174" y="80" width="64" height="30" rx="9" fill="${p.chipBg}"/>
      <text x="206" y="99" text-anchor="middle" font-family="Inter, sans-serif" font-size="11.5" font-weight="500" fill="${p.text}">Views ⌄</text>
      <text x="344" y="99" text-anchor="end" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">${escapeXml(truncateText(channel.title, 18))}</text>
      ${rows || `<text x="180" y="340" text-anchor="middle" font-family="Inter, sans-serif" font-size="13" fill="${p.muted}">No published content</text>`}
    `;
  } else if (page === 'community') {
    const totalComments = videos.reduce((acc, v) => acc + (v.comments || 0), 0);
    bodySvg = `
      <rect x="16" y="84" width="160" height="72" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="30" y="109" font-family="Inter, sans-serif" font-size="11.5" fill="${p.muted}">Comments 28D</text>
      <text x="30" y="138" font-family="Inter, sans-serif" font-size="22" font-weight="700" fill="${p.text}">${escapeXml(formatNum(totalComments, true))}</text>

      <rect x="184" y="84" width="160" height="72" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="198" y="109" font-family="Inter, sans-serif" font-size="11.5" fill="${p.muted}">Monthly audience 28D</text>
      <text x="198" y="138" font-family="Inter, sans-serif" font-size="22" font-weight="700" fill="${p.text}">${escapeXml(channel.hidden ? 'Hidden' : formatNum(channel.subs, true))}</text>

      <text x="16" y="190" font-family="Inter, sans-serif" font-size="16" font-weight="700" fill="${p.text}">Comments</text>
      <rect x="278" y="172" width="66" height="26" rx="13" fill="none" stroke="${p.border}" stroke-width="1"/>
      <text x="311" y="189" text-anchor="middle" font-family="Inter, sans-serif" font-size="11" fill="${p.text}">View all</text>

      <rect x="16" y="210" width="328" height="214" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="30" y="236" font-family="Inter, sans-serif" font-size="13.5" font-weight="600" fill="${p.text}">${escapeXml(truncateText(videos[0]?.title || channel.title, 34))}</text>
      <circle cx="44" cy="276" r="15" fill="#3f4a99"/>
      <text x="44" y="281" text-anchor="middle" font-family="Inter, sans-serif" font-size="13" font-weight="700" fill="#fff">A</text>
      <text x="70" y="268" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">@viewer_a · 14 minutes ago</text>
      <text x="70" y="286" font-family="Inter, sans-serif" font-size="12.5" fill="${p.text}">Watched this twice. Great breakdown!</text>
      <text x="70" y="305" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">38 likes · 3 replies</text>

      <circle cx="44" cy="356" r="15" fill="#e67e22"/>
      <text x="44" y="361" text-anchor="middle" font-family="Inter, sans-serif" font-size="13" font-weight="700" fill="#fff">B</text>
      <text x="70" y="348" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">@viewer_b · 41 minutes ago</text>
      <text x="70" y="366" font-family="Inter, sans-serif" font-size="12.5" fill="${p.text}">Been here since the first upload.</text>
      <text x="70" y="385" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">12 likes · 1 reply</text>

      <text x="16" y="458" font-family="Inter, sans-serif" font-size="16" font-weight="700" fill="${p.text}">Community spotlight</text>
      <rect x="16" y="476" width="104" height="148" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <circle cx="68" cy="518" r="22" fill="#3f4a99"/>
      <text x="68" y="525" text-anchor="middle" font-family="Inter, sans-serif" font-size="18" font-weight="700" fill="#fff">T</text>
      <text x="68" y="562" text-anchor="middle" font-family="Inter, sans-serif" font-size="12" font-weight="600" fill="${p.text}">Theo</text>
      <text x="68" y="582" text-anchor="middle" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">100+ cmts</text>

      <rect x="128" y="476" width="104" height="148" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <circle cx="180" cy="518" r="22" fill="#27ae60"/>
      <text x="180" y="525" text-anchor="middle" font-family="Inter, sans-serif" font-size="18" font-weight="700" fill="#fff">M</text>
      <text x="180" y="562" text-anchor="middle" font-family="Inter, sans-serif" font-size="12" font-weight="600" fill="${p.text}">Mari</text>
      <text x="180" y="582" text-anchor="middle" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">85 cmts</text>

      <rect x="240" y="476" width="104" height="148" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <circle cx="292" cy="518" r="22" fill="#c0392b"/>
      <text x="292" y="525" text-anchor="middle" font-family="Inter, sans-serif" font-size="18" font-weight="700" fill="#fff">K</text>
      <text x="292" y="562" text-anchor="middle" font-family="Inter, sans-serif" font-size="12" font-weight="600" fill="${p.text}">Kiran</text>
      <text x="292" y="582" text-anchor="middle" font-family="Inter, sans-serif" font-size="11" fill="${p.muted}">61 cmts</text>
    `;
  } else {
    // earn
    const revenue = (channel.views || 0) / 1000 * 0.5;
    const pct = Math.min(100, Math.max(0, revenue));
    const fillW = Math.round((296 * pct) / 100);
    bodySvg = `
      <text x="16" y="102" font-family="Inter, sans-serif" font-size="25" font-weight="700" fill="${p.text}">Earn</text>
      <text x="344" y="102" text-anchor="end" font-family="Inter, sans-serif" font-size="12" fill="${p.muted}">${escapeXml(truncateText(channel.title, 22))}</text>

      <rect x="16" y="122" width="328" height="132" rx="14" fill="${p.card}" stroke="${p.border}" stroke-width="1"/>
      <text x="32" y="152" font-family="Inter, sans-serif" font-size="15" font-weight="600" fill="${p.text}">Earnings progress</text>
      <text x="32" y="172" font-family="Inter, sans-serif" font-size="12" fill="${p.muted}">Reach $100.00 to unlock next payment</text>
      <text x="32" y="210" font-family="Inter, sans-serif" font-size="26" font-weight="700" fill="${p.text}">$${escapeXml(revenue.toFixed(2))}</text>
      <rect x="32" y="226" width="296" height="8" rx="4" fill="${p.border}"/>
      <rect x="32" y="226" width="${fillW}" height="8" rx="4" fill="${p.teal}"/>

      <text x="16" y="294" font-family="Inter, sans-serif" font-size="16" font-weight="700" fill="${p.text}">Ways you're earning</text>
      ${['Watch Page Ads', 'Shorts Feed Ads', 'Supers', 'Shopping']
        .map((label, idx) => {
          const ry = 328 + idx * 46;
          return `<circle cx="30" cy="${ry - 4}" r="12" fill="${p.chipBg}"/>
            <text x="56" y="${ry}" font-family="Inter, sans-serif" font-size="14" fill="${p.text}">${label}</text>
            <text x="340" y="${ry}" text-anchor="end" font-family="Inter, sans-serif" font-size="18" fill="${p.muted}">›</text>
            <line x1="16" y1="${ry + 18}" x2="344" y2="${ry + 18}" stroke="${p.border}" stroke-width="0.7"/>`;
        })
        .join('')}

      <rect x="16" y="514" width="328" height="40" rx="20" fill="${p.chipBg}"/>
      <text x="180" y="539" text-anchor="middle" font-family="Inter, sans-serif" font-size="13" font-weight="600" fill="${p.text}">More ways to earn</text>

      <text x="16" y="586" font-family="Inter, sans-serif" font-size="15" font-weight="700" fill="${p.text}">Creator resources &amp; tools</text>
      <text x="16" y="616" font-family="Inter, sans-serif" font-size="13.5" fill="${p.text}">Your payment activity</text>
      <text x="340" y="616" text-anchor="end" font-family="Inter, sans-serif" font-size="17" fill="${p.muted}">›</text>
    `;
  }

  const svg = `<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="360" height="${height}" viewBox="0 0 360 ${height}">
  <defs>
    <clipPath id="logoClip"><rect x="16" y="34" width="32" height="32" rx="7"/></clipPath>
    <clipPath id="aiClip"><circle cx="293" cy="49" r="11"/></clipPath>
    <clipPath id="topAvClip"><circle cx="329" cy="49" r="13"/></clipPath>
    ${clipDefs.join('\n    ')}
  </defs>
  <rect x="0" y="0" width="360" height="${height}" fill="${p.bg}"/>
  ${renderHeaderSvg(p, avatarUri, localAssets)}
  ${bodySvg}
  ${renderBottomNavSvg(p, page, navY)}
</svg>`;

  if (format === 'svg') {
    const out = { contentType: 'image/svg+xml; charset=utf-8', buffer: Buffer.from(svg, 'utf8'), page, theme, format };
    setBoundedCache(screenshotCache, cacheKey, out);
    return out;
  }

  const resvg = new Resvg(svg, {
    fitTo: { mode: 'width', value: width },
    font: {
      fontFiles: getFontFiles(),
      loadSystemFonts: true,
      defaultFontFamily: 'Inter',
    },
  });
  const pngBuffer = resvg.render().asPng();
  if (format === 'json') {
    const out = {
      contentType: 'application/json; charset=utf-8',
      buffer: Buffer.from(
        JSON.stringify({
          page,
          theme,
          format: 'png',
          width,
          mimeType: 'image/png',
          dataUrl: `data:image/png;base64,${pngBuffer.toString('base64')}`,
          channel: {
            id: channel.id,
            title: channel.title,
            customUrl: channel.customUrl,
            subs: channel.subs,
            hidden: channel.hidden,
            views: channel.views,
            videoCount: channel.videoCount,
            thumb: channel.thumb,
            fetchedAt: channel.fetchedAt,
          },
        }),
        'utf8'
      ),
      page,
      theme,
      format,
    };
    setBoundedCache(screenshotCache, cacheKey, out);
    return out;
  }

  const out = { contentType: 'image/png', buffer: pngBuffer, page, theme, format: 'png' };
  setBoundedCache(screenshotCache, cacheKey, out);
  return out;
}
