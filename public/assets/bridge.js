(() => {
  const PAGE_TO_FILE = {
    dashboard: 'index.html',
    content: 'content.html',
    analytics: 'analytics.html',
    community: 'community.html',
    earn: 'earn.html',
  };
  const VALID_PAGES = new Set(Object.keys(PAGE_TO_FILE));
  const VALID_THEMES = new Set(['light', 'dark']);
  const COUNT_KEY = 'studioScreenshotsAddedCount';

  const SAFE_IMG_SUFFIXES = ['.ytimg.com', '.ggpht.com', '.googleusercontent.com'];
  const EXACT_IMG_HOSTS = new Set(['i.ytimg.com', 'yt3.ggpht.com', 'yt3.googleusercontent.com']);

  let allowedOrigins = null;
  let toolbarEl = null;
  let captureBtnEl = null;
  let editBtnEl = null;
  let countBadgeEl = null;

  fetch('/api/yutustore/status')
    .then((r) => (r.ok ? r.json() : null))
    .then((data) => {
      if (data && Array.isArray(data.allowedOrigins)) {
        allowedOrigins = data.allowedOrigins;
      }
    })
    .catch(() => {});

  function isTrustedOrigin(origin) {
    if (!origin) return false;
    if (origin === window.location.origin) return true;
    if (Array.isArray(allowedOrigins) && allowedOrigins.length > 0) {
      return allowedOrigins.includes(origin);
    }
    return false;
  }

  function getReplyOrigin(preferredOrigin) {
    if (preferredOrigin && isTrustedOrigin(preferredOrigin)) return preferredOrigin;
    if (Array.isArray(allowedOrigins) && allowedOrigins.length === 1) return allowedOrigins[0];
    return '*';
  }

  function isYouTubeImageUrl(rawUrl) {
    if (!rawUrl || typeof rawUrl !== 'string') return false;
    if (rawUrl.startsWith('/api/yutustore/image?')) return false;
    try {
      const u = new URL(rawUrl);
      if (u.protocol !== 'https:') return false;
      const host = u.hostname.toLowerCase();
      if (EXACT_IMG_HOSTS.has(host)) return true;
      return SAFE_IMG_SUFFIXES.some((s) => host.endsWith(s));
    } catch {
      return false;
    }
  }

  function proxyImgUrl(rawUrl) {
    if (!isYouTubeImageUrl(rawUrl)) return rawUrl;
    return '/api/yutustore/image?url=' + encodeURIComponent(rawUrl);
  }

  function rewriteChannelImages(ch) {
    if (!ch || typeof ch !== 'object') return ch;
    const next = { ...ch };
    if (next.thumb) next.thumb = proxyImgUrl(next.thumb);
    if (Array.isArray(next.videos)) {
      next.videos = next.videos.map((v) =>
        v && typeof v === 'object' ? { ...v, thumb: proxyImgUrl(v.thumb) } : v
      );
    }
    return next;
  }

  function rewriteStoredChannelIfNeeded() {
    try {
      const raw = localStorage.getItem('savedChannel');
      if (!raw) return;
      const parsed = JSON.parse(raw);
      const rewritten = rewriteChannelImages(parsed);
      const serialized = JSON.stringify(rewritten);
      if (serialized !== raw) {
        localStorage.setItem('savedChannel', serialized);
        window.dispatchEvent(new CustomEvent('channelupdated'));
      }
    } catch {}
  }

  function applyTheme(theme) {
    if (!VALID_THEMES.has(theme)) return;
    document.documentElement.dataset.theme = theme;
    try {
      localStorage.setItem('theme', theme);
    } catch {}
  }

  function hideStatusBarForEmbed() {
    const bar = document.getElementById('statusBar');
    if (bar) bar.style.display = 'none';
    if (document.body) {
      document.body.style.paddingTop = '42px';
    }
  }

  function getCurrentPageName() {
    const path = window.location.pathname.toLowerCase();
    if (path.includes('content')) return 'content';
    if (path.includes('analytics')) return 'analytics';
    if (path.includes('community')) return 'community';
    if (path.includes('earn')) return 'earn';
    return 'dashboard';
  }

  function getAddedCount() {
    try {
      return Number(sessionStorage.getItem(COUNT_KEY) || '0') || 0;
    } catch {
      return 0;
    }
  }

  function bumpAddedCount() {
    const next = getAddedCount() + 1;
    try {
      sessionStorage.setItem(COUNT_KEY, String(next));
    } catch {}
    if (countBadgeEl) countBadgeEl.textContent = 'Added: ' + next;
    return next;
  }

  function getCurrentChannelSummary() {
    try {
      const saved = JSON.parse(localStorage.getItem('savedChannel') || 'null');
      if (!saved) return null;
      return {
        id: saved.id || '',
        title: saved.title || 'YouTube Channel',
        customUrl: saved.customUrl || '',
        subs: saved.subs ?? null,
        hidden: Boolean(saved.hidden),
        views: saved.views ?? 0,
        videoCount: Array.isArray(saved.videos) ? saved.videos.length : saved.videoCount || 0,
      };
    } catch {
      return null;
    }
  }

  function notifyParent(targetOrigin, payload) {
    if (window.parent && window.parent !== window) {
      window.parent.postMessage(payload, getReplyOrigin(targetOrigin));
    }
  }

  function showToast(text, isError) {
    const existing = document.getElementById('studioBridgeToast');
    if (existing) existing.remove();
    const t = document.createElement('div');
    t.id = 'studioBridgeToast';
    t.textContent = text;
    t.style.cssText =
      'position:fixed;top:46px;left:50%;transform:translateX(-50%);z-index:2147483647;' +
      'padding:7px 14px;border-radius:999px;font:600 12px/1.2 -apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif;' +
      'color:#fff;box-shadow:0 6px 18px rgba(0,0,0,0.28);pointer-events:none;white-space:nowrap;' +
      'background:' + (isError ? '#e62117' : '#107516') + ';';
    document.body.appendChild(t);
    setTimeout(() => t.remove(), 2200);
  }

  async function loadChannelByQuery(query) {
    const cleaned = String(query || '').trim();
    if (!cleaned || cleaned.length > 200) {
      throw new Error('Please provide a valid channel name, @handle, or URL.');
    }
    const res = await fetch('/api/yutustore/channel?q=' + encodeURIComponent(cleaned));
    const data = await res.json();
    if (!res.ok) {
      throw new Error(data?.error?.message || 'Unable to load channel.');
    }
    const ch = rewriteChannelImages(data.channel);
    if (ch) {
      try {
        localStorage.setItem('savedChannel', JSON.stringify(ch));
      } catch {}
      window.dispatchEvent(new CustomEvent('channelupdated'));
    }
    return ch;
  }

  async function captureLiveScreen() {
    if (!window.htmlToImage || typeof window.htmlToImage.toPng !== 'function') {
      throw new Error('Screenshot engine is still loading, try again in a second.');
    }

    const wasDesignOn = document.designMode === 'on';
    const hiddenNodes = [];
    const hideTemp = (el) => {
      if (!el) return;
      hiddenNodes.push({ el, prev: el.style.visibility });
      el.style.visibility = 'hidden';
    };

    try {
      // Turn off designMode briefly so carets/edit dots disappear in the final PNG
      if (wasDesignOn) {
        document.designMode = 'off';
        if (window.getSelection) window.getSelection().removeAllRanges();
      }
      hideTemp(toolbarEl);
      hideTemp(document.getElementById('studioBridgeToast'));
      document.querySelectorAll('.edit-dots-group').forEach(hideTemp);

      await new Promise((r) => setTimeout(r, 120));

      const isDark =
        document.documentElement.dataset.theme === 'dark' ||
        (!document.documentElement.dataset.theme &&
          window.matchMedia &&
          window.matchMedia('(prefers-color-scheme: dark)').matches);

      const dataUrl = await window.htmlToImage.toPng(document.body, {
        cacheBust: true,
        pixelRatio: 2,
        backgroundColor: isDark ? '#0f0f0f' : '#ffffff',
        fontEmbedCSS: '',
        filter: (node) => {
          if (!node || !node.id) return true;
          return node.id !== 'studioEmbedToolbar' && node.id !== 'studioBridgeToast';
        },
      });

      const page = getCurrentPageName();
      const theme = isDark ? 'dark' : 'light';
      return {
        page,
        theme,
        width: document.body.clientWidth * 2,
        height: document.body.clientHeight * 2,
        mimeType: 'image/png',
        dataUrl,
        channel: getCurrentChannelSummary(),
        capturedAt: new Date().toISOString(),
      };
    } finally {
      for (const item of hiddenNodes) {
        item.el.style.visibility = item.prev;
      }
      if (wasDesignOn) {
        document.designMode = 'on';
      }
    }
  }

  function downloadDataUrl(dataUrl, filename) {
    const a = document.createElement('a');
    a.href = dataUrl;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
  }

  function updateEditBtnState() {
    if (!editBtnEl) return;
    const isOn = document.designMode === 'on';
    editBtnEl.textContent = isOn ? 'Edit: ON' : 'Edit';
    editBtnEl.style.background = isOn ? '#e62117' : '#2a2d35';
  }

  function preserveEmbedOnNavLinks() {
    const params = new URLSearchParams(window.location.search);
    if (params.get('embed') !== '1') return;
    document.querySelectorAll('nav a[href]').forEach((a) => {
      const href = a.getAttribute('href');
      if (!href || !href.endsWith('.html')) return;
      const u = new URL(href, window.location.origin);
      u.searchParams.set('embed', '1');
      if (params.get('theme') && VALID_THEMES.has(params.get('theme'))) {
        u.searchParams.set('theme', params.get('theme'));
      }
      a.setAttribute('href', u.pathname + u.search);
    });
  }

  function mountEmbedToolbar() {
    if (toolbarEl) return;
    const bar = document.createElement('div');
    bar.id = 'studioEmbedToolbar';
    bar.style.cssText =
      'position:fixed;top:0;left:0;right:0;height:38px;z-index:2147483646;' +
      'display:flex;align-items:center;justify-content:space-between;gap:6px;padding:0 8px;' +
      'background:#111318;color:#fff;border-bottom:1px solid #2b2f38;' +
      'font:600 12px/1 -apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif;';

    const left = document.createElement('div');
    left.style.cssText = 'display:flex;align-items:center;gap:6px;';

    const editBtn = document.createElement('button');
    editBtn.type = 'button';
    editBtn.textContent = 'Edit';
    editBtn.style.cssText =
      'border:0;border-radius:7px;padding:6px 10px;background:#2a2d35;color:#fff;font:600 11.5px/1 inherit;cursor:pointer;';
    editBtn.addEventListener('click', () => {
      document.designMode = document.designMode === 'on' ? 'off' : 'on';
      updateEditBtnState();
    });
    editBtnEl = editBtn;

    const countBadge = document.createElement('span');
    countBadge.textContent = 'Added: ' + getAddedCount();
    countBadge.style.cssText = 'color:#9ca3af;font-size:11px;font-weight:500;';
    countBadgeEl = countBadge;

    left.append(editBtn, countBadge);

    const captureBtn = document.createElement('button');
    captureBtn.type = 'button';
    captureBtn.textContent = 'Screenshot & Add';
    captureBtn.style.cssText =
      'border:0;border-radius:7px;padding:6px 12px;background:#107516;color:#fff;font:600 11.5px/1 inherit;cursor:pointer;white-space:nowrap;';
    captureBtnEl = captureBtn;

    captureBtn.addEventListener('click', async () => {
      if (captureBtn.disabled) return;
      captureBtn.disabled = true;
      const oldText = captureBtn.textContent;
      captureBtn.textContent = 'Capturing...';
      try {
        const result = await captureLiveScreen();
        if (window.parent && window.parent !== window) {
          notifyParent(null, { type: 'STUDIO_SCREENSHOT_ADDED', ...result });
          const total = bumpAddedCount();
          showToast('Screenshot added! (' + total + ')', false);
        } else {
          const safeName = String(result.channel?.title || 'studio')
            .toLowerCase()
            .replace(/[^a-z0-9]+/g, '-')
            .replace(/^-|-$/g, '') || 'studio';
          downloadDataUrl(result.dataUrl, safeName + '-' + result.page + '-' + result.theme + '.png');
          showToast('PNG downloaded!', false);
        }
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Capture failed', true);
      } finally {
        captureBtn.disabled = false;
        captureBtn.textContent = oldText;
      }
    });

    bar.append(left, captureBtn);
    document.body.appendChild(bar);
    toolbarEl = bar;
    updateEditBtnState();
    setInterval(updateEditBtnState, 400);
  }

  async function initFromQueryParams() {
    rewriteStoredChannelIfNeeded();
    const params = new URLSearchParams(window.location.search);
    const theme = params.get('theme');
    if (theme && VALID_THEMES.has(theme)) {
      applyTheme(theme);
    }

    const isEmbed = params.get('embed') === '1' || window.parent !== window;
    if (isEmbed && !window.location.pathname.includes('channel.html')) {
      hideStatusBarForEmbed();
      mountEmbedToolbar();
      preserveEmbedOnNavLinks();
    }

    const channelQuery = params.get('channel') || params.get('q');
    if (channelQuery) {
      try {
        const ch = await loadChannelByQuery(channelQuery);
        notifyParent(null, {
          type: 'STUDIO_CHANNEL_LOADED',
          channel: ch,
          page: getCurrentPageName(),
        });
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Failed to load channel', true);
        notifyParent(null, {
          type: 'STUDIO_ERROR',
          message: err instanceof Error ? err.message : 'Failed to load channel',
        });
      }
    }
  }

  window.addEventListener('message', async (event) => {
    const msg = event.data;
    if (!msg || typeof msg !== 'object' || typeof msg.type !== 'string') return;
    if (!msg.type.startsWith('STUDIO_')) return;

    if (Array.isArray(allowedOrigins) && allowedOrigins.length > 0 && !isTrustedOrigin(event.origin)) {
      return;
    }

    const replyOrigin = getReplyOrigin(event.origin);
    const reply = (payload) => {
      if (event.source && typeof event.source.postMessage === 'function') {
        event.source.postMessage({ ...payload, requestId: msg.requestId || null }, replyOrigin);
      }
    };

    try {
      if (msg.type === 'STUDIO_PING') {
        reply({
          type: 'STUDIO_PONG',
          pages: Object.keys(PAGE_TO_FILE),
          currentPage: getCurrentPageName(),
          liveCaptureSupported: Boolean(window.htmlToImage),
        });
        return;
      }

      if (msg.type === 'STUDIO_LOAD_CHANNEL') {
        if (msg.theme && VALID_THEMES.has(msg.theme)) {
          applyTheme(msg.theme);
        }
        const ch = await loadChannelByQuery(msg.query || msg.channel);
        const targetPage = VALID_PAGES.has(msg.page) ? msg.page : getCurrentPageName();
        if (targetPage !== getCurrentPageName() && PAGE_TO_FILE[targetPage]) {
          const nextParams = new URLSearchParams();
          if (msg.theme && VALID_THEMES.has(msg.theme)) nextParams.set('theme', msg.theme);
          nextParams.set('embed', '1');
          window.location.href = '/' + PAGE_TO_FILE[targetPage] + '?' + nextParams.toString();
          return;
        }
        reply({ type: 'STUDIO_CHANNEL_LOADED', channel: ch, page: targetPage });
        return;
      }

      if (msg.type === 'STUDIO_CAPTURE_LIVE') {
        if (msg.theme && VALID_THEMES.has(msg.theme)) {
          applyTheme(msg.theme);
        }
        const result = await captureLiveScreen();
        bumpAddedCount();
        showToast('Screenshot sent to YutuStore!', false);
        reply({ type: 'STUDIO_SCREENSHOT_READY', ...result });
        reply({ type: 'STUDIO_SCREENSHOT_ADDED', ...result });
        return;
      }

      if (msg.type === 'STUDIO_CAPTURE_SCREENSHOT') {
        const query = String(msg.query || msg.channel || '').trim();
        const page = VALID_PAGES.has(msg.page) ? msg.page : getCurrentPageName();
        const theme = VALID_THEMES.has(msg.theme)
          ? msg.theme
          : document.documentElement.dataset.theme === 'dark'
          ? 'dark'
          : 'light';
        const width = Math.min(1080, Math.max(360, Number(msg.width) || 720));

        let finalQuery = query;
        if (!finalQuery) {
          const summary = getCurrentChannelSummary();
          if (summary && (summary.id || summary.title)) finalQuery = summary.id || summary.title;
        }
        if (!finalQuery) {
          throw new Error('No channel loaded. Pass query in STUDIO_CAPTURE_SCREENSHOT.');
        }

        const res = await fetch('/api/yutustore/screenshot', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ query: finalQuery, page, theme, width, format: 'json' }),
        });
        const payload = await res.json();
        if (!res.ok) {
          throw new Error(payload?.error?.message || 'Screenshot capture failed.');
        }
        reply({
          type: 'STUDIO_SCREENSHOT_READY',
          page: payload.page,
          theme: payload.theme,
          width: payload.width,
          mimeType: payload.mimeType,
          dataUrl: payload.dataUrl,
          channel: payload.channel,
        });
      }
    } catch (err) {
      reply({
        type: 'STUDIO_ERROR',
        message: err instanceof Error ? err.message : 'Unexpected bridge error',
      });
    }
  });

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', initFromQueryParams);
  } else {
    initFromQueryParams();
  }
})();
