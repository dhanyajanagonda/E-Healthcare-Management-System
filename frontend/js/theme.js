// Theme engine: light / dark / auto mode + accent color themes.
// Loaded in <head> of every page so the theme is applied before the page paints (no flash).
(function () {
  var KEY_MODE = 'eh_mode', KEY_ACCENT = 'eh_accent';
  var root = document.documentElement;
  var mq = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;

  function get(k) { try { return localStorage.getItem(k); } catch (e) { return null; } }
  function set(k, v) { try { localStorage.setItem(k, v); } catch (e) { /* ignore */ } }

  // Each role gets its own default color until the user picks one.
  function defaultAccent() {
    var p = location.pathname;
    if (p.indexOf('/doctor/') > -1) return 'blue';
    if (p.indexOf('/admin/') > -1) return 'purple';
    return 'teal';
  }

  function updateUI() {
    var mode = get(KEY_MODE) || 'light';
    var accent = root.getAttribute('data-accent');
    document.querySelectorAll('[data-mode]').forEach(function (b) { b.classList.toggle('active', b.getAttribute('data-mode') === mode); });
    document.querySelectorAll('[data-pick]').forEach(function (b) { b.classList.toggle('active', b.getAttribute('data-pick') === accent); });
    var icon = document.getElementById('modeIcon');
    if (icon) icon.className = 'bi ' + (root.getAttribute('data-bs-theme') === 'dark' ? 'bi-sun-fill' : 'bi-moon-stars-fill');
  }

  function apply() {
    var mode = get(KEY_MODE) || 'light';
    var dark = mode === 'dark' || (mode === 'auto' && mq && mq.matches);
    root.setAttribute('data-bs-theme', dark ? 'dark' : 'light');
    root.setAttribute('data-accent', get(KEY_ACCENT) || defaultAccent());
    updateUI();
    try { window.dispatchEvent(new Event('themechange')); } catch (e) { /* ignore */ }
  }

  window.setMode = function (m) { set(KEY_MODE, m); apply(); };
  window.setAccent = function (a) { set(KEY_ACCENT, a); apply(); };
  window.toggleMode = function () { window.setMode(root.getAttribute('data-bs-theme') === 'dark' ? 'light' : 'dark'); };
  window.ThemeUI = { update: updateUI };

  if (mq) { if (mq.addEventListener) mq.addEventListener('change', apply); else if (mq.addListener) mq.addListener(apply); }
  apply();
})();
