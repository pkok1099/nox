package com.onlasdan.nox.webview

import android.util.Base64

/** Duplicated string literals extracted as constants. */
internal const val PERMISSION_LABEL_BLOCKED = "Blocked"
internal const val RESOURCE_TYPE_IMAGE_LABEL = "Image"
internal const val NOX_TOKEN_PLACEHOLDER = "__NOX_TOKEN__"
internal const val ABOUT_BLANK_URL = "about:blank"
internal const val HTTPS_SCHEME_PREFIX = "https://"
internal const val MIME_TYPE_IMAGE_GIF = "image/gif"
internal const val MIME_TYPE_TEXT_CSS = "text/css"
internal const val CHARSET_UTF_8_LOWER = "utf-8"

internal const val HTTP_OK = 200
internal const val HTTP_NO_CONTENT = 204
internal const val BRIDGE_TOKEN_LENGTH = 16
internal const val SCROLL_DIRECTION_THRESHOLD_PX = 16
internal const val CLEANUP_DELAY_MS = 2500L
internal const val MAX_COSMETIC_SELECTORS = 250
internal const val RELOAD_DELAY_MS = 180L
internal const val CACHE_MODE_RESTORE_DELAY_MS = 400L
internal const val MAX_PROXY_PORT = 65_535
internal const val THUMBNAIL_SCALE = 0.25f
internal const val MIN_THUMBNAIL_DIMENSION_PX = 48
internal const val MAX_THUMBNAIL_WIDTH_PX = 360
internal const val MAX_THUMBNAIL_HEIGHT_PX = 480
internal val EMPTY_BYTES = ByteArray(0)
internal val TRANSPARENT_GIF_BYTES =
    Base64.decode("R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7", Base64.DEFAULT)
internal val BLOCKED_JS_BYTES = "/* blocked by Nox */".toByteArray(Charsets.UTF_8)
internal val BLOCKED_JSON_BYTES = "{}".toByteArray(Charsets.UTF_8)
internal val VIDEO_EXTENSIONS = listOf(".mp4", ".m3u8", ".webm", ".mpd")
internal val AUDIO_EXTENSIONS = listOf(".mp3", ".m4a", ".ogg", ".wav")
internal val IMAGE_EXTENSIONS = listOf(".png", ".jpg", ".jpeg", ".webp", ".gif", ".svg", ".ico")
internal val FONT_EXTENSIONS = listOf(".woff", ".woff2", ".ttf")
internal val LONG_PRESS_INSPECT_JS =
    """
    (function() {
      try {
        var el = document.elementFromPoint(__NOX_CSS_X__, __NOX_CSS_Y__);
        if (!el) return null;
        var a = el.closest ? el.closest('a[href]') : null;
        var img = (el.tagName === 'IMG') ? el : (el.closest ? el.closest('img') : null);
        var media = (el.tagName === 'VIDEO' || el.tagName === 'AUDIO') ? el : (el.closest ? el.closest('video,audio') : null);
        var href = a ? (a.href || a.getAttribute('href') || '') : '';
        var imgSrc = img ? (img.currentSrc || img.src || '') : '';
        var mediaSrc = media ? (media.currentSrc || media.src || '') : '';
        var txt = '';
        if (a && a.innerText) {
          txt = a.innerText.trim();
        } else if (img && (img.alt || img.title)) {
          txt = (img.alt || img.title || '').trim();
        } else if (el.innerText && el.tagName !== 'BODY' && el.tagName !== 'HTML') {
          txt = el.innerText.trim();
        }
        if (txt.length > 220) txt = txt.substring(0, 220);
        return JSON.stringify({
          href: href,
          img: imgSrc,
          media: mediaSrc,
          text: txt
        });
      } catch (e) {
        return null;
      }
    })();
    """.trimIndent()
internal val COSMETIC_AD_RULES_JS =
    """
    (function(){
      var cssText = __NOX_CSS__;
      function ensureStyle() {
        var root = document.head || document.documentElement;
        if (!root) return false;
        var styleEl = document.getElementById('nox-adblock-css');
        if (!styleEl) {
          styleEl = document.createElement('style');
          styleEl.id = 'nox-adblock-css';
          root.appendChild(styleEl);
        }
        if (styleEl.textContent !== cssText) {
          styleEl.textContent = cssText;
        }
        return true;
      }
      ensureStyle();
      if (!window.__noxCosmeticObserverInstalled && document.documentElement) {
        window.__noxCosmeticObserverInstalled = true;
        var combined = __NOX_COMBINED_SELECTOR__;
        var scheduled = false;
        function hideDynamic() {
          scheduled = false;
          ensureStyle();
          if (!combined) return;
          try {
            var nodes = document.querySelectorAll(combined);
            for (var i = 0; i < nodes.length; i++) {
              nodes[i].style.setProperty('display', 'none', 'important');
              nodes[i].style.setProperty('visibility', 'hidden', 'important');
            }
          } catch (e) {}
        }
        var observer = new MutationObserver(function() {
          if (!scheduled) {
            scheduled = true;
            (window.requestAnimationFrame || setTimeout)(hideDynamic, 16);
          }
        });
        observer.observe(document.documentElement, { childList: true, subtree: true });
      }
    })();
    """.trimIndent()
internal val YOUTUBE_AD_SKIPPER_JS =
    """
    (function(){
      if (window.__noxYtAdSkipperInstalled) return;
      window.__noxYtAdSkipperInstalled = true;
      var wasMutedBeforeAd = null;
      function trySkipYouTubeAd() {
        var player = document.querySelector('#movie_player, .html5-video-player');
        var video = player ? player.querySelector('video') : document.querySelector('video');
        var isAd = player && (player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting'));
        if (!isAd) {
          if (wasMutedBeforeAd !== null && video) {
            video.muted = wasMutedBeforeAd;
            if (video.playbackRate > 2) video.playbackRate = 1;
            wasMutedBeforeAd = null;
          }
          return;
        }
        var skipSelectors = [
          '.ytp-skip-ad-button',
          '.ytp-ad-skip-button',
          '.ytp-ad-skip-button-modern',
          '.ytp-ad-skip-button-slot button'
        ];
        for (var i = 0; i < skipSelectors.length; i++) {
          var btn = document.querySelector(skipSelectors[i]);
          if (btn && btn.offsetParent !== null) {
            btn.click();
            return;
          }
        }
        if (video) {
          if (wasMutedBeforeAd === null) {
            wasMutedBeforeAd = video.muted;
          }
          video.muted = true;
          if (isFinite(video.duration) && video.duration > 0 && video.currentTime < video.duration - 0.15) {
            video.currentTime = video.duration - 0.05;
          } else {
            video.playbackRate = 16;
          }
        }
      }
      var root = document.body || document.documentElement;
      if (root) {
        var obs = new MutationObserver(function() { trySkipYouTubeAd(); });
        obs.observe(root, { childList: true, subtree: true, attributes: true, attributeFilter: ['class'] });
      }
      setInterval(trySkipYouTubeAd, 500);
      trySkipYouTubeAd();
    })();
    """.trimIndent()
internal val PASSWORD_CAPTURE_HOOK_JS =
    """
    (function(){
      if (window.__noxPwHooked) return;
      window.__noxPwHooked = true;
      var noxToken = '__NOX_TOKEN__';
      document.addEventListener('submit', function(ev){
        try {
          var form = ev.target;
          if (!form || !form.querySelector) return;
          var pwInput = form.querySelector('input[type="password"]');
          if (!pwInput || !pwInput.value) return;
          var userInput = form.querySelector('input[type="email"], input[type="text"], input[name*="user" i], input[name*="mail" i], input[name*="login" i]');
          var username = userInput ? (userInput.value || '') : '';
          if (window.NoxBridge && window.NoxBridge.onFormCredentials) {
            window.NoxBridge.onFormCredentials(noxToken, location.href, username, pwInput.value);
          }
        } catch(e){}
      }, true);
    })();
    """.trimIndent()
internal val DOM_MEDIA_SCAN_JS =
    """
    (function(){
      try {
        var noxToken = '__NOX_TOKEN__';
        var items = [];
        var seen = {};
        function push(url, kind, title){
          if (!url || !/^https?:\/\//i.test(url) || seen[url]) return;
          seen[url] = true;
          items.push({url: url, kind: kind, title: (title || '').slice(0, 80)});
        }
        document.querySelectorAll('video, video source').forEach(function(el){
          push(el.currentSrc || el.src, 'video', document.title);
        });
        document.querySelectorAll('audio, audio source').forEach(function(el){
          push(el.currentSrc || el.src, 'audio', document.title);
        });
        Array.from(document.querySelectorAll('img')).slice(0, 40).forEach(function(el){
          if ((el.naturalWidth || el.width || 0) >= 120) {
            push(el.currentSrc || el.src, 'image', el.alt || '');
          }
        });
        if (items.length && window.NoxBridge && window.NoxBridge.onDomMediaBatch) {
          window.NoxBridge.onDomMediaBatch(noxToken, JSON.stringify(items));
        }
      } catch(e){}
    })();
    """.trimIndent()
internal val MARK_AS_AD_PICKER_JS =
    """
    (function(){
      if (window.__noxAdPickerCleanup) { window.__noxAdPickerCleanup(); return; }
      var noxToken = '__NOX_TOKEN__';
      var banner = document.createElement('div');
      banner.id = 'nox-adpicker-banner';
      banner.textContent = 'Ketuk elemen iklan untuk diblokir · Ketuk sini untuk batal';
      banner.style.cssText = 'position:fixed;top:12px;left:12px;right:12px;z-index:2147483647;background:#111315;color:#fff;padding:12px 16px;border-radius:12px;font:600 13px sans-serif;text-align:center;box-shadow:0 8px 24px rgba(0,0,0,.45);border:1px solid #3B82F6;';
      document.documentElement.appendChild(banner);
      function buildSelector(el){
        if (el.id) return '#' + CSS.escape(el.id);
        var cls = Array.from(el.classList || []).filter(function(c){ return c && c.length < 40; }).slice(0, 2);
        if (cls.length) return el.tagName.toLowerCase() + '.' + cls.map(CSS.escape).join('.');
        return el.tagName.toLowerCase();
      }
      function onClick(ev){
        if (ev.target === banner) { cleanup(); ev.preventDefault(); ev.stopPropagation(); return; }
        ev.preventDefault();
        ev.stopPropagation();
        var el = ev.target;
        if (el && el !== document.body && el !== document.documentElement) {
          var sel = buildSelector(el);
          el.style.setProperty('display', 'none', 'important');
          if (window.NoxBridge && window.NoxBridge.onMarkAdSelector) {
            window.NoxBridge.onMarkAdSelector(noxToken, location.hostname, sel);
          }
        }
        cleanup();
      }
      function cleanup(){
        document.removeEventListener('click', onClick, true);
        if (banner && banner.parentNode) banner.parentNode.removeChild(banner);
        window.__noxAdPickerCleanup = null;
      }
      window.__noxAdPickerCleanup = cleanup;
      document.addEventListener('click', onClick, true);
    })();
    """.trimIndent()
internal val NIGHT_MODE_OFF_JS =
    """
    (function(){
      var old = document.getElementById('nox-night-style');
      if (old) old.remove();
      var root = document.documentElement;
      if (root) {
        root.style.colorScheme = '';
      }
    })();
    """.trimIndent()

// Do NOT set `root.style.colorScheme = 'dark'` or inject `filter: invert(...)`:
// forcing `colorScheme = 'dark'` tricks WebView ALGORITHMIC_DARKENING into
// thinking light-only pages (like Google reCAPTCHA / unusual traffic) already
// handle dark mode, leaving dark-gray text on a dark background.
// Let native ALGORITHMIC_DARKENING / FORCE_DARK darken pages cleanly.
internal val NIGHT_MODE_ON_JS =
    """
    (function(){
      var old = document.getElementById('nox-night-style');
      if (old) old.remove();
      var root = document.documentElement;
      if (root && root.style.colorScheme === 'dark') {
        root.style.colorScheme = '';
      }
    })();
    """.trimIndent()
internal val BLOCKED_RESPONSE_HEADERS =
    mapOf(
        "Access-Control-Allow-Origin" to "*",
        "Cache-Control" to "max-age=300",
    )

/** Returns whether a URL scheme is plain or secure HTTP. */
internal fun isHttpScheme(scheme: String?): Boolean = scheme == "http" || scheme == "https"
