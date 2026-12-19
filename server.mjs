import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import {
  SUPPORTED_FORMATS,
  SUPPORTED_PAGES,
  SUPPORTED_THEMES,
  fetchSafeImageBuffer,
  fetchYouTubeChannelData,
  generateChannelScreenshot,
  getAllowedOrigins,
  getConnectApiKey,
  getCorsHeaders,
  getYouTubeApiKey,
  isAllowedImageUrl,
  verifyConnectAuth,
} from './lib/yutustore.mjs';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const PUBLIC_DIR = path.resolve(__dirname, 'public');
const ASSETS_DIR = path.join(PUBLIC_DIR, 'assets', 'aistudio');
const EXTRA_ASSETS_DIR = path.join(PUBLIC_DIR, 'assets');
const PORT = Number(process.env.DEFAULT_APP_PORT) || 3000;

const ROUTE_MAP = {
  '/': { file: path.join(ASSETS_DIR, 'index_b1092b2d.html'), type: 'text/html; charset=utf-8' },
  '/index.html': { file: path.join(ASSETS_DIR, 'index_b1092b2d.html'), type: 'text/html; charset=utf-8' },
  '/content.html': { file: path.join(ASSETS_DIR, 'content_b894b1b8.html'), type: 'text/html; charset=utf-8' },
  '/analytics.html': { file: path.join(ASSETS_DIR, 'analytics_8aa39a5a.html'), type: 'text/html; charset=utf-8' },
  '/community.html': { file: path.join(ASSETS_DIR, 'community_c622e463.html'), type: 'text/html; charset=utf-8' },
  '/earn.html': { file: path.join(ASSETS_DIR, 'earn_b239cc88.html'), type: 'text/html; charset=utf-8' },
  '/channel.html': { file: path.join(ASSETS_DIR, 'channel_14a342a2.html'), type: 'text/html; charset=utf-8' },
  '/connect.html': { file: path.join(EXTRA_ASSETS_DIR, 'connect.html'), type: 'text/html; charset=utf-8' },
  '/bridge.js': { file: path.join(EXTRA_ASSETS_DIR, 'bridge.js'), type: 'application/javascript; charset=utf-8' },
  '/vendor/html-to-image.js': {
    file: path.join(__dirname, 'node_modules', 'html-to-image', 'dist', 'html-to-image.js'),
    type: 'application/javascript; charset=utf-8',
  },
  '/style.css': { file: path.join(ASSETS_DIR, 'style_87673a69.css'), type: 'text/css; charset=utf-8' },
  '/data.js': { file: path.join(ASSETS_DIR, 'data_a716a41b.js'), type: 'application/javascript; charset=utf-8' },
  '/theme.js': { file: path.join(ASSETS_DIR, 'theme_69f25968.js'), type: 'application/javascript; charset=utf-8' },
  '/edit.js': { file: path.join(ASSETS_DIR, 'edit_6612be1e.js'), type: 'application/javascript; charset=utf-8' },
  '/logo.png': { file: path.join(ASSETS_DIR, 'logo_c8b911fc.png'), type: 'image/png' },
  '/ai.png': { file: path.join(ASSETS_DIR, 'ai_90f3ce64.png'), type: 'image/png' },
};

const STUDIO_HTML_ROUTES = new Set([
  '/',
  '/index.html',
  '/content.html',
  '/analytics.html',
  '/community.html',
  '/earn.html',
  '/channel.html',
]);

const ALLOWED_YT_ENDPOINTS = new Set(['search', 'channels', 'playlistItems', 'videos']);
const MAX_JSON_BODY_BYTES = 16 * 1024;

function sendJson(res, statusCode, payload, extraHeaders = {}) {
  res.writeHead(statusCode, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    ...extraHeaders,
  });
  res.end(JSON.stringify(payload));
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > MAX_JSON_BODY_BYTES) {
        req.destroy();
        const err = new Error('Request body too large');
        err.statusCode = 413;
        reject(err);
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      if (chunks.length === 0) return resolve({});
      try {
        const parsed = JSON.parse(Buffer.concat(chunks).toString('utf8'));
        if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
          const err = new Error('JSON body must be an object');
          err.statusCode = 400;
          reject(err);
          return;
        }
        resolve(parsed);
      } catch {
        const err = new Error('Invalid JSON body');
        err.statusCode = 400;
        reject(err);
      }
    });
    req.on('error', reject);
  });
}

function transformAsset(routePath, rawBuffer) {
  if (routePath === '/edit.js') {
    const cleaned = rawBuffer.toString('utf8').replace(/<\/?script>/gi, '');
    return Buffer.from(cleaned, 'utf8');
  }

  if (!STUDIO_HTML_ROUTES.has(routePath)) {
    return rawBuffer;
  }

  let html = rawBuffer.toString('utf8');

  if (routePath === '/channel.html') {
    // Strip hardcoded key and route through server-side /api/youtube proxy
    html = html.replace(/const KEY = [^;]+;/, '');
    html = html.replace(
      /const r = await fetch\("https:\/\/www\.googleapis\.com\/youtube\/v3\/" \+ path \+ "\?" \+ new URLSearchParams\(\{ \.\.\.params, key: KEY \}\)\);/,
      'const r = await fetch("/api/youtube/" + encodeURIComponent(path) + "?" + new URLSearchParams(params));'
    );
    if (!html.includes('href="connect.html"')) {
      html = html.replace(
        '<a href="index.html" style="color:inherit">← Back</a>',
        '<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;"><a href="index.html" style="color:inherit">← Back</a><a href="connect.html" style="color:#3ea6ff;font-size:13px;font-weight:600;text-decoration:none;">YutuStore Connect →</a></div>'
      );
    }
  }

  if (routePath === '/' || routePath === '/index.html') {
    html = html.replace(
      '<title>Dashboard</title>',
      '<title>Creator Studio</title>\n  <meta name="description" content="Creator analytics, content manager, community engagement, and public channel viewer.">\n  <meta property="og:title" content="Creator Studio">\n  <meta property="og:description" content="Creator analytics, content manager, community engagement, and public channel viewer.">'
    );
  }

  if (!html.includes('theme.js')) {
    html = html.replace('</head>', '  <script src="theme.js"></script>\n</head>');
  }

  if (!html.includes('html-to-image.js')) {
    html = html.replace('</head>', '  <script src="/vendor/html-to-image.js"></script>\n</head>');
  }

  if (!html.includes('bridge.js')) {
    html = html.replace('</head>', '  <script src="bridge.js"></script>\n</head>');
  }

  return Buffer.from(html, 'utf8');
}

function getRequestBaseUrl(req) {
  const fwdProto = String(req.headers['x-forwarded-proto'] || '').split(',')[0].trim();
  const proto = fwdProto === 'https' || fwdProto === 'http' ? fwdProto : 'http';
  const fwdHost = String(req.headers['x-forwarded-host'] || '').split(',')[0].trim();
  const host = fwdHost || String(req.headers.host || `localhost:${PORT}`).trim();
  return `${proto}://${host}`;
}

const server = http.createServer(async (req, res) => {
  try {
    const reqUrl = new URL(req.url || '/', `http://localhost:${PORT}`);
    const pathname = reqUrl.pathname;

    if (pathname === '/health') {
      sendJson(res, 200, { status: 'ok' });
      return;
    }

    if (pathname.startsWith('/api/yutustore/')) {
      const corsHeaders = getCorsHeaders(req);

      if (req.method === 'OPTIONS') {
        res.writeHead(204, corsHeaders);
        res.end();
        return;
      }

      if (pathname === '/api/yutustore/status' && req.method === 'GET') {
        sendJson(
          res,
          200,
          {
            status: 'ok',
            youtubeApiKeyConfigured: Boolean(getYouTubeApiKey()),
            connectApiKeyConfigured: Boolean(getConnectApiKey()),
            allowedOriginsConfigured: getAllowedOrigins().length > 0,
            allowedOrigins: getAllowedOrigins(),
            supportedPages: SUPPORTED_PAGES,
            supportedThemes: SUPPORTED_THEMES,
            supportedFormats: SUPPORTED_FORMATS,
            endpoints: {
              channel: '/api/yutustore/channel',
              screenshot: '/api/yutustore/screenshot',
              connectUi: '/connect.html',
            },
          },
          corsHeaders
        );
        return;
      }

      if (pathname === '/api/yutustore/image' && req.method === 'GET') {
        const imgUrl = reqUrl.searchParams.get('url') || '';
        if (!isAllowedImageUrl(imgUrl)) {
          sendJson(res, 400, { error: { message: 'Only verified YouTube HTTPS image URLs are allowed.' } }, corsHeaders);
          return;
        }
        const img = await fetchSafeImageBuffer(imgUrl);
        if (!img) {
          sendJson(res, 404, { error: { message: 'Image unavailable.' } }, corsHeaders);
          return;
        }
        res.writeHead(200, {
          'Content-Type': img.contentType,
          'X-Content-Type-Options': 'nosniff',
          'Cache-Control': 'public, max-age=3600',
          ...corsHeaders,
        });
        res.end(img.buffer);
        return;
      }

      const auth = verifyConnectAuth(req);
      if (!auth.ok) {
        sendJson(res, auth.status, { error: { message: auth.error } }, corsHeaders);
        return;
      }

      if (pathname === '/api/yutustore/channel' && (req.method === 'GET' || req.method === 'POST')) {
        const body = req.method === 'POST' ? await readJsonBody(req) : {};
        const query = body.query || body.channel || reqUrl.searchParams.get('q') || reqUrl.searchParams.get('channel') || '';
        const channel = await fetchYouTubeChannelData(query);
        const base = getRequestBaseUrl(req);
        const screenshots = {};
        for (const pg of SUPPORTED_PAGES) {
          screenshots[pg] = `${base}/api/yutustore/screenshot?q=${encodeURIComponent(channel.id)}&page=${pg}&theme=light&format=png`;
        }
        sendJson(res, 200, { channel, screenshots }, corsHeaders);
        return;
      }

      if (pathname === '/api/yutustore/screenshot' && (req.method === 'GET' || req.method === 'POST')) {
        const body = req.method === 'POST' ? await readJsonBody(req) : {};
        const query = body.query || body.channel || reqUrl.searchParams.get('q') || reqUrl.searchParams.get('channel') || '';
        const page = String(body.page || reqUrl.searchParams.get('page') || 'dashboard').toLowerCase();
        const theme = String(body.theme || reqUrl.searchParams.get('theme') || 'light').toLowerCase();
        const format = String(body.format || reqUrl.searchParams.get('format') || 'png').toLowerCase();
        const width = body.width || reqUrl.searchParams.get('width') || 720;

        if (!SUPPORTED_PAGES.includes(page)) {
          sendJson(res, 400, { error: { message: `Invalid page. Use one of: ${SUPPORTED_PAGES.join(', ')}` } }, corsHeaders);
          return;
        }
        if (!SUPPORTED_THEMES.includes(theme)) {
          sendJson(res, 400, { error: { message: 'Invalid theme. Use light or dark.' } }, corsHeaders);
          return;
        }
        if (!SUPPORTED_FORMATS.includes(format)) {
          sendJson(res, 400, { error: { message: 'Invalid format. Use png, svg, or json.' } }, corsHeaders);
          return;
        }

        const channel = await fetchYouTubeChannelData(query);
        const rendered = await generateChannelScreenshot(channel, { page, theme, format, width });
        res.writeHead(200, {
          'Content-Type': rendered.contentType,
          'Cache-Control': 'private, max-age=120',
          ...corsHeaders,
        });
        res.end(rendered.buffer);
        return;
      }

      sendJson(res, 404, { error: { message: 'Unknown YutuStore endpoint' } }, corsHeaders);
      return;
    }

    if (pathname.startsWith('/api/youtube/')) {
      const endpoint = pathname.slice('/api/youtube/'.length);
      if (!ALLOWED_YT_ENDPOINTS.has(endpoint)) {
        sendJson(res, 400, { error: { message: 'Unsupported YouTube API endpoint' } });
        return;
      }

      const apiKey = getYouTubeApiKey();
      if (!apiKey) {
        sendJson(res, 400, {
          error: {
            message: 'YOUTUBE_API_KEY is not configured. Add it in AI Studio Secrets to load live YouTube channels.',
          },
        });
        return;
      }

      const upstreamUrl = new URL(`https://www.googleapis.com/youtube/v3/${endpoint}`);
      for (const [k, v] of reqUrl.searchParams.entries()) {
        if (k !== 'key') upstreamUrl.searchParams.set(k, v);
      }
      upstreamUrl.searchParams.set('key', apiKey);

      const upstreamRes = await fetch(upstreamUrl.toString(), { signal: AbortSignal.timeout(10000) });
      const body = await upstreamRes.text();
      res.writeHead(upstreamRes.status, {
        'Content-Type': upstreamRes.headers.get('content-type') || 'application/json',
      });
      res.end(body);
      return;
    }

    const mapped = ROUTE_MAP[pathname];
    if (mapped && fs.existsSync(mapped.file)) {
      const raw = fs.readFileSync(mapped.file);
      const out = transformAsset(pathname, raw);
      res.writeHead(200, {
        'Content-Type': mapped.type,
        'Cache-Control': 'no-cache',
      });
      res.end(out);
      return;
    }

    // Serve static files under /public with strict resolved-path confinement
    let decodedPath;
    try {
      decodedPath = decodeURIComponent(pathname);
    } catch {
      res.writeHead(400, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Bad Request');
      return;
    }
    const resolvedPath = path.resolve(PUBLIC_DIR, '.' + decodedPath);
    const rawAistudioDir = path.join(ASSETS_DIR, path.sep);
    const isRawAistudioCode =
      (resolvedPath + path.sep).startsWith(rawAistudioDir) &&
      /\.(html|js)$/i.test(resolvedPath);
    if (
      !isRawAistudioCode &&
      resolvedPath.startsWith(PUBLIC_DIR + path.sep) &&
      fs.existsSync(resolvedPath) &&
      fs.statSync(resolvedPath).isFile()
    ) {
      const ext = path.extname(resolvedPath).toLowerCase();
      const mimeMap = {
        '.html': 'text/html; charset=utf-8',
        '.css': 'text/css; charset=utf-8',
        '.js': 'application/javascript; charset=utf-8',
        '.png': 'image/png',
        '.jpg': 'image/jpeg',
        '.jpeg': 'image/jpeg',
        '.svg': 'image/svg+xml',
        '.json': 'application/json',
      };
      res.writeHead(200, { 'Content-Type': mimeMap[ext] || 'application/octet-stream' });
      fs.createReadStream(resolvedPath).pipe(res);
      return;
    }

    res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('Not Found');
  } catch (err) {
    const status = Number(err?.statusCode) || 500;
    sendJson(res, status, { error: { message: err instanceof Error ? err.message : 'Internal server error' } });
  }
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`Creator Studio dev server listening on http://0.0.0.0:${PORT}`);
});
