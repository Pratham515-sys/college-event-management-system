/* =====================================================================
   College Event Management System - single page frontend
   Talks to the Spring Boot REST API under /api using a JWT token.
   ===================================================================== */

// ─── State & helpers ───────────────────────────────────────────────────
const state = {
  token: localStorage.getItem('token'),
  user: JSON.parse(localStorage.getItem('user') || 'null'),
  categories: [],
};

const $ = (sel, root = document) => root.querySelector(sel);
const $$ = (sel, root = document) => [...root.querySelectorAll(sel)];
const app = () => $('#app');

/** Escape text before putting it into HTML (prevents XSS). */
function esc(v) {
  return String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

const role = () => state.user?.role;
const isRole = r => role() === r;

function fmtDate(d) {
  if (!d) return '-';
  return new Date(d + (d.length === 10 ? 'T00:00:00' : '')).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
}
function fmtDateTime(d) {
  if (!d) return '-';
  return new Date(d).toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });
}
function fmtTime(t) {
  if (!t) return '';
  const [h, m] = t.split(':').map(Number);
  return `${((h + 11) % 12) + 1}:${String(m).padStart(2, '0')} ${h < 12 ? 'AM' : 'PM'}`;
}
function timeAgo(d) {
  const s = (Date.now() - new Date(d).getTime()) / 1000;
  if (s < 60) return 'just now';
  if (s < 3600) return Math.floor(s / 60) + ' min ago';
  if (s < 86400) return Math.floor(s / 3600) + ' h ago';
  if (s < 604800) return Math.floor(s / 86400) + ' d ago';
  return fmtDate(d.substring(0, 10));
}
const today = () => new Date().toISOString().substring(0, 10);
const stars = n => '★'.repeat(Math.round(n)) + '☆'.repeat(5 - Math.round(n));

function catClass(name) {
  const i = state.categories.findIndex(c => c.name === name);
  return 'cat-' + ((i < 0 ? (name || '').length : i) % 6);
}

function statusBadge(s) {
  const map = {
    UPCOMING: 'blue', ONGOING: 'purple', COMPLETED: 'green', CANCELLED: 'red',
    REGISTERED: 'green', WAITLISTED: 'yellow', PENDING: 'yellow', APPROVED: 'green', REJECTED: 'red',
    PRESENT: 'green', ABSENT: 'red', STUDENT: 'blue', COORDINATOR: 'purple', ADMIN: 'red',
  };
  return `<span class="badge ${map[s] || ''}">${esc(s)}</span>`;
}

function toast(msg, type = 'success') {
  const el = document.createElement('div');
  el.className = 'toast ' + type;
  el.textContent = msg;
  $('#toasts').appendChild(el);
  setTimeout(() => el.remove(), 4000);
}

function loader() { app().innerHTML = '<div class="loader"></div>'; }
function empty(icon, text) { return `<div class="empty"><span class="ico">${icon}</span>${esc(text)}</div>`; }

// ─── API client ────────────────────────────────────────────────────────
async function api(path, { method = 'GET', body, form, raw } = {}) {
  const headers = {};
  if (state.token) headers['Authorization'] = 'Bearer ' + state.token;
  let payload;
  if (form) payload = form;
  else if (body !== undefined) { headers['Content-Type'] = 'application/json'; payload = JSON.stringify(body); }

  const res = await fetch('/api' + path, { method, headers, body: payload });

  if (res.status === 401 && state.token && !path.startsWith('/auth/login')) {
    logout(false);
    toast('Your session has expired. Please log in again.', 'error');
    location.hash = '#/login';
    throw new Error('Session expired');
  }
  if (!res.ok) {
    let msg = 'Request failed (' + res.status + ')';
    try { const j = await res.json(); msg = j.message || msg; } catch (_) { /* not JSON */ }
    throw new Error(msg);
  }
  if (raw) return res;
  if (res.status === 204) return null;
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

/** Runs an action, shows success/error toast, returns true on success. */
async function run(fn, successMsg) {
  try {
    await fn();
    if (successMsg) toast(successMsg);
    return true;
  } catch (e) {
    toast(e.message, 'error');
    return false;
  }
}

async function loadCategories() {
  if (!state.categories.length) state.categories = await api('/categories');
  return state.categories;
}

// ─── Auth ──────────────────────────────────────────────────────────────
async function saveSession(auth) {
  state.token = auth.token;
  state.user = { name: auth.name, email: auth.email, role: auth.role };
  localStorage.setItem('token', auth.token);
  try { state.user.id = (await api('/auth/me')).id; } catch (_) { /* id is optional */ }
  localStorage.setItem('user', JSON.stringify(state.user));
}
function logout(redirect = true) {
  state.token = null; state.user = null;
  localStorage.removeItem('token'); localStorage.removeItem('user');
  renderNav();
  if (redirect) { toast('Logged out'); location.hash = '#/'; }
}
function requireRole(...roles) {
  if (!state.user) { location.hash = '#/login'; return false; }
  if (roles.length && !roles.includes(role())) {
    app().innerHTML = empty('🔒', 'You do not have access to this page.');
    return false;
  }
  return true;
}

// ─── Modal ─────────────────────────────────────────────────────────────
function openModal(title, bodyHtml, { confirmText = 'Save', onConfirm, confirmClass = '' } = {}) {
  const wrap = document.createElement('div');
  wrap.className = 'modal-backdrop';
  wrap.innerHTML = `
    <div class="modal">
      <header><h3>${esc(title)}</h3><button class="close" data-close>&times;</button></header>
      <div class="body">${bodyHtml}</div>
      ${onConfirm ? `<footer><button class="btn secondary" data-close>Cancel</button>
        <button class="btn ${confirmClass}" data-confirm>${esc(confirmText)}</button></footer>` : ''}
    </div>`;
  const close = () => wrap.remove();
  wrap.addEventListener('click', e => { if (e.target === wrap || e.target.hasAttribute('data-close')) close(); });
  document.body.appendChild(wrap);
  const btn = $('[data-confirm]', wrap);
  if (btn) btn.onclick = async () => {
    btn.disabled = true;
    try { if (await onConfirm(wrap) !== false) close(); } finally { btn.disabled = false; }
  };
  return wrap;
}

function confirmDialog(title, message, onYes, confirmText = 'Yes', confirmClass = 'danger') {
  openModal(title, `<p>${esc(message)}</p>`, { confirmText, confirmClass, onConfirm: onYes });
}

function lightbox(src) {
  const wrap = document.createElement('div');
  wrap.className = 'modal-backdrop lightbox';
  wrap.innerHTML = `<img src="${esc(src)}" alt="">`;
  wrap.onclick = () => wrap.remove();
  document.body.appendChild(wrap);
}

// ─── Navbar ────────────────────────────────────────────────────────────
function renderNav() {
  const links = [['#/', 'Events']];
  if (isRole('STUDENT')) links.push(['#/my', 'My Registrations'], ['#/certificates', 'My Certificates']);
  if (isRole('COORDINATOR')) links.push(['#/manage', 'Manage Events']);
  if (isRole('ADMIN')) links.push(['#/admin', 'Admin Panel']);
  links.push(['#/verify', 'Verify Certificate']);

  const current = location.hash || '#/';
  $('#nav-links').innerHTML = links.map(([href, text]) => {
    const active = href === '#/' ? (current === '#/' || current.startsWith('#/event/')) : current.startsWith(href);
    return `<a href="${href}" class="${active ? 'active' : ''}">${text}</a>`;
  }).join('');

  $('#nav-right').innerHTML = state.user
    ? `<a href="#/notifications" class="bell" title="Notifications">🔔<span class="count hidden" id="notif-count"></span></a>
       <div class="user">${esc(state.user.name)}<small>${esc(state.user.role)}</small></div>
       <button class="btn light sm" id="logout-btn">Logout</button>`
    : `<a href="#/login" class="btn light sm">Login</a><a href="#/register" class="btn sm" style="background:#fff;color:var(--primary)">Sign up</a>`;

  const lb = $('#logout-btn');
  if (lb) lb.onclick = () => logout();
  if (state.user) refreshUnread();
}

async function refreshUnread() {
  try {
    const { count } = await api('/notifications/unread-count');
    const el = $('#notif-count');
    if (el) { el.textContent = count; el.classList.toggle('hidden', !count); }
  } catch (_) { /* ignore */ }
}

// ─── Router ────────────────────────────────────────────────────────────
const routes = [
  [/^#?\/?$/, pageHome],
  [/^#\/event\/(\d+)$/, pageEvent],
  [/^#\/login$/, pageLogin],
  [/^#\/register$/, pageRegister],
  [/^#\/verify(?:\/(.+))?$/, pageVerify],
  [/^#\/my$/, pageMyRegistrations],
  [/^#\/certificates$/, pageMyCertificates],
  [/^#\/notifications$/, pageNotifications],
  [/^#\/manage$/, pageManage],
  [/^#\/manage\/(\d+)$/, pageManageEvent],
  [/^#\/admin$/, pageAdmin],
];

async function router() {
  const hash = location.hash || '#/';
  renderNav();
  window.scrollTo(0, 0);
  for (const [re, fn] of routes) {
    const m = hash.match(re);
    if (m) {
      try { await fn(...m.slice(1)); }
      catch (e) { app().innerHTML = empty('⚠️', e.message); }
      return;
    }
  }
  app().innerHTML = empty('🤷', 'Page not found');
}
window.addEventListener('hashchange', router);

// ─── Event card ────────────────────────────────────────────────────────
function eventCard(e) {
  const d = new Date(e.eventDate + 'T00:00:00');
  const pct = Math.min(100, Math.round((e.registeredCount / e.maxCapacity) * 100));
  const left = Math.max(0, e.maxCapacity - e.registeredCount);
  const barCls = pct >= 100 ? 'full' : pct >= 80 ? 'almost' : '';
  const cover = e.coverImageUrl
    ? `style="background-image:url('${esc(e.coverImageUrl)}')"`
    : '';
  return `
    <div class="card event-card" onclick="location.hash='#/event/${e.id}'">
      <div class="event-cover ${e.coverImageUrl ? '' : catClass(e.category)}" ${cover}>
        <span class="badge white">${esc(e.category)}</span>
        <div class="date-chip"><b>${d.getDate()}</b>${d.toLocaleString('en', { month: 'short' }).toUpperCase()}</div>
        ${e.coverImageUrl ? '' : esc((e.category || '?')[0])}
      </div>
      <div class="event-body">
        <h3>${esc(e.title)}</h3>
        <div class="event-meta">
          <span>🕒 ${fmtDate(e.eventDate)}, ${fmtTime(e.startTime)} - ${fmtTime(e.endTime)}</span>
          <span>📍 ${esc(e.venue)}</span>
          <span>👤 ${esc(e.organizer)}</span>
        </div>
        ${e.status !== 'UPCOMING' ? `<div>${statusBadge(e.status)}</div>` : `
        <div class="capacity small">
          <div style="display:flex;justify-content:space-between"><span>${e.registeredCount}/${e.maxCapacity} registered</span>
          <span class="muted">${left ? left + ' seats left' : 'Full - waitlist open'}</span></div>
          <div class="bar"><span class="${barCls}" style="width:${pct}%"></span></div>
        </div>`}
      </div>
    </div>`;
}

// ─── Page: Home / event listing ────────────────────────────────────────
async function pageHome() {
  loader();
  const [events, cats] = await Promise.all([api('/events'), loadCategories()]);
  const upcoming = events.filter(e => e.status === 'UPCOMING');
  let showAll = false;

  app().innerHTML = `
    <section class="hero">
      <div>
        <h1>Discover campus events 🎉</h1>
        <p>Hackathons, fests, workshops, sports and seminars - register in one click, get notified,
           and download your participation certificate.</p>
        ${state.user ? '' : `<div class="btn-row" style="margin-top:1rem">
          <a href="#/register" class="btn" style="background:#fff;color:var(--primary)">Create account</a>
          <a href="#/login" class="btn light">Login</a></div>`}
      </div>
      <div class="stats">
        <div><b>${upcoming.length}</b>Upcoming</div>
        <div><b>${cats.length}</b>Categories</div>
        <div><b>${events.reduce((s, e) => s + e.registeredCount, 0)}</b>Registrations</div>
      </div>
    </section>
    <div class="filters">
      <input id="f-search" placeholder="🔍  Search events, venues, organizers...">
      <select id="f-cat"><option value="">All categories</option>
        ${cats.map(c => `<option>${esc(c.name)}</option>`).join('')}</select>
      <select id="f-when"><option value="up">Upcoming only</option><option value="all">All events</option></select>
    </div>
    <div class="grid" id="event-grid"></div>`;

  const draw = () => {
    const q = $('#f-search').value.toLowerCase();
    const cat = $('#f-cat').value;
    showAll = $('#f-when').value === 'all';
    const list = (showAll ? events : upcoming).filter(e =>
      (!cat || e.category === cat) &&
      (!q || [e.title, e.venue, e.organizer, e.description, e.category].join(' ').toLowerCase().includes(q)));
    $('#event-grid').innerHTML = list.length ? list.map(eventCard).join('')
      : `<div style="grid-column:1/-1">${empty('📭', 'No events match your filters.')}</div>`;
  };
  ['f-search', 'f-cat', 'f-when'].forEach(id => $('#' + id).addEventListener('input', draw));
  draw();
}

// ─── Page: Event detail ────────────────────────────────────────────────
async function pageEvent(id) {
  loader();
  await loadCategories();
  const [e, images, feedback, rating, myRegs] = await Promise.all([
    api('/events/' + id),
    api(`/events/${id}/images`),
    api(`/feedback/events/${id}`),
    api(`/feedback/events/${id}/rating`),
    isRole('STUDENT') ? api('/registrations/my') : Promise.resolve([]),
  ]);
  const myReg = myRegs.find(r => r.eventId === e.id && r.status !== 'CANCELLED');
  const left = Math.max(0, e.maxCapacity - e.registeredCount);
  const deadlinePassed = e.registrationDeadline && e.registrationDeadline < today();

  let action = '';
  if (!state.user) {
    action = `<a href="#/login" class="btn block">Login to register</a>`;
  } else if (isRole('STUDENT')) {
    if (myReg) {
      action = `<p>Your status: ${statusBadge(myReg.status)}</p>
        ${myReg.attendanceStatus ? `<p>Attendance: ${statusBadge(myReg.attendanceStatus)}</p>` : ''}
        ${e.status === 'UPCOMING' ? `<button class="btn danger block" id="cancel-reg">Cancel registration</button>` : ''}
        ${myReg.attendanceStatus === 'PRESENT' && !myReg.feedbackSubmitted
          ? `<button class="btn block" id="give-fb" style="margin-top:.5rem">⭐ Give feedback</button>` : ''}
        ${myReg.certificateNumber ? `<button class="btn success block" id="dl-cert" style="margin-top:.5rem">⬇ Download certificate</button>` : ''}`;
    } else if (e.status !== 'UPCOMING') {
      action = `<p class="muted">Registration is closed for this event.</p>`;
    } else if (deadlinePassed) {
      action = `<p class="muted">The registration deadline has passed.</p>`;
    } else {
      action = `<button class="btn block" id="register-btn">${left ? 'Register now' : 'Join waitlist'}</button>
        <p class="small muted" style="margin-top:.5rem">${left ? left + ' seats left' : 'Event is full - you will be added to the waitlist.'}</p>`;
    }
  } else if (isRole('COORDINATOR') && state.user.id === e.organizerId) {
    action = `<a href="#/manage/${e.id}" class="btn block">Manage this event</a>`;
  } else {
    action = `<p class="muted small">Only students can register for events.</p>`;
  }

  const cover = e.coverImageUrl ? `background-image:url('${esc(e.coverImageUrl)}');` : '';
  app().innerHTML = `
    <a href="#/" class="small">← Back to events</a>
    <div class="detail-cover ${e.coverImageUrl ? '' : catClass(e.category)}" style="${cover}margin-top:.75rem">${e.coverImageUrl ? '' : esc(e.category[0])}</div>
    <div class="two-col">
      <div>
        <div class="card">
          <div class="btn-row" style="margin-bottom:.5rem"><span class="badge purple">${esc(e.category)}</span>${statusBadge(e.status)}
            ${e.approvalStatus && e.approvalStatus !== 'APPROVED' ? statusBadge(e.approvalStatus) : ''}</div>
          <h1>${esc(e.title)}</h1>
          <p style="white-space:pre-line">${esc(e.description || 'No description provided.')}</p>
        </div>
        ${images.length ? `<div class="card"><h3>📷 Gallery</h3><div class="gallery">
          ${images.map(i => `<div class="img"><img src="${esc(i.imageUrl)}" data-src="${esc(i.imageUrl)}" alt=""></div>`).join('')}</div></div>` : ''}
        <div class="card">
          <h3>Feedback ${feedback.length ? `<span class="stars">${stars(rating.averageRating)}</span>
            <span class="muted small">${rating.averageRating} / 5 from ${feedback.length} review(s)</span>` : ''}</h3>
          ${feedback.length ? feedback.map(f => `<div class="feedback-item">
              <b>${esc(f.studentName)}</b> <span class="stars small">${stars(f.rating)}</span>
              <span class="muted small" style="float:right">${timeAgo(f.submittedAt)}</span>
              <div>${esc(f.comments || '')}</div></div>`).join('')
            : '<p class="muted">No feedback yet. Attendees can rate the event after it happens.</p>'}
        </div>
      </div>
      <div>
        <div class="card">
          <div class="info-list">
            <div><span class="ico">📅</span><div><b>${fmtDate(e.eventDate)}</b><br><span class="muted small">${fmtTime(e.startTime)} - ${fmtTime(e.endTime)}</span></div></div>
            <div><span class="ico">📍</span><div>${esc(e.venue)}</div></div>
            <div><span class="ico">👤</span><div>Organized by <b>${esc(e.organizer)}</b></div></div>
            <div><span class="ico">🎟️</span><div>${e.registeredCount} / ${e.maxCapacity} registered</div></div>
            ${e.registrationDeadline ? `<div><span class="ico">⏰</span><div>Register by ${fmtDate(e.registrationDeadline)}</div></div>` : ''}
          </div>
          ${action}
        </div>
      </div>
    </div>`;

  $$('.gallery img').forEach(img => img.onclick = () => lightbox(img.dataset.src));
  const on = (sel, fn) => { const el = $(sel); if (el) el.onclick = fn; };
  on('#register-btn', async () => {
    if (await run(async () => {
      const r = await api('/registrations/events/' + id, { method: 'POST' });
      toast(r.status === 'WAITLISTED' ? 'Event is full - you are on the waitlist' : 'Registered successfully! 🎉');
    })) pageEvent(id);
  });
  on('#cancel-reg', () => confirmDialog('Cancel registration', `Cancel your registration for "${e.title}"?`, async () => {
    if (await run(() => api('/registrations/' + myReg.id, { method: 'DELETE' }), 'Registration cancelled')) pageEvent(id);
  }, 'Cancel registration'));
  on('#give-fb', () => feedbackModal(e.id, e.title, () => pageEvent(id)));
  on('#dl-cert', () => downloadCertificate(myReg.certificateNumber));
}

function feedbackModal(eventId, title, done) {
  let rating = 0;
  const m = openModal('Feedback: ' + title, `
      <div class="form-group"><label>Your rating</label>
        <div class="rating-input">${[1, 2, 3, 4, 5].map(i => `<span data-v="${i}">★</span>`).join('')}</div></div>
      <div class="form-group"><label>Comments</label><textarea id="fb-comments" placeholder="What did you like? What could be better?"></textarea></div>`,
    {
      confirmText: 'Submit feedback',
      onConfirm: async () => {
        if (!rating) { toast('Please choose a rating', 'error'); return false; }
        const ok = await run(() => api('/feedback', { method: 'POST', body: { eventId, rating, comments: $('#fb-comments').value } }),
          'Thank you for your feedback!');
        if (ok) done();
        return ok;
      },
    });
  $$('.rating-input span', m).forEach(s => s.onclick = () => {
    rating = +s.dataset.v;
    $$('.rating-input span', m).forEach(x => x.classList.toggle('on', +x.dataset.v <= rating));
  });
}

async function downloadCertificate(certNo) {
  await run(async () => {
    const res = await api(`/certificates/${encodeURIComponent(certNo)}/pdf`, { raw: true });
    const url = URL.createObjectURL(await res.blob());
    const a = document.createElement('a');
    a.href = url; a.download = certNo + '.pdf';
    document.body.appendChild(a); a.click(); a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 10000);
  }, 'Certificate downloaded');
}

// ─── Page: Login / Register ────────────────────────────────────────────
function pageLogin() {
  if (state.user) { location.hash = '#/'; return; }
  const demos = [
    ['Admin', 'admin@college.edu', 'Admin@123'],
    ['Coordinator', 'coordinator@college.edu', 'Coord@123'],
    ['Student', 'student@college.edu', 'Student@123'],
  ];
  app().innerHTML = `
    <div class="auth-wrap"><div class="card">
      <h1>Welcome back 👋</h1><p class="muted">Log in to register for events and track your certificates.</p>
      <form id="login-form">
        <div class="form-group"><label>Email</label><input type="email" name="email" required autofocus></div>
        <div class="form-group"><label>Password</label><input type="password" name="password" required></div>
        <button class="btn block">Login</button>
      </form>
      <p class="small" style="margin-top:1rem;text-align:center">No account? <a href="#/register">Sign up</a></p>
      <div class="demo-accounts"><b>Demo accounts</b> (click to fill)
        ${demos.map(([r, e, p]) => `<div><button type="button" data-e="${e}" data-p="${p}">${r}</button><span class="muted">${e} / ${p}</span></div>`).join('')}
      </div>
    </div></div>`;
  const f = $('#login-form');
  $$('.demo-accounts button').forEach(b => b.onclick = () => { f.email.value = b.dataset.e; f.password.value = b.dataset.p; });
  f.onsubmit = async ev => {
    ev.preventDefault();
    await run(async () => {
      const auth = await api('/auth/login', { method: 'POST', body: { email: f.email.value, password: f.password.value } });
      await saveSession(auth);
      toast('Welcome, ' + auth.name + '!');
      location.hash = auth.role === 'ADMIN' ? '#/admin' : auth.role === 'COORDINATOR' ? '#/manage' : '#/';
    });
  };
}

function pageRegister() {
  if (state.user) { location.hash = '#/'; return; }
  app().innerHTML = `
    <div class="auth-wrap"><div class="card">
      <h1>Create account</h1><p class="muted">Join to register for campus events.</p>
      <form id="reg-form">
        <div class="form-group"><label>Full name</label><input name="name" required></div>
        <div class="form-group"><label>Email</label><input type="email" name="email" required></div>
        <div class="form-group"><label>Password <span class="muted small">(min 6 characters)</span></label><input type="password" name="password" minlength="6" required></div>
        <div class="form-row">
          <div class="form-group"><label>Phone</label><input name="phone" pattern="[0-9]{10}" placeholder="10 digits"></div>
          <div class="form-group"><label>Department</label><input name="department" placeholder="e.g. Computer Science"></div>
        </div>
        <div class="form-group"><label>I am a</label>
          <select name="role"><option value="STUDENT">Student</option><option value="COORDINATOR">Event Coordinator</option></select></div>
        <button class="btn block">Create account</button>
      </form>
      <p class="small" style="margin-top:1rem;text-align:center">Already have an account? <a href="#/login">Login</a></p>
    </div></div>`;
  const f = $('#reg-form');
  f.onsubmit = async ev => {
    ev.preventDefault();
    await run(async () => {
      const body = Object.fromEntries(new FormData(f));
      if (!body.phone) delete body.phone;
      const auth = await api('/auth/register', { method: 'POST', body });
      await saveSession(auth);
      toast('Account created. Welcome, ' + auth.name + '!');
      location.hash = auth.role === 'COORDINATOR' ? '#/manage' : '#/';
    });
  };
}

// ─── Page: Verify certificate ──────────────────────────────────────────
function pageVerify(num) {
  app().innerHTML = `
    <div class="auth-wrap" style="max-width:560px"><div class="card">
      <h1>🔎 Verify a certificate</h1>
      <p class="muted">Enter the certificate number printed at the bottom of the certificate.</p>
      <form id="v-form" class="btn-row" style="flex-wrap:nowrap">
        <input name="num" placeholder="CERT-5-3-XXXXXXXX" required value="${esc(num ? decodeURIComponent(num) : '')}">
        <button class="btn">Verify</button>
      </form>
      <div id="v-result"></div>
    </div></div>`;
  const f = $('#v-form');
  const check = async n => {
    try {
      const c = await api('/certificates/verify/' + encodeURIComponent(n.trim()));
      $('#v-result').innerHTML = `<div class="verify-result ok">
        <h3>✅ Valid certificate</h3>
        <div class="info-list">
          <div><span class="ico">🎓</span><div><b>${esc(c.studentName)}</b></div></div>
          <div><span class="ico">🎫</span><div>${esc(c.eventTitle)}</div></div>
          <div><span class="ico">📅</span><div>Event on ${fmtDate(c.eventDate)} at ${esc(c.venue)}</div></div>
          <div><span class="ico">🖊️</span><div>Issued ${fmtDate(c.issueDate)} by ${esc(c.organizer)}</div></div>
          <div><span class="ico">#</span><div><span class="cert-no">${esc(c.certificateNumber)}</span></div></div>
        </div></div>`;
    } catch (e) {
      $('#v-result').innerHTML = `<div class="verify-result bad"><h3>❌ Not found</h3><p>No certificate exists with this number.</p></div>`;
    }
  };
  f.onsubmit = ev => { ev.preventDefault(); check(f.num.value); };
  if (num) check(decodeURIComponent(num));
}

// ─── Page: Student - my registrations ──────────────────────────────────
async function pageMyRegistrations() {
  if (!requireRole('STUDENT')) return;
  loader();
  const regs = await api('/registrations/my');
  const active = regs.filter(r => r.status !== 'CANCELLED');
  app().innerHTML = `
    <div class="page-head"><h1>My Registrations</h1><a href="#/" class="btn">Browse events</a></div>
    <div class="stats-grid">
      <div class="stat"><b>${active.filter(r => r.eventStatus === 'UPCOMING').length}</b><span>Upcoming</span></div>
      <div class="stat green"><b>${regs.filter(r => r.attendanceStatus === 'PRESENT').length}</b><span>Attended</span></div>
      <div class="stat orange"><b>${regs.filter(r => r.status === 'WAITLISTED').length}</b><span>Waitlisted</span></div>
      <div class="stat blue"><b>${regs.filter(r => r.certificateNumber).length}</b><span>Certificates</span></div>
    </div>
    <div class="card">
      ${regs.length ? `<div class="table-wrap"><table>
        <thead><tr><th>Event</th><th>Date</th><th>Venue</th><th>Registration</th><th>Attendance</th><th>Actions</th></tr></thead>
        <tbody>${regs.map(r => `<tr>
          <td><a href="#/event/${r.eventId}"><b>${esc(r.eventTitle)}</b></a><br>${statusBadge(r.eventStatus)}</td>
          <td>${fmtDate(r.eventDate)}</td><td>${esc(r.venue)}</td>
          <td>${statusBadge(r.status)}</td>
          <td>${r.attendanceStatus ? statusBadge(r.attendanceStatus) : '<span class="muted">-</span>'}</td>
          <td><div class="btn-row">
            ${r.status !== 'CANCELLED' && r.eventStatus === 'UPCOMING' ? `<button class="btn danger sm" data-cancel="${r.id}" data-title="${esc(r.eventTitle)}">Cancel</button>` : ''}
            ${r.attendanceStatus === 'PRESENT' && !r.feedbackSubmitted ? `<button class="btn sm" data-fb="${r.eventId}" data-title="${esc(r.eventTitle)}">⭐ Feedback</button>` : ''}
            ${r.feedbackSubmitted ? '<span class="badge green">Feedback given</span>' : ''}
            ${r.certificateNumber ? `<button class="btn success sm" data-cert="${esc(r.certificateNumber)}">⬇ Certificate</button>` : ''}
          </div></td></tr>`).join('')}</tbody></table></div>`
      : empty('🎟️', 'You have not registered for any events yet.')}
    </div>`;
  $$('[data-cancel]').forEach(b => b.onclick = () => confirmDialog('Cancel registration', `Cancel your registration for "${b.dataset.title}"?`, async () => {
    if (await run(() => api('/registrations/' + b.dataset.cancel, { method: 'DELETE' }), 'Registration cancelled')) pageMyRegistrations();
  }, 'Cancel registration'));
  $$('[data-fb]').forEach(b => b.onclick = () => feedbackModal(+b.dataset.fb, b.dataset.title, pageMyRegistrations));
  $$('[data-cert]').forEach(b => b.onclick = () => downloadCertificate(b.dataset.cert));
}

// ─── Page: Student - certificates ──────────────────────────────────────
async function pageMyCertificates() {
  if (!requireRole('STUDENT')) return;
  loader();
  const certs = await api('/certificates/my');
  app().innerHTML = `
    <div class="page-head"><h1>My Certificates</h1></div>
    ${certs.length ? `<div class="grid">${certs.map(c => `
      <div class="card cert-card">
        <span class="badge green">Verified</span>
        <h3 style="margin-top:.5rem">${esc(c.eventTitle)}</h3>
        <p class="muted small">Event on ${fmtDate(c.eventDate)} · ${esc(c.venue)}<br>Issued ${fmtDate(c.issueDate)} by ${esc(c.organizer)}</p>
        <p><span class="cert-no">${esc(c.certificateNumber)}</span></p>
        <div class="btn-row">
          <button class="btn success sm" data-cert="${esc(c.certificateNumber)}">⬇ Download PDF</button>
          <a class="btn secondary sm" href="#/verify/${encodeURIComponent(c.certificateNumber)}">Verify link</a>
        </div>
      </div>`).join('')}</div>`
    : `<div class="card">${empty('🏅', 'No certificates yet. Attend an event and your coordinator will issue one.')}</div>`}`;
  $$('[data-cert]').forEach(b => b.onclick = () => downloadCertificate(b.dataset.cert));
}

// ─── Page: Notifications ───────────────────────────────────────────────
async function pageNotifications() {
  if (!requireRole()) return;
  loader();
  const list = await api('/notifications');
  const icon = { REGISTRATION_SUCCESS: '✅', EVENT_REMINDER: '⏰', EVENT_CANCELLED: '❌', SCHEDULE_CHANGED: '📅', CERTIFICATE_ISSUED: '🏅' };
  app().innerHTML = `
    <div class="page-head"><h1>Notifications</h1>
      ${list.some(n => !n.read) ? '<button class="btn secondary" id="read-all">Mark all as read</button>' : ''}</div>
    <div class="card" style="padding:0">
      ${list.length ? list.map(n => `
        <div class="notif ${n.read ? '' : 'unread'}" data-id="${n.id}" data-read="${n.read}">
          <span class="ico">${icon[n.type] || '🔔'}</span>
          <div><b>${esc(n.title)}</b><div class="muted">${esc(n.message)}</div></div>
          <span class="when">${timeAgo(n.createdAt)}</span>
        </div>`).join('') : empty('🔕', 'No notifications yet.')}
    </div>`;
  const ra = $('#read-all');
  if (ra) ra.onclick = async () => { if (await run(() => api('/notifications/read-all', { method: 'PUT' }), 'All marked as read')) pageNotifications(); };
  $$('.notif[data-read="false"]').forEach(el => el.onclick = async () => {
    await run(() => api(`/notifications/${el.dataset.id}/read`, { method: 'PUT' }));
    el.classList.remove('unread'); el.dataset.read = 'true'; refreshUnread();
  });
}

// ─── Coordinator: event form ───────────────────────────────────────────
async function eventFormModal(existing, done) {
  const cats = await loadCategories();
  const e = existing || { maxCapacity: 50, startTime: '10:00', endTime: '13:00' };
  const t = v => (v || '').substring(0, 5);
  openModal(existing ? 'Edit event' : 'Create new event', `
    <form id="ev-form">
      <div class="form-group"><label>Title</label><input name="title" required value="${esc(e.title)}"></div>
      <div class="form-group"><label>Description</label><textarea name="description">${esc(e.description)}</textarea></div>
      <div class="form-row">
        <div class="form-group"><label>Category</label><select name="categoryId" required>
          ${cats.map(c => `<option value="${c.id}" ${c.id === e.categoryId ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}</select></div>
        <div class="form-group"><label>Venue</label><input name="venue" required value="${esc(e.venue)}"></div>
      </div>
      <div class="form-row three">
        <div class="form-group"><label>Date</label><input type="date" name="eventDate" min="${today()}" required value="${esc(e.eventDate)}"></div>
        <div class="form-group"><label>Start</label><input type="time" name="startTime" required value="${t(e.startTime)}"></div>
        <div class="form-group"><label>End</label><input type="time" name="endTime" required value="${t(e.endTime)}"></div>
      </div>
      <div class="form-row">
        <div class="form-group"><label>Max capacity</label><input type="number" min="1" name="maxCapacity" required value="${e.maxCapacity}"></div>
        <div class="form-group"><label>Registration deadline <span class="muted small">(optional)</span></label>
          <input type="date" name="registrationDeadline" value="${esc(e.registrationDeadline)}"></div>
      </div>
      ${existing ? '' : '<p class="small muted">New events are sent to the admin for approval before students can see them.</p>'}
    </form>`, {
    confirmText: existing ? 'Save changes' : 'Create event',
    onConfirm: async () => {
      const f = $('#ev-form');
      if (!f.reportValidity()) return false;
      const body = Object.fromEntries(new FormData(f));
      body.maxCapacity = +body.maxCapacity;
      body.categoryId = +body.categoryId;
      if (!body.registrationDeadline) body.registrationDeadline = null;
      const ok = await run(() => existing
        ? api('/events/' + existing.id, { method: 'PUT', body })
        : api('/events', { method: 'POST', body }),
        existing ? 'Event updated' : 'Event created and sent for approval');
      if (ok) done();
      return ok;
    },
  });
}

// ─── Page: Coordinator - manage events ─────────────────────────────────
async function pageManage() {
  if (!requireRole('COORDINATOR')) return;
  loader();
  const events = await api('/events/my');
  const count = s => events.filter(e => e.approvalStatus === s).length;
  app().innerHTML = `
    <div class="page-head"><h1>Manage My Events</h1><button class="btn" id="new-ev">+ New event</button></div>
    <div class="stats-grid">
      <div class="stat"><b>${events.length}</b><span>Total events</span></div>
      <div class="stat orange"><b>${count('PENDING')}</b><span>Awaiting approval</span></div>
      <div class="stat green"><b>${events.filter(e => e.status === 'UPCOMING' && e.approvalStatus === 'APPROVED').length}</b><span>Live & upcoming</span></div>
      <div class="stat blue"><b>${events.reduce((s, e) => s + e.registeredCount, 0)}</b><span>Registrations</span></div>
    </div>
    <div class="card">
      ${events.length ? `<div class="table-wrap"><table>
        <thead><tr><th>Event</th><th>Date</th><th>Registered</th><th>Approval</th><th>Status</th><th></th></tr></thead>
        <tbody>${events.map(e => `<tr>
          <td><b>${esc(e.title)}</b><br><span class="muted small">${esc(e.category)} · ${esc(e.venue)}</span>
            ${e.approvalStatus === 'REJECTED' && e.reviewComments ? `<br><span class="small" style="color:var(--danger)">Admin: ${esc(e.reviewComments)}</span>` : ''}</td>
          <td>${fmtDate(e.eventDate)}<br><span class="muted small">${fmtTime(e.startTime)}</span></td>
          <td>${e.registeredCount} / ${e.maxCapacity}</td>
          <td>${statusBadge(e.approvalStatus)}</td><td>${statusBadge(e.status)}</td>
          <td><a class="btn sm" href="#/manage/${e.id}">Manage →</a></td></tr>`).join('')}</tbody></table></div>`
      : empty('🗓️', 'You have not created any events yet. Click "New event" to start.')}
    </div>`;
  $('#new-ev').onclick = () => eventFormModal(null, pageManage);
}

// ─── Page: Coordinator - manage one event ──────────────────────────────
async function pageManageEvent(id, tab = 'regs') {
  if (!requireRole('COORDINATOR', 'ADMIN')) return;
  loader();
  const [e, regs, images, feedback, rating] = await Promise.all([
    api('/events/' + id), api(`/registrations/events/${id}`), api(`/events/${id}/images`),
    api(`/feedback/events/${id}`), api(`/feedback/events/${id}/rating`),
  ]);
  const editable = e.status === 'UPCOMING';
  const eventStarted = e.eventDate <= today();
  const present = regs.filter(r => r.attendanceStatus === 'PRESENT');
  const pendingCerts = present.filter(r => !r.certificateNumber).length;

  app().innerHTML = `
    ${isRole('ADMIN') ? '<a href="#/admin" class="small">← Back to admin panel</a>' : '<a href="#/manage" class="small">← Back to my events</a>'}
    <div class="card" style="margin-top:.75rem">
      <div class="page-head" style="margin:0">
        <div>
          <div class="btn-row" style="margin-bottom:.4rem">${statusBadge(e.status)} ${statusBadge(e.approvalStatus)} <span class="badge purple">${esc(e.category)}</span></div>
          <h1>${esc(e.title)}</h1>
          <p class="muted" style="margin:0">📅 ${fmtDate(e.eventDate)}, ${fmtTime(e.startTime)} - ${fmtTime(e.endTime)} · 📍 ${esc(e.venue)} · 🎟️ ${e.registeredCount}/${e.maxCapacity}</p>
          ${e.reviewComments ? `<p class="small" style="margin:.4rem 0 0">Admin comment: <i>${esc(e.reviewComments)}</i></p>` : ''}
        </div>
        <div class="btn-row">
          <a class="btn secondary" href="#/event/${e.id}">View public page</a>
          ${editable ? `<button class="btn secondary" id="edit-ev">✏️ Edit</button><button class="btn danger" id="cancel-ev">Cancel event</button>` : ''}
        </div>
      </div>
    </div>
    <div class="card">
      <div class="tabs">
        <button data-tab="regs">Registrations <span class="badge">${regs.filter(r => r.status !== 'CANCELLED').length}</span></button>
        <button data-tab="images">Images <span class="badge">${images.length}</span></button>
        <button data-tab="feedback">Feedback <span class="badge">${feedback.length}</span></button>
      </div>
      <div id="tab-regs">
        <div class="page-head">
          <p class="muted small" style="margin:0">${eventStarted
            ? 'Mark attendance for registered students, then issue certificates to those present.'
            : `Attendance can be marked from the event date (${fmtDate(e.eventDate)}).`}</p>
          ${pendingCerts ? `<button class="btn success" id="bulk-cert">🏅 Issue ${pendingCerts} certificate(s)</button>` : ''}
        </div>
        ${regs.length ? `<div class="table-wrap"><table>
          <thead><tr><th>Student</th><th>Department</th><th>Registered</th><th>Status</th><th>Attendance</th><th>Certificate</th></tr></thead>
          <tbody>${regs.map(r => `<tr>
            <td><b>${esc(r.studentName)}</b><br><span class="muted small">${esc(r.studentEmail)}</span></td>
            <td>${esc(r.studentDepartment || '-')}</td>
            <td class="small">${fmtDateTime(r.registrationDate)}</td>
            <td>${statusBadge(r.status)}</td>
            <td>${r.status === 'REGISTERED' && eventStarted && e.status !== 'CANCELLED' ? `<div class="btn-row">
                <button class="btn sm ${r.attendanceStatus === 'PRESENT' ? 'success' : 'secondary'}" data-att="${r.id}" data-s="PRESENT">✓ Present</button>
                <button class="btn sm ${r.attendanceStatus === 'ABSENT' ? 'danger' : 'secondary'}" data-att="${r.id}" data-s="ABSENT">✗ Absent</button></div>`
              : (r.attendanceStatus ? statusBadge(r.attendanceStatus) : '<span class="muted">-</span>')}</td>
            <td>${r.certificateNumber ? `<span class="cert-no small">${esc(r.certificateNumber)}</span>`
              : r.attendanceStatus === 'PRESENT' ? `<button class="btn sm" data-issue="${r.id}">Issue</button>` : '<span class="muted">-</span>'}</td>
          </tr>`).join('')}</tbody></table></div>` : empty('🙋', 'No registrations yet.')}
      </div>
      <div id="tab-images" class="hidden">
        ${isRole('COORDINATOR') ? `<form id="img-form" class="btn-row" style="margin-bottom:1rem">
          <input type="file" name="file" accept="image/png,image/jpeg,image/gif,image/webp" required style="max-width:340px">
          <button class="btn">⬆ Upload image</button></form>
          <p class="muted small">The first image is used as the event's cover picture. Max 10 MB.</p>` : ''}
        ${images.length ? `<div class="gallery">${images.map(i => `<div class="img"><img src="${esc(i.imageUrl)}" data-src="${esc(i.imageUrl)}" alt="">
          ${isRole('COORDINATOR') ? `<button class="btn danger sm" data-delimg="${i.id}">✕</button>` : ''}</div>`).join('')}</div>`
          : empty('🖼️', 'No images uploaded yet.')}
      </div>
      <div id="tab-feedback" class="hidden">
        ${feedback.length ? `<h3><span class="stars">${stars(rating.averageRating)}</span> ${rating.averageRating} / 5</h3>
          ${feedback.map(f => `<div class="feedback-item"><b>${esc(f.studentName)}</b> <span class="stars small">${stars(f.rating)}</span>
            <span class="muted small" style="float:right">${timeAgo(f.submittedAt)}</span><div>${esc(f.comments || '')}</div></div>`).join('')}`
          : empty('💬', 'No feedback yet.')}
      </div>
    </div>`;

  const showTab = t => {
    $$('.tabs button').forEach(b => b.classList.toggle('active', b.dataset.tab === t));
    ['regs', 'images', 'feedback'].forEach(x => $('#tab-' + x).classList.toggle('hidden', x !== t));
  };
  $$('.tabs button').forEach(b => b.onclick = () => showTab(b.dataset.tab));
  showTab(tab);
  const reload = t => pageManageEvent(id, t);

  const on = (sel, fn) => { const el = $(sel); if (el) el.onclick = fn; };
  on('#edit-ev', () => eventFormModal(e, () => reload('regs')));
  on('#cancel-ev', () => confirmDialog('Cancel event', `Cancel "${e.title}"? All registered students will be notified. This cannot be undone.`, async () => {
    if (await run(() => api('/events/' + id, { method: 'DELETE' }), 'Event cancelled')) reload('regs');
  }, 'Cancel event'));
  on('#bulk-cert', async () => {
    await run(async () => {
      const r = await api('/certificates/events/' + id, { method: 'POST' });
      toast(`Issued ${r.issued} certificate(s)`);
    });
    reload('regs');
  });
  $$('[data-att]').forEach(b => b.onclick = async () => {
    if (await run(() => api('/attendance', { method: 'POST', body: { registrationId: +b.dataset.att, status: b.dataset.s, checkInMethod: 'MANUAL' } }),
      'Marked ' + b.dataset.s.toLowerCase())) reload('regs');
  });
  $$('[data-issue]').forEach(b => b.onclick = async () => {
    if (await run(() => api('/certificates/registrations/' + b.dataset.issue, { method: 'POST' }), 'Certificate issued')) reload('regs');
  });
  const imgForm = $('#img-form');
  if (imgForm) imgForm.onsubmit = async ev => {
    ev.preventDefault();
    const fd = new FormData(imgForm);
    if (await run(() => api(`/events/${id}/images`, { method: 'POST', form: fd }), 'Image uploaded')) reload('images');
  };
  $$('[data-delimg]').forEach(b => b.onclick = ev => {
    ev.stopPropagation();
    confirmDialog('Delete image', 'Delete this image?', async () => {
      if (await run(() => api(`/events/${id}/images/${b.dataset.delimg}`, { method: 'DELETE' }), 'Image deleted')) reload('images');
    }, 'Delete');
  });
  $$('.gallery img').forEach(img => img.onclick = () => lightbox(img.dataset.src));
}

// ─── Page: Admin ───────────────────────────────────────────────────────
async function pageAdmin(tab = 'approvals') {
  if (!requireRole('ADMIN')) return;
  loader();
  state.categories = [];
  const [stats, pending, history, cats, users, events] = await Promise.all([
    api('/admin/stats'), api('/approvals/pending'), api('/approvals'), loadCategories(), api('/admin/users'), api('/events'),
  ]);

  app().innerHTML = `
    <div class="page-head"><h1>Admin Panel</h1></div>
    <div class="stats-grid">
      <div class="stat orange"><b>${stats.pendingApprovals}</b><span>Pending approvals</span></div>
      <div class="stat"><b>${stats.totalEvents}</b><span>Total events</span></div>
      <div class="stat blue"><b>${stats.totalUsers}</b><span>Users (${stats.students} students)</span></div>
      <div class="stat green"><b>${stats.totalRegistrations}</b><span>Registrations</span></div>
      <div class="stat"><b>${stats.certificatesIssued}</b><span>Certificates</span></div>
      <div class="stat orange"><b>${stats.feedbackCount}</b><span>Feedback</span></div>
    </div>
    <div class="card">
      <div class="tabs">
        <button data-tab="approvals">Pending approvals <span class="badge ${pending.length ? 'yellow' : ''}">${pending.length}</span></button>
        <button data-tab="events">All events <span class="badge">${events.length}</span></button>
        <button data-tab="categories">Categories <span class="badge">${cats.length}</span></button>
        <button data-tab="users">Users <span class="badge">${users.length}</span></button>
        <button data-tab="history">Approval history</button>
      </div>

      <div id="tab-approvals">
        ${pending.length ? `<div class="table-wrap"><table>
          <thead><tr><th>Event</th><th>Organizer</th><th>Date</th><th>Submitted</th><th>Decision</th></tr></thead>
          <tbody>${pending.map(a => `<tr>
            <td><a href="#/event/${a.eventId}"><b>${esc(a.eventTitle)}</b></a><br><span class="muted small">${esc(a.category)} · ${esc(a.venue)}</span></td>
            <td>${esc(a.organizer)}</td><td>${fmtDate(a.eventDate)}</td><td class="small">${timeAgo(a.submittedAt)}</td>
            <td><div class="btn-row">
              <button class="btn success sm" data-review="${a.id}" data-s="APPROVED" data-title="${esc(a.eventTitle)}">✓ Approve</button>
              <button class="btn danger sm" data-review="${a.id}" data-s="REJECTED" data-title="${esc(a.eventTitle)}">✗ Reject</button></div></td>
          </tr>`).join('')}</tbody></table></div>` : empty('✅', 'No events waiting for approval.')}
      </div>

      <div id="tab-events" class="hidden"><div class="table-wrap"><table>
        <thead><tr><th>Event</th><th>Organizer</th><th>Date</th><th>Registered</th><th>Approval</th><th>Status</th><th></th></tr></thead>
        <tbody>${events.map(e => `<tr>
          <td><a href="#/event/${e.id}"><b>${esc(e.title)}</b></a><br><span class="muted small">${esc(e.category)}</span></td>
          <td>${esc(e.organizer)}</td><td>${fmtDate(e.eventDate)}</td><td>${e.registeredCount}/${e.maxCapacity}</td>
          <td>${statusBadge(e.approvalStatus)}</td><td>${statusBadge(e.status)}</td>
          <td><div class="btn-row"><a class="btn secondary sm" href="#/manage/${e.id}">Details</a>
            ${e.status === 'UPCOMING' ? `<button class="btn danger sm" data-cancelev="${e.id}" data-title="${esc(e.title)}">Cancel</button>` : ''}</div></td>
        </tr>`).join('')}</tbody></table></div></div>

      <div id="tab-categories" class="hidden">
        <div class="page-head"><span></span><button class="btn" id="new-cat">+ New category</button></div>
        <div class="table-wrap"><table><thead><tr><th>Name</th><th>Description</th><th>Events</th><th></th></tr></thead>
        <tbody>${cats.map(c => `<tr><td><b>${esc(c.name)}</b></td><td>${esc(c.description || '')}</td>
          <td>${events.filter(e => e.categoryId === c.id).length}</td>
          <td><div class="btn-row"><button class="btn secondary sm" data-editcat="${c.id}">Edit</button>
            <button class="btn danger sm" data-delcat="${c.id}" data-name="${esc(c.name)}">Delete</button></div></td></tr>`).join('')}</tbody></table></div>
      </div>

      <div id="tab-users" class="hidden"><div class="table-wrap"><table>
        <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Department</th><th>Role</th><th>Joined</th></tr></thead>
        <tbody>${users.map(u => `<tr><td><b>${esc(u.name)}</b></td><td>${esc(u.email)}</td><td>${esc(u.phone || '-')}</td>
          <td>${esc(u.department || '-')}</td><td>${statusBadge(u.role)}</td><td class="small">${fmtDate(u.createdAt?.substring(0, 10))}</td></tr>`).join('')}</tbody></table></div></div>

      <div id="tab-history" class="hidden">${history.length ? `<div class="table-wrap"><table>
        <thead><tr><th>Event</th><th>Organizer</th><th>Status</th><th>Reviewed by</th><th>Comments</th><th>Reviewed</th></tr></thead>
        <tbody>${history.map(a => `<tr><td>${esc(a.eventTitle)}</td><td>${esc(a.organizer)}</td><td>${statusBadge(a.status)}</td>
          <td>${esc(a.reviewedBy || '-')}</td><td class="small">${esc(a.reviewComments || '-')}</td>
          <td class="small">${a.reviewedAt ? fmtDateTime(a.reviewedAt) : '-'}</td></tr>`).join('')}</tbody></table></div>` : empty('📜', 'No history yet.')}</div>
    </div>`;

  const tabs = ['approvals', 'events', 'categories', 'users', 'history'];
  const showTab = t => {
    $$('.tabs button').forEach(b => b.classList.toggle('active', b.dataset.tab === t));
    tabs.forEach(x => $('#tab-' + x).classList.toggle('hidden', x !== t));
  };
  $$('.tabs button').forEach(b => b.onclick = () => showTab(b.dataset.tab));
  showTab(tab);

  $$('[data-review]').forEach(b => b.onclick = () => {
    const approve = b.dataset.s === 'APPROVED';
    openModal((approve ? 'Approve' : 'Reject') + ': ' + b.dataset.title, `
      <div class="form-group"><label>Comments for the organizer ${approve ? '<span class="muted small">(optional)</span>' : ''}</label>
      <textarea id="rev-comments" placeholder="${approve ? 'Looks good!' : 'Reason for rejection'}"></textarea></div>`, {
      confirmText: approve ? 'Approve event' : 'Reject event', confirmClass: approve ? 'success' : 'danger',
      onConfirm: async () => {
        const ok = await run(() => api('/approvals/' + b.dataset.review, { method: 'PUT', body: { status: b.dataset.s, reviewComments: $('#rev-comments').value } }),
          approve ? 'Event approved - now visible to students' : 'Event rejected');
        if (ok) pageAdmin('approvals');
        return ok;
      },
    });
  });
  $$('[data-cancelev]').forEach(b => b.onclick = () => confirmDialog('Cancel event', `Cancel "${b.dataset.title}"? Registered students will be notified.`, async () => {
    if (await run(() => api('/events/' + b.dataset.cancelev, { method: 'DELETE' }), 'Event cancelled')) pageAdmin('events');
  }, 'Cancel event'));

  const catModal = c => openModal(c ? 'Edit category' : 'New category', `
      <form id="cat-form"><div class="form-group"><label>Name</label><input name="name" required value="${esc(c?.name)}"></div>
      <div class="form-group"><label>Description</label><textarea name="description">${esc(c?.description)}</textarea></div></form>`, {
    onConfirm: async () => {
      const f = $('#cat-form');
      if (!f.reportValidity()) return false;
      const body = Object.fromEntries(new FormData(f));
      const ok = await run(() => c ? api('/categories/' + c.id, { method: 'PUT', body }) : api('/categories', { method: 'POST', body }),
        c ? 'Category updated' : 'Category created');
      if (ok) pageAdmin('categories');
      return ok;
    },
  });
  $('#new-cat').onclick = () => catModal(null);
  $$('[data-editcat]').forEach(b => b.onclick = () => catModal(cats.find(c => c.id === +b.dataset.editcat)));
  $$('[data-delcat]').forEach(b => b.onclick = () => confirmDialog('Delete category', `Delete category "${b.dataset.name}"?`, async () => {
    if (await run(() => api('/categories/' + b.dataset.delcat, { method: 'DELETE' }), 'Category deleted')) pageAdmin('categories');
  }, 'Delete'));
}

// ─── Start ─────────────────────────────────────────────────────────────
router();
setInterval(() => { if (state.user) refreshUnread(); }, 30000);
