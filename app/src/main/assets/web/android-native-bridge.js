(function () {
  if (window.__android218BridgeReady) return;
  window.__android218BridgeReady = true;

  // 1. Native Android visual & touch feel CSS + safe-area insets
  var style = document.createElement('style');
  style.id = 'android-218fs-native-style';
  style.textContent = [
    ':root { --android-sat: 0px; --android-sab: 0px; }',
    'html, body { overscroll-behavior: none !important; -webkit-tap-highlight-color: transparent !important; touch-action: manipulation; }',
    '*:not(input):not(textarea):not([contenteditable="true"]) { -webkit-user-select: none !important; user-select: none !important; -webkit-touch-callout: none !important; }',
    '::-webkit-scrollbar { width: 0 !important; height: 0 !important; display: none !important; }',
    '#topbar { padding-top: max(6px, var(--android-sat)) !important; }',
    '#battle-hud { padding-bottom: max(8px, var(--android-sab)) !important; }',
    '.screen-layer { padding-top: max(12px, var(--android-sat)); padding-bottom: max(12px, var(--android-sab)); }'
  ].join('\n');
  (document.head || document.documentElement).appendChild(style);

  window.__setAndroidInsets = function (topPx, bottomPx) {
    var root = document.documentElement;
    if (!root) return;
    root.style.setProperty('--android-sat', Math.max(0, Number(topPx) || 0) + 'px');
    root.style.setProperty('--android-sab', Math.max(0, Number(bottomPx) || 0) + 'px');
  };

  // 2. Immersive fullscreen bridge (replaces browser requestFullscreen that throws in WebView)
  var immersiveActive = false;
  function updateImmersiveLabels() {
    var btn1 = document.getElementById('btn-fullscreen');
    var btn2 = document.getElementById('btn-settings-fullscreen');
    if (btn1) btn1.textContent = immersiveActive ? '⛶ 離開沉浸' : '⛶ 全螢幕';
    if (btn2) btn2.textContent = immersiveActive ? '⛶ 離開沉浸全螢幕' : '⛶ 切換沉浸全螢幕';
  }
  window.__onAndroidImmersiveChanged = function (active) {
    immersiveActive = Boolean(active);
    updateImmersiveLabels();
  };

  document.addEventListener('click', function (ev) {
    var target = ev.target && ev.target.closest ? ev.target.closest('#btn-fullscreen, #btn-settings-fullscreen') : null;
    if (!target) return;
    if (window.Android218 && typeof window.Android218.toggleImmersive === 'function') {
      ev.preventDefault();
      ev.stopImmediatePropagation();
      window.Android218.toggleImmersive();
    }
  }, true);

  // 3. Haptic feedback: standard tap + scene-aware waveforms
  function sendHaptic(type) {
    if (window.Android218 && typeof window.Android218.haptic === 'function') {
      window.Android218.haptic(type || 'light');
    }
  }

  document.addEventListener('pointerdown', function (ev) {
    var btn = ev.target && ev.target.closest ? ev.target.closest('.btn-arcade, button, [data-close]') : null;
    if (!btn) return;
    sendHaptic('light');
  }, { passive: true });

  // Scene-aware DOM watchers (Boss warning, Level-up, Treasure, Gacha UR/SSR, Victory, Player Hurt, Event Reward)
  var prevVisible = {};
  var prevHpVal = null;
  var lastHurtHapticAt = 0;

  function checkVisible(id) {
    var el = document.getElementById(id);
    return Boolean(el && !el.classList.contains('hidden'));
  }

  function pollSceneHaptics() {
    if (!window.Android218) return;

    var bossWarnNow = checkVisible('boss-warning-banner');
    if (bossWarnNow && !prevVisible.bossWarn) sendHaptic('boss_warning');
    prevVisible.bossWarn = bossWarnNow;

    var bossBarNow = checkVisible('hud-boss-bar-wrap');
    if (bossBarNow && !prevVisible.bossBar && !bossWarnNow) sendHaptic('boss_warning');
    prevVisible.bossBar = bossBarNow;

    var lvlNow = checkVisible('scr-levelup');
    if (lvlNow && !prevVisible.lvl) sendHaptic('level_up');
    prevVisible.lvl = lvlNow;

    var treasureNow = checkVisible('scr-treasure');
    if (treasureNow && !prevVisible.treasure) sendHaptic('event_reward');
    prevVisible.treasure = treasureNow;

    var gachaNow = checkVisible('scr-gacha-summary');
    if (gachaNow && !prevVisible.gacha) {
      var gEl = document.getElementById('scr-gacha-summary');
      var txt = (gEl && gEl.textContent) || '';
      if (txt.indexOf('UR') >= 0 || txt.indexOf('NEW!') >= 0) {
        sendHaptic('gacha_ur');
      } else if (txt.indexOf('SSR') >= 0) {
        sendHaptic('gacha_ssr');
      } else {
        sendHaptic('event_reward');
      }
    }
    prevVisible.gacha = gachaNow;

    var overNow = checkVisible('scr-over');
    if (overNow && !prevVisible.over) {
      var titleEl = document.getElementById('over-title');
      var overText = (titleEl && titleEl.textContent) || '';
      if (overText.indexOf('勝利') >= 0 || overText.indexOf('通關') >= 0 || overText.indexOf('完成') >= 0) {
        sendHaptic('victory');
      } else {
        sendHaptic('hurt');
      }
    }
    prevVisible.over = overNow;

    // Detect player HP drop in battle for tactile hurt feedback
    var inBattleHud = checkVisible('battle-hud') && !lvlNow && !overNow && !checkVisible('scr-pause');
    if (inBattleHud) {
      var hpEl = document.getElementById('hud-hp-text');
      if (hpEl) {
        var curHp = parseInt((hpEl.textContent || '').split('/')[0], 10);
        if (!isNaN(curHp)) {
          if (prevHpVal !== null && curHp < prevHpVal) {
            var now = Date.now();
            if (now - lastHurtHapticAt > 360) {
              lastHurtHapticAt = now;
              sendHaptic('hurt');
            }
          }
          prevHpVal = curHp;
        }
      }
    } else {
      prevHpVal = null;
    }
  }

  // Reward claim haptic when clicking Xmas quest claim or supply box buttons
  document.addEventListener('click', function (ev) {
    var claimBtn = ev.target && ev.target.closest ? ev.target.closest('[data-xmas-claim], #btn-xmas-supply-box, #btn-claim-all-quests') : null;
    if (claimBtn) {
      sendHaptic('event_reward');
    }
  }, true);

  setInterval(pollSceneHaptics, 140);

  // 4. Native Android Share Sheet integration
  if (typeof navigator !== 'undefined') {
    var nativeShareFn = function (data) {
      try {
        if (window.Android218 && typeof window.Android218.shareText === 'function') {
          var title = (data && data.title) ? String(data.title) : '218 家族倖存者';
          var parts = [];
          if (data && data.text) parts.push(String(data.text));
          if (data && data.url) parts.push(String(data.url));
          window.Android218.shareText(title, parts.join('\n') || '來挑戰 218FS 218 家族倖存者！');
          return Promise.resolve();
        }
      } catch (_) {}
      return Promise.reject(new Error('Share unavailable'));
    };
    try {
      Object.defineProperty(navigator, 'share', {
        configurable: true,
        writable: true,
        value: nativeShareFn
      });
    } catch (_) {
      navigator.share = nativeShareFn;
    }
  }

  // 5. Sync save data & battle awake state with Kotlin layer
  var SAVE_KEY = '218-family-survivor-save-v2';
  var lastSyncedSaveStr = '';
  var lastBattleActive = null;

  function syncStateToNative(force) {
    if (!window.Android218) return;
    try {
      var hud = document.getElementById('battle-hud');
      var pause = document.getElementById('scr-pause');
      var over = document.getElementById('scr-over');
      var lvl = document.getElementById('scr-levelup');
      var inBattle = Boolean(
        hud && !hud.classList.contains('hidden') &&
        (!pause || pause.classList.contains('hidden')) &&
        (!over || over.classList.contains('hidden')) &&
        (!lvl || lvl.classList.contains('hidden'))
      );
      if (inBattle !== lastBattleActive) {
        lastBattleActive = inBattle;
        if (typeof window.Android218.setBattleActive === 'function') {
          window.Android218.setBattleActive(inBattle);
        }
      }
    } catch (_) {}

    try {
      var raw = localStorage.getItem(SAVE_KEY) || '';
      if (raw && (force || raw !== lastSyncedSaveStr)) {
        lastSyncedSaveStr = raw;
        if (typeof window.Android218.onSaveUpdated === 'function') {
          window.Android218.onSaveUpdated(raw);
        }
      }
    } catch (_) {}
  }

  try {
    var origSetItem = Storage.prototype.setItem;
    Storage.prototype.setItem = function (k, v) {
      origSetItem.apply(this, arguments);
      if (k === SAVE_KEY) {
        setTimeout(function () { syncStateToNative(false); }, 120);
      }
    };
  } catch (_) {}

  setInterval(function () { syncStateToNative(false); }, 2500);
  window.addEventListener('load', function () {
    setTimeout(function () { syncStateToNative(true); }, 800);
  });

  // 6. Export / Import helpers for Native App Console
  window.__androidExportSave = function () {
    try {
      return localStorage.getItem(SAVE_KEY) || '';
    } catch (_) {
      return '';
    }
  };

  window.__androidImportSave = function (jsonStr) {
    try {
      var parsed = JSON.parse(String(jsonStr || ''));
      if (!parsed || typeof parsed !== 'object') return false;
      localStorage.setItem(SAVE_KEY, JSON.stringify(parsed));
      location.reload();
      return true;
    } catch (_) {
      return false;
    }
  };

  // 7. Deterministic Android Back Button traversal
  function isVisible(id) {
    var el = document.getElementById(id);
    return Boolean(el && !el.classList.contains('hidden'));
  }
  function tryClick(id) {
    var el = document.getElementById(id);
    if (el) {
      el.click();
      return true;
    }
    return false;
  }

  window.__androidHandleBack = function () {
    if (isVisible('dex-lightbox') && tryClick('dex-lightbox-close')) return 'HANDLED';
    if (isVisible('xmas-submodal') && tryClick('btn-close-xmas-submodal')) return 'HANDLED';
    if (isVisible('xmas-event-modal') && tryClick('btn-close-xmas-event')) return 'HANDLED';
    if (isVisible('scr-hero-picker') && tryClick('btn-close-hero-picker')) return 'HANDLED';
    if (isVisible('scr-gacha-summary') && tryClick('btn-close-gacha-summary')) return 'HANDLED';
    if (isVisible('scr-gacha-details') && tryClick('btn-close-gacha-details')) return 'HANDLED';
    if (isVisible('scr-player-profile') && tryClick('btn-close-player-profile')) return 'HANDLED';
    if (isVisible('scr-starter-choice') && tryClick('btn-close-starter-choice')) return 'HANDLED';

    // Check generic visible screen-layer modals with data-close buttons
    var layers = document.querySelectorAll('.screen-layer:not(.hidden)');
    for (var i = layers.length - 1; i >= 0; i--) {
      var layer = layers[i];
      if (!layer || layer.id === 'scr-menu') continue;
      if (layer.id === 'scr-pause') {
        if (tryClick('btn-resume')) return 'HANDLED';
      }
      if (layer.id === 'scr-over') {
        if (tryClick('btn-back-menu')) return 'HANDLED';
      }
      if (layer.id === 'scr-dex') {
        var detail = document.getElementById('dex-detail');
        if (detail && !detail.classList.contains('hidden') && tryClick('dex-detail-close')) return 'HANDLED';
      }
      var closeBtn = layer.querySelector('[data-close="' + layer.id + '"], [data-close]');
      if (closeBtn) {
        closeBtn.click();
        return 'HANDLED';
      }
    }

    // Check active battle pause button
    if (isVisible('btn-hud-pause') && tryClick('btn-hud-pause')) return 'HANDLED';

    return 'AT_MENU';
  };
})();
