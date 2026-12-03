// Shared helpers: formatting, toasts, navbar, route guard.
const ROOT = document.body.dataset.root || '';
const PAGE_ROLE = document.body.dataset.role || '';

function esc(s) {
  return String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}
function pad2(n) { return String(n).padStart(2, '0'); }
function todayStr() { const d = new Date(); return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate()); }
function dateStr(d) { return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate()); }
function fmtDate(d) {
  if (!d) return '-';
  const [y, m, dd] = d.split('-').map(Number);
  return new Date(y, m - 1, dd).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', weekday: 'short' });
}
function fmtTime(t) {
  if (!t) return '';
  const [h, m] = t.split(':').map(Number);
  return ((h + 11) % 12 + 1) + ':' + pad2(m) + ' ' + (h >= 12 ? 'PM' : 'AM');
}
function apptDateTime(a) { return new Date(a.date + 'T' + a.startTime + ':00'); }
function isUpcoming(a) { return (a.status === 'BOOKED' || a.status === 'CONFIRMED') && apptDateTime(a) >= new Date(); }
function initials(name) { return String(name || '?').replace(/^Dr\.?\s*/i, '').split(' ').filter(Boolean).slice(0, 2).map(w => w[0].toUpperCase()).join(''); }

const STATUS_COLORS = { BOOKED: 'primary', CONFIRMED: 'info', COMPLETED: 'success', CANCELLED: 'danger', ACTIVE: 'success', EXPIRED: 'secondary', INACTIVE: 'secondary', BLOCKED: 'danger', AVAILABLE: 'success' };
function badge(s) { return `<span class="badge text-bg-${STATUS_COLORS[s] || 'secondary'}">${esc(s)}</span>`; }

function toast(msg, type) {
  type = type || 'success';
  let c = document.getElementById('toasts');
  if (!c) { c = document.createElement('div'); c.id = 'toasts'; document.body.appendChild(c); }
  const el = document.createElement('div');
  el.className = `toast align-items-center text-bg-${type === 'error' ? 'danger' : type} border-0 show mb-2`;
  el.innerHTML = `<div class="d-flex"><div class="toast-body">${esc(msg)}</div><button type="button" class="btn-close btn-close-white me-2 m-auto" onclick="this.closest('.toast').remove()"></button></div>`;
  c.appendChild(el);
  setTimeout(() => el.remove(), 4500);
}

function busy(btn, on, text) {
  if (!btn) return;
  if (on) { btn.dataset.orig = btn.innerHTML; btn.disabled = true; btn.innerHTML = `<span class="spinner-border spinner-border-sm me-1"></span>${text || 'Please wait...'}`; }
  else { btn.disabled = false; if (btn.dataset.orig) btn.innerHTML = btn.dataset.orig; }
}

// Runs fn and shows an error toast instead of throwing.
async function run(fn) {
  try { return await fn(); } catch (e) { toast(e.message || 'Something went wrong', 'error'); return undefined; }
}

function emptyState(icon, text) { return `<div class="empty"><i class="bi bi-${icon}"></i>${esc(text)}</div>`; }

function homeFor(role) {
  return { PATIENT: 'patient/dashboard.html', DOCTOR: 'doctor/dashboard.html', ADMIN: 'admin/dashboard.html' }[role] || 'index.html';
}

function logout() { Auth.clear(); location.href = ROOT + 'login.html'; }

// ---- Subscription plan cards (shared by landing page and patient subscription page) ----
const PLAN_ICONS = [['ic-teal', 'bandaid'], ['ic-blue', 'heart-pulse'], ['ic-green', 'clipboard2-pulse'], ['ic-purple', 'award'], ['ic-orange', 'people'], ['ic-pink', 'gem']];
function sortPlans(plans) { return plans.slice().sort((a, b) => a.price - b.price); }
// "Best value" = lowest price per consultation.
function bestPlanId(plans) {
  let best = null, rate = Infinity;
  plans.forEach(p => { const r = p.price / p.consultationLimit; if (r < rate) { rate = r; best = p.id; } });
  return plans.length > 1 ? best : null;
}
function planCard(p, i, bestId, actionHtml) {
  const ic = PLAN_ICONS[i % PLAN_ICONS.length];
  const per = Math.round(p.price / p.consultationLimit);
  const validity = p.validityDays >= 365 && p.validityDays % 365 === 0 ? (p.validityDays / 365) + ' year' + (p.validityDays > 365 ? 's' : '') : p.validityDays + ' days';
  return `<div class="col-md-6 col-lg-4"><div class="card card-hover plan-card h-100 text-center p-4 ${p.id === bestId ? 'featured' : ''}">
    <div class="ic ${ic[0]} mx-auto mb-3"><i class="bi bi-${ic[1]}"></i></div>
    <h5 class="fw-bold mb-1">${esc(p.name)}</h5>
    <div class="plan-price">₹${esc(p.price)}</div>
    <div class="small text-body-secondary">≈ ₹${per} per consultation</div>
    <ul class="list-unstyled my-3 text-start d-inline-block mx-auto">
      <li class="mb-1"><i class="bi bi-check-circle-fill text-success me-2"></i>${esc(p.consultationLimit)} doctor consultation${p.consultationLimit > 1 ? 's' : ''}</li>
      <li class="mb-1"><i class="bi bi-check-circle-fill text-success me-2"></i>Valid for ${validity}</li>
      <li class="mb-1"><i class="bi bi-check-circle-fill text-success me-2"></i>All specializations</li>
      <li><i class="bi bi-check-circle-fill text-success me-2"></i>Instant activation</li>
    </ul>
    <p class="small text-body-secondary">${esc(p.description)}</p>
    ${actionHtml}
  </div></div>`;
}

function requireRole() {
  if (!PAGE_ROLE) return true;
  const u = Auth.user;
  if (!Auth.token || !u || u.role !== PAGE_ROLE) { location.href = ROOT + 'login.html'; return false; }
  return true;
}

function renderNav() {
  const host = document.getElementById('navbar');
  if (!host) return;
  const u = Auth.token ? Auth.user : null;
  const role = u ? u.role : null;
  const menus = {
    PATIENT: [['patient/dashboard.html', 'Dashboard', 'speedometer2'], ['patient/doctors.html', 'Find Doctors', 'search'], ['patient/appointments.html', 'Appointments', 'calendar-check'], ['patient/subscription.html', 'Subscription', 'credit-card-2-front'], ['patient/profile.html', 'Profile', 'person']],
    DOCTOR: [['doctor/dashboard.html', 'Dashboard', 'speedometer2'], ['doctor/appointments.html', 'Appointments', 'calendar-check'], ['doctor/slots.html', 'My Slots', 'clock'], ['doctor/profile.html', 'Profile', 'person-badge']],
    ADMIN: [['admin/dashboard.html', 'Dashboard', 'speedometer2'], ['admin/patients.html', 'Patients', 'people'], ['admin/doctors.html', 'Doctors', 'heart-pulse'], ['admin/appointments.html', 'Appointments', 'calendar-check'], ['admin/plans.html', 'Plans', 'tags'], ['admin/subscriptions.html', 'Subscriptions', 'card-checklist']]
  };
  const links = menus[role] || [['index.html', 'Home', 'house']];
  const items = links.map(l => `<li class="nav-item"><a class="nav-link ${location.pathname.endsWith(l[0]) ? 'active' : ''}" href="${ROOT}${l[0]}"><i class="bi bi-${l[2]} me-1"></i>${l[1]}</a></li>`).join('');
  const swatches = [['teal', '#0d9488'], ['blue', '#2563eb'], ['purple', '#7c3aed'], ['rose', '#e11d48'], ['orange', '#ea580c']]
    .map(s => `<button type="button" class="swatch" data-pick="${s[0]}" style="background:${s[1]}" title="${s[0][0].toUpperCase() + s[0].slice(1)}" onclick="setAccent('${s[0]}')"></button>`).join('');
  const themeControls = `
    <div class="dropdown me-2 d-inline-block">
      <button class="btn btn-sm btn-glass" data-bs-toggle="dropdown" data-bs-auto-close="outside" title="Appearance"><i class="bi bi-palette2"></i></button>
      <div class="dropdown-menu dropdown-menu-end p-3 theme-menu">
        <div class="small fw-semibold text-uppercase text-body-secondary mb-2">Mode</div>
        <div class="btn-group w-100 mb-3">
          <button type="button" class="btn btn-sm btn-outline-secondary" data-mode="light" onclick="setMode('light')"><i class="bi bi-sun me-1"></i>Light</button>
          <button type="button" class="btn btn-sm btn-outline-secondary" data-mode="dark" onclick="setMode('dark')"><i class="bi bi-moon-stars me-1"></i>Dark</button>
          <button type="button" class="btn btn-sm btn-outline-secondary" data-mode="auto" onclick="setMode('auto')"><i class="bi bi-circle-half me-1"></i>Auto</button>
        </div>
        <div class="small fw-semibold text-uppercase text-body-secondary mb-2">Color theme</div>
        <div class="d-flex gap-2">${swatches}</div>
      </div>
    </div>
    <button type="button" class="btn btn-sm btn-glass me-2" onclick="toggleMode()" title="Toggle light / dark"><i class="bi bi-moon-stars-fill" id="modeIcon"></i></button>`;
  const right = themeControls + (u
    ? `<div class="dropdown d-inline-block"><button class="btn btn-sm btn-glass dropdown-toggle" data-bs-toggle="dropdown"><i class="bi bi-person-circle me-1"></i>${esc(u.name)} <span class="badge text-bg-secondary">${esc(u.role)}</span></button>
       <ul class="dropdown-menu dropdown-menu-end"><li><a class="dropdown-item" href="${ROOT}${homeFor(role)}">Dashboard</a></li><li><hr class="dropdown-divider"></li><li><a class="dropdown-item text-danger" href="#" onclick="logout();return false;"><i class="bi bi-box-arrow-right me-1"></i>Logout</a></li></ul></div>`
    : `<a class="btn btn-sm btn-outline-light me-2" href="${ROOT}login.html">Login</a><a class="btn btn-sm btn-light" href="${ROOT}register.html">Register</a>`);
  host.innerHTML = `<nav class="navbar navbar-expand-lg navbar-dark navbar-eh sticky-top">
    <div class="container">
      <a class="navbar-brand fw-bold" href="${ROOT}${u ? homeFor(role) : 'index.html'}"><i class="bi bi-heart-pulse-fill me-2"></i>E-Healthcare</a>
      <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#navMenu"><span class="navbar-toggler-icon"></span></button>
      <div class="collapse navbar-collapse" id="navMenu"><ul class="navbar-nav me-auto mb-2 mb-lg-0 ms-lg-3">${items}</ul>${right}</div>
    </div></nav>`;
  if (window.ThemeUI) ThemeUI.update();
}


// ===================== Confirmation modal (replaces window.confirm) =====================
function confirmBox(message, opts) {
  opts = opts || {};
  const danger = opts.danger !== false;
  return new Promise(resolve => {
    const wrap = document.createElement('div');
    wrap.innerHTML = `<div class="modal fade" tabindex="-1"><div class="modal-dialog modal-dialog-centered modal-sm"><div class="modal-content">
      <div class="modal-body text-center p-4">
        <div class="confirm-icon ${danger ? 'danger' : 'ok'}"><i class="bi bi-${esc(opts.icon || (danger ? 'exclamation-triangle' : 'question-lg'))}"></i></div>
        <h5 class="fw-bold">${esc(opts.title || 'Are you sure?')}</h5>
        <p class="text-body-secondary mb-4">${esc(message)}</p>
        <div class="d-flex gap-2 justify-content-center">
          <button type="button" class="btn btn-light px-3" data-r="0">Cancel</button>
          <button type="button" class="btn ${danger ? 'btn-danger' : 'btn-eh'} px-3" data-r="1">${esc(opts.okText || 'Yes, continue')}</button>
        </div>
      </div></div></div></div>`;
    const el = wrap.firstElementChild;
    document.body.appendChild(el);
    const modal = new bootstrap.Modal(el);
    let result = false;
    el.querySelectorAll('[data-r]').forEach(b => b.onclick = () => { result = b.dataset.r === '1'; modal.hide(); });
    el.addEventListener('hidden.bs.modal', () => { el.remove(); resolve(result); });
    modal.show();
  });
}

// ===================== Loading skeletons =====================
function skeleton(kind) {
  const line = (w, h) => `<div class="skeleton" style="height:${h || 14}px;width:${w}"></div>`;
  if (kind === 'table') return '<div class="p-3">' + Array.from({ length: 5 }, () => `<div class="d-flex gap-3 align-items-center mb-3">${line('8%', 16)}${line('28%', 16)}${line('24%', 16)}${line('20%', 16)}${line('10%', 16)}</div>`).join('') + '</div>';
  if (kind === 'cards') return Array.from({ length: 3 }, () => `<div class="col-md-6 col-lg-4"><div class="card p-3"><div class="d-flex gap-3 mb-3"><div class="skeleton" style="width:64px;height:64px;border-radius:50%"></div><div class="flex-grow-1">${line('70%', 16)}<div class="mt-2">${line('45%')}</div></div></div>${line('90%')}<div class="mt-2">${line('60%')}</div><div class="mt-3">${line('100%', 38)}</div></div></div>`).join('');
  if (kind === 'stats') return Array.from({ length: 4 }, () => `<div class="col-sm-6 col-lg-3"><div class="card p-3"><div class="d-flex gap-3 align-items-center"><div class="skeleton" style="width:54px;height:54px;border-radius:14px"></div><div class="flex-grow-1">${line('50%')}<div class="mt-2">${line('30%', 22)}</div></div></div></div></div>`).join('');
  if (kind === 'card') return `<div class="card p-4">${line('40%', 20)}<div class="mt-3">${line('90%')}</div><div class="mt-2">${line('70%')}</div></div>`;
  return '<div class="p-2">' + Array.from({ length: 3 }, () => `<div class="mb-3">${line('55%', 16)}<div class="mt-2">${line('35%')}</div></div>`).join('') + '</div>';
}

// ===================== CSV export =====================
function downloadCSV(filename, headers, rows) {
  const q = v => {
    v = String(v == null ? '' : v);
    if (/^[=+\-@]/.test(v)) v = "'" + v;            // avoid spreadsheet formula injection
    return /[",\n\r]/.test(v) ? '"' + v.replace(/"/g, '""') + '"' : v;
  };
  const csv = '﻿' + [headers.map(q).join(',')].concat(rows.map(r => r.map(q).join(','))).join('\r\n');
  const a = document.createElement('a');
  a.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }));
  a.download = filename;
  document.body.appendChild(a); a.click(); a.remove();
  setTimeout(() => URL.revokeObjectURL(a.href), 1500);
  toast('Exported ' + rows.length + ' row(s) to ' + filename);
}

// ===================== Table sorting + pagination =====================
const PAGE_SIZE = 8;
function sortRows(rows, state, getters) {
  const g = state.sort && getters[state.sort];
  if (!g) return rows;
  return rows.slice().sort((a, b) => {
    const x = g(a), y = g(b);
    const c = (typeof x === 'number' && typeof y === 'number') ? x - y
      : String(x == null ? '' : x).localeCompare(String(y == null ? '' : y), undefined, { numeric: true, sensitivity: 'base' });
    return c * state.dir;
  });
}
function pageSlice(rows, state, size) {
  size = size || PAGE_SIZE;
  const pages = Math.max(1, Math.ceil(rows.length / size));
  if (state.page > pages) state.page = pages;
  if (state.page < 1) state.page = 1;
  return rows.slice((state.page - 1) * size, state.page * size);
}
function sortTh(label, key, state) {
  const act = state.sort === key;
  return `<th class="sortable" data-sort="${key}">${label}<i class="bi bi-${act ? (state.dir > 0 ? 'sort-up' : 'sort-down') : 'arrow-down-up'} ms-1 ${act ? '' : 'opacity-25'}"></i></th>`;
}
function pagerHtml(total, state, size) {
  size = size || PAGE_SIZE;
  if (!total) return '';
  const pages = Math.ceil(total / size);
  const from = (state.page - 1) * size + 1, to = Math.min(total, state.page * size);
  let btns = '';
  for (let p = 1; p <= pages; p++) btns += `<li class="page-item ${p === state.page ? 'active' : ''}"><a class="page-link" href="#" data-page="${p}">${p}</a></li>`;
  return `<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 p-2"><small class="text-body-secondary">Showing ${from}–${to} of ${total}</small>` +
    (pages > 1 ? `<ul class="pagination pagination-sm mb-0"><li class="page-item ${state.page === 1 ? 'disabled' : ''}"><a class="page-link" href="#" data-page="${state.page - 1}">&laquo;</a></li>${btns}<li class="page-item ${state.page === pages ? 'disabled' : ''}"><a class="page-link" href="#" data-page="${state.page + 1}">&raquo;</a></li></ul>` : '') + '</div>';
}
function bindTable(host, state, rerender) {
  host.querySelectorAll('[data-sort]').forEach(th => th.onclick = () => {
    const k = th.dataset.sort;
    if (state.sort === k) state.dir *= -1; else { state.sort = k; state.dir = 1; }
    state.page = 1; rerender();
  });
  host.querySelectorAll('[data-page]').forEach(a => a.onclick = e => {
    e.preventDefault();
    const p = Number(a.dataset.page);
    if (p >= 1) { state.page = p; rerender(); }
  });
}

// ===================== Favorite doctors (stored in this browser, per user) =====================
function favKey() { const u = Auth.user; return 'eh_fav_' + (u ? u.id : 'x'); }
function getFavs() { try { return JSON.parse(localStorage.getItem(favKey())) || []; } catch (e) { return []; } }
function isFav(id) { return getFavs().includes(Number(id)); }
function toggleFav(id) {
  id = Number(id);
  let f = getFavs();
  f = f.includes(id) ? f.filter(x => x !== id) : f.concat(id);
  try { localStorage.setItem(favKey(), JSON.stringify(f)); } catch (e) { /* ignore */ }
  return f.includes(id);
}

// ===================== Subscription alert banner =====================
function subAlertHtml(sub, showLink) {
  if (!sub) return '';
  const days = Math.ceil((new Date(sub.endDate + 'T23:59:59') - new Date()) / 86400000);
  let msg = null, type = 'warning';
  if (sub.status !== 'ACTIVE') { msg = 'Your subscription has expired. Activate a new plan to keep booking appointments.'; type = 'danger'; }
  else if (sub.remaining <= 0) { msg = 'You have used all consultations in your plan. Activate a new plan to book again.'; type = 'danger'; }
  else if (days <= 5) msg = days <= 0 ? 'Your plan expires today.' : `Your plan expires in ${days} day${days > 1 ? 's' : ''}. Renew soon to avoid interruption.`;
  else if (sub.remaining === 1) msg = 'Only 1 consultation is left in your plan.';
  if (!msg) return '';
  return `<div class="alert alert-${type} d-flex flex-wrap align-items-center gap-2" role="alert"><i class="bi bi-exclamation-triangle-fill"></i><div class="flex-grow-1">${esc(msg)}</div>${showLink ? `<a class="btn btn-sm btn-${type}" href="subscription.html">View plans</a>` : ''}</div>`;
}

// ===================== Printable appointment slip =====================
function printSlip(a) {
  const w = window.open('', '_blank', 'width=760,height=820');
  if (!w) { toast('Please allow pop-ups to print the slip', 'warning'); return; }
  const row = (k, v) => `<tr><th>${k}</th><td>${esc(v) || '-'}</td></tr>`;
  w.document.write(`<!doctype html><html><head><meta charset="utf-8"><title>Appointment slip #${esc(a.id)}</title>
<style>body{font-family:Arial,sans-serif;color:#111;margin:32px}.box{border:2px solid #0d9488;border-radius:12px;padding:24px;max-width:640px;margin:auto}
h1{margin:0;color:#0d9488;font-size:24px}h2{font-size:15px;color:#555;font-weight:normal;margin:4px 0 18px}table{width:100%;border-collapse:collapse}
th{text-align:left;width:34%;padding:9px 6px;color:#555;border-bottom:1px solid #e5e7eb}td{padding:9px 6px;border-bottom:1px solid #e5e7eb;font-weight:600}
.st{display:inline-block;padding:2px 10px;border-radius:999px;background:#e0f2f1;color:#0f766e}.note{margin-top:18px;font-size:12px;color:#666}@media print{body{margin:0}}</style></head>
<body><div class="box"><h1>E-Healthcare</h1><h2>Appointment confirmation slip</h2><table>
${row('Appointment ID', '#' + a.id)}${row('Patient', a.patientName)}${row('Doctor', a.doctorName)}${row('Specialization', a.specialization)}
${row('Date', fmtDate(a.date))}${row('Time', fmtTime(a.startTime) + ' – ' + fmtTime(a.endTime))}${row('Clinic', a.clinicAddress)}${row('Reason', a.reason)}
<tr><th>Status</th><td><span class="st">${esc(a.status)}</span></td></tr></table>
<p class="note">Please arrive 10 minutes early and carry this slip. This slip is auto-generated and does not include any prescription.</p></div>
<script>window.onload=function(){setTimeout(function(){window.print();},250)}<\/script></body></html>`);
  w.document.close();
}

// ===================== Password helpers =====================
function pwToggle(id) {
  const inp = document.getElementById(id);
  if (!inp || inp.parentNode.classList.contains('input-group')) return;
  const g = document.createElement('div');
  g.className = 'input-group';
  inp.parentNode.insertBefore(g, inp);
  g.appendChild(inp);
  const b = document.createElement('button');
  b.type = 'button'; b.className = 'btn btn-outline-secondary'; b.tabIndex = -1; b.title = 'Show / hide password';
  b.innerHTML = '<i class="bi bi-eye"></i>';
  b.onclick = () => { const show = inp.type === 'password'; inp.type = show ? 'text' : 'password'; b.innerHTML = `<i class="bi bi-eye${show ? '-slash' : ''}"></i>`; };
  g.appendChild(b);
}
function pwStrength(id) {
  const inp = document.getElementById(id);
  if (!inp) return;
  const wrap = document.createElement('div');
  wrap.className = 'pw-meter mt-2 d-none';
  wrap.innerHTML = '<div class="progress" style="height:6px"><div class="progress-bar"></div></div><small class="text-body-secondary"></small>';
  (inp.closest('.input-group') || inp).after(wrap);
  const levels = [['Very weak', 'danger', 15], ['Weak', 'danger', 30], ['Fair', 'warning', 55], ['Good', 'info', 75], ['Strong', 'success', 90], ['Very strong', 'success', 100]];
  inp.addEventListener('input', () => {
    const v = inp.value;
    wrap.classList.toggle('d-none', !v);
    let s = 0;
    if (v.length >= 6) s++;
    if (v.length >= 10) s++;
    if (/[a-z]/.test(v) && /[A-Z]/.test(v)) s++;
    if (/\d/.test(v)) s++;
    if (/[^A-Za-z0-9]/.test(v)) s++;
    const l = levels[s];
    const bar = wrap.querySelector('.progress-bar');
    bar.className = 'progress-bar bg-' + l[1];
    bar.style.width = l[2] + '%';
    wrap.querySelector('small').textContent = 'Password strength: ' + l[0];
  });
}

// ===================== Footer + back-to-top =====================
function addChrome() {
  if (!document.querySelector('footer')) {
    const f = document.createElement('footer');
    f.className = 'text-center py-4';
    f.innerHTML = 'E-Healthcare &copy; 2026 – Online Consultation and Medical Subscription';
    document.body.appendChild(f);
  }
  const b = document.createElement('button');
  b.id = 'toTop'; b.type = 'button'; b.className = 'btn btn-eh'; b.title = 'Back to top';
  b.innerHTML = '<i class="bi bi-arrow-up"></i>';
  b.onclick = () => window.scrollTo({ top: 0, behavior: 'smooth' });
  document.body.appendChild(b);
  window.addEventListener('scroll', () => b.classList.toggle('show', window.scrollY > 300), { passive: true });
}

const GUARD_OK = requireRole();
if (GUARD_OK) renderNav();
if (GUARD_OK) { document.querySelectorAll('[data-skeleton]').forEach(el => { el.innerHTML = skeleton(el.dataset.skeleton); }); addChrome(); }
