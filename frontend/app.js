const API = (window.LAUNDRY_API_URL || 'http://localhost:8080/api').replace(/\/$/, '');
const root = document.querySelector('#app');
const toastElement = document.querySelector('#toast');

const state = {
  token: localStorage.getItem('laundry-token'),
  user: null,
  authMode: 'login',
  view: 'overview',
  loading: false,
  services: [],
  addresses: [],
  slots: [],
  orders: [],
  dashboard: null,
  staff: [],
  histories: {},
  draftLines: [{}],
  orderQuery: '',
  orderStatus: '',
};

const nextStatus = {
  PENDING: 'PICKUP_ASSIGNED',
  PICKUP_ASSIGNED: 'COLLECTED',
  COLLECTED: 'PROCESSING',
  PROCESSING: 'READY',
  READY: 'OUT_FOR_DELIVERY',
  OUT_FOR_DELIVERY: 'DELIVERED',
};

const escapeHtml = (value) => String(value ?? '').replace(/[&<>"']/g, character => ({
  '&': '&amp;',
  '<': '&lt;',
  '>': '&gt;',
  '"': '&quot;',
  "'": '&#39;',
}[character]));

const money = (value) => new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 2,
  minimumFractionDigits: 0,
}).format(Number(value || 0));

const readable = (value) => String(value || '')
  .toLowerCase()
  .replaceAll('_', ' ')
  .replace(/\b\w/g, character => character.toUpperCase());

const parseAppDate = (value) => {
  const raw = String(value || '');
  const hasTimezone = /(?:Z|[+-]\d{2}:\d{2})$/i.test(raw);
  const localDateTime = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(?::\d{2}(?:\.\d{1,9})?)?$/.test(raw);
  return new Date(localDateTime && !hasTimezone ? raw + '+05:30' : raw);
};

const dateTime = (value) => {
  if (!value) return '—';
  const parsed = parseAppDate(value);
  return Number.isNaN(parsed.valueOf())
    ? value
    : parsed.toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short', timeZone: 'Asia/Kolkata' });
};

const dateOnly = (value) => {
  if (!value) return '—';
  const parsed = parseAppDate(value);
  return Number.isNaN(parsed.valueOf())
    ? value
    : parsed.toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', timeZone: 'Asia/Kolkata' });
};

const initials = (name) => String(name || 'U')
  .trim()
  .split(/\s+/)
  .slice(0, 2)
  .map(part => part[0])
  .join('')
  .toUpperCase();

function showToast(message, isError = false) {
  toastElement.textContent = message;
  toastElement.classList.toggle('error', isError);
  toastElement.classList.add('visible');
  window.clearTimeout(showToast.timeout);
  showToast.timeout = window.setTimeout(() => toastElement.classList.remove('visible'), 3500);
}

async function request(path, options = {}) {
  const response = await fetch(`${API}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(state.token ? { Authorization: `Bearer ${state.token}` } : {}),
      ...options.headers,
    },
  });
  const body = response.status === 204 ? null : await response.json().catch(() => null);

  if (!response.ok) {
    if (response.status === 401 && state.token) signOut(false);
    throw new Error(body?.message || body?.error || `Request failed (${response.status})`);
  }

  return body;
}

function logo() {
  return `<div class="brand-lockup">
    <span class="brand-mark" aria-hidden="true">✳</span>
    <span><span class="brand-name">FreshFold</span><span class="brand-caption">Laundry, made lighter</span></span>
  </div>`;
}

function renderAuth() {
  root.innerHTML = `<div class="auth-screen">
    <section class="auth-story">
      ${logo()}
      <div class="story-copy">
        <p class="eyebrow">A little more breathing room</p>
        <h1>Clean clothes.<br>Clear head.</h1>
        <p>Schedule a pickup, keep tabs on every order, and let laundry find its way off your list.</p>
      </div>
      <div class="story-note"><span>✦</span><span>Thoughtful care from pickup to fresh-folded delivery.</span></div>
    </section>
    <section class="auth-panel">
      <div class="auth-card">
        <p class="eyebrow">Your laundry, in good hands</p>
        <h2>${state.authMode === 'login' ? 'Welcome back' : 'Create your account'}</h2>
        <p>${state.authMode === 'login' ? 'Sign in to book a pickup or check your latest order.' : 'A few details and your first pickup is on its way.'}</p>
        <div class="mode-switch" role="tablist" aria-label="Account access">
          <button class="${state.authMode === 'login' ? 'active' : ''}" data-action="auth-mode" data-mode="login" role="tab" aria-selected="${state.authMode === 'login'}">Sign in</button>
          <button class="${state.authMode === 'register' ? 'active' : ''}" data-action="auth-mode" data-mode="register" role="tab" aria-selected="${state.authMode === 'register'}">Create account</button>
        </div>
        <form class="auth-form" data-form="auth">
          ${state.authMode === 'register' ? `<div class="field"><label for="fullName">Full name</label><input id="fullName" name="fullName" autocomplete="name" maxlength="120" required></div>
          <div class="field"><label for="phone">Phone (optional)</label><input id="phone" name="phone" type="tel" autocomplete="tel" maxlength="30"></div>` : ''}
          <div class="field"><label for="email">Email address</label><input id="email" name="email" type="email" autocomplete="email" required></div>
          <div class="field"><label for="password">Password</label><input id="password" name="password" type="password" autocomplete="${state.authMode === 'login' ? 'current-password' : 'new-password'}" minlength="8" required></div>
          <button class="button primary" type="submit">${state.authMode === 'login' ? 'Sign in' : 'Create account'} <span aria-hidden="true">→</span></button>
          <p class="form-error hidden" data-error></p>
        </form>
        <div class="demo-hint"><strong>Local operations demo</strong>admin@laundry.local · Laundry123!</div>
      </div>
    </section>
  </div>`;
}

function roleLabel(role) {
  return ({
    ADMIN: 'Operations administrator',
    CUSTOMER: 'Customer account',
    LAUNDRY_STAFF: 'Laundry team',
    DELIVERY_STAFF: 'Delivery team',
  })[role] || readable(role);
}

function navigation() {
  if (state.user.role === 'ADMIN') {
    return [
      ['overview', '◫', 'Overview'],
      ['orders', '▤', 'Orders'],
      ['services', '✳', 'Services'],
      ['staff', '♙', 'Team'],
    ];
  }
  if (state.user.role === 'CUSTOMER') {
    return [
      ['overview', '◫', 'Home'],
      ['new-order', '＋', 'New order'],
      ['orders', '▤', 'My orders'],
      ['account', '◎', 'Account'],
    ];
  }
  return [
    ['overview', '◫', 'Overview'],
    ['work', '▤', 'My work'],
  ];
}

function renderShell() {
  const nav = navigation();
  const activeLabel = nav.find(([view]) => view === state.view)?.[2] || 'Overview';
  root.innerHTML = `<div class="app-shell">
    <aside class="sidebar">
      ${logo()}
      <div class="nav-label">Workspace</div>
      <nav class="nav-list" aria-label="Main navigation">
        ${nav.map(([view, icon, label]) => `<button class="nav-link ${state.view === view ? 'active' : ''}" data-view="${view}"><span class="nav-icon" aria-hidden="true">${icon}</span><span>${label}</span></button>`).join('')}
      </nav>
      <div class="sidebar-spacer"></div>
      <div class="sidebar-help"><strong>Need a hand?</strong><p>Our team is here if you need help with a pickup or order.</p><a href="mailto:hello@freshfold.local">Contact support ↗</a></div>
      <div class="user-chip">
        <span class="avatar">${escapeHtml(initials(state.user.fullName))}</span>
        <span class="user-meta"><strong>${escapeHtml(state.user.fullName)}</strong><small>${escapeHtml(roleLabel(state.user.role))}</small></span>
        <button class="icon-button" data-action="sign-out" title="Sign out" aria-label="Sign out">↗</button>
      </div>
    </aside>
    <main class="main-area">
      <header class="topbar">
        <div class="mobile-brand"><span class="brand-mark">✳</span>FreshFold</div>
        <div class="crumb">Workspace <span aria-hidden="true">/</span> <strong>${escapeHtml(activeLabel)}</strong></div>
        <div class="topbar-right"><span class="date-label">${new Date().toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', timeZone: 'Asia/Kolkata' })}</span><button class="icon-button" data-action="refresh" title="Refresh" aria-label="Refresh">↻</button></div>
      </header>
      <section class="page-content">${state.loading ? '<div class="loading">Getting everything ready…</div>' : renderPage()}</section>
    </main>
  </div>`;
}

function pageHeading(title, description, action = '') {
  return `<div class="page-heading"><div><p class="eyebrow">FreshFold workspace</p><h1>${title}</h1><p>${description}</p></div>${action ? `<div class="heading-actions">${action}</div>` : ''}</div>`;
}

function metric(label, value, note, symbol) {
  return `<article class="metric-card"><div class="metric-top"><span>${label}</span><span class="metric-symbol">${symbol}</span></div><div class="metric-number">${value}</div><div class="metric-note">${note}</div></article>`;
}

function statusPill(status) {
  const className = String(status || '').toLowerCase().replaceAll('_', '-');
  return `<span class="status-pill ${escapeHtml(className)}">${escapeHtml(readable(status))}</span>`;
}

function emptyState(title, detail, action = '') {
  return `<div class="empty-state"><strong>${escapeHtml(title)}</strong>${escapeHtml(detail)}${action ? `<div style="margin-top:14px">${action}</div>` : ''}</div>`;
}

function serviceCard(service) {
  const icons = { 'Wash & Fold': '✳', Ironing: '⌁', 'Dry Cleaning': '◌', 'Stain Treatment': '✦' };
  return `<div class="service-mini"><span class="service-icon">${icons[service.name] || '✳'}</span><strong>${escapeHtml(service.name)}</strong><small>${escapeHtml(service.description || `Care priced per ${service.unit}.`)}</small><div class="price">${money(service.price)} <span class="muted">/ ${escapeHtml(service.unit)}</span></div></div>`;
}

function compactOrder(order) {
  const items = (order.items || []).map(item => `${item.quantity} ${escapeHtml(item.garmentType)}`).join(', ');
  return `<article class="order-row">
    <div><div class="order-id">${escapeHtml(order.orderCode)}</div><div class="order-subline">${escapeHtml(dateOnly(order.createdAt))} · ${items || 'Laundry order'}</div></div>
    ${statusPill(order.status)}
    <div class="order-price">${money(order.estimatedTotal)}</div>
  </article>`;
}

function staffOptions(role, currentId) {
  const eligibleStaff = state.staff.filter(member => member.role === role);
  const current = eligibleStaff.find(member => member.id === currentId);
  const currentOption = current
    ? `<option value="${current.id}" selected>${escapeHtml(current.fullName)}</option>`
    : '<option value="" selected>Leave unchanged</option>';
  return `${currentOption}${eligibleStaff.filter(member => member.id !== currentId).map(member => `<option value="${member.id}">${escapeHtml(member.fullName)}</option>`).join('')}`;
}

function assignmentForm(order) {
  if (state.user.role !== 'ADMIN') return '';
  return `<div class="order-extra"><form class="assignment-form" data-form="assignment" data-id="${order.id}">
    <p class="form-note">Assigned: pickup ${escapeHtml(order.pickupStaffName || '—')} · laundry ${escapeHtml(order.laundryStaffName || '—')} · delivery ${escapeHtml(order.deliveryStaffName || '—')}</p>
    ${state.staff.length ? `<div class="assignment-fields">
      <div class="field"><label>Pickup / delivery</label><select name="pickupStaffId">${staffOptions('DELIVERY_STAFF', order.pickupStaffId)}</select></div>
      <div class="field"><label>Laundry team</label><select name="laundryStaffId">${staffOptions('LAUNDRY_STAFF', order.laundryStaffId)}</select></div>
      <div class="field"><label>Delivery</label><select name="deliveryStaffId">${staffOptions('DELIVERY_STAFF', order.deliveryStaffId)}</select></div>
      <button class="button soft small-button" type="submit">Save team</button>
    </div>` : '<p class="form-note">Add staff accounts before assigning work.</p>'}
  </form></div>`;
}

function measurementForm(order) {
  const canRecord = ['COLLECTED', 'PROCESSING'].includes(order.status)
    && ['ADMIN', 'LAUNDRY_STAFF', 'DELIVERY_STAFF'].includes(state.user.role);
  if (!canRecord) return '';
  return `<div class="order-extra"><form class="measurement-form" data-form="measurement" data-id="${order.id}">
    <p class="form-note">Record the final laundry count so the invoice can reflect the actual item total.</p>
    <div class="assignment-fields">
      <div class="field"><label>Actual weight (kg)</label><input name="actualWeightKg" type="number" min="0.01" step="0.01" value="${order.actualWeightKg ?? ''}" placeholder="Optional"></div>
      <div class="field"><label>Actual item count</label><input name="actualItemCount" type="number" min="1" step="1" value="${order.actualItemCount ?? ''}" placeholder="Optional"></div>
      <button class="button soft small-button" type="submit">Save measurements</button>
    </div>
  </form></div>`;
}

function customerDashboard() {
  const activeOrders = state.orders.filter(order => order.status !== 'DELIVERED' && order.status !== 'CANCELLED');
  const lastOrder = state.orders.slice(0, 1);
  const action = `<button class="button primary" data-view="new-order">＋ Book a pickup</button>`;
  return `${pageHeading(`Hello, ${escapeHtml((state.user.fullName || '').split(' ')[0])}`, 'A calmer laundry day starts with one small step.', action)}
    <section class="hero-card"><span class="hero-orbit" aria-hidden="true">✳</span><div class="hero-copy"><p class="eyebrow">Your next fresh start</p><h1>We’ll take it from here.</h1><p>Choose the care your clothes need and a pickup time that works for you.</p></div><button class="button" data-view="new-order">Schedule a pickup <span aria-hidden="true">→</span></button></section>
    <div class="metric-grid">
      ${metric('In progress', activeOrders.length, 'Orders being cared for', '◌')}
      ${metric('Completed', state.orders.filter(order => order.status === 'DELIVERED').length, 'Fresh folds returned', '✓')}
      ${metric('Saved addresses', state.addresses.length, 'Pickup places on file', '⌂')}
      ${metric('Pickup windows', state.slots.filter(slot => slot.remaining > 0).length, 'Available to choose', '◷')}
    </div>
    <div class="content-grid">
      <section class="panel"><div class="panel-header"><div><h2>Recent orders</h2><p>Keep an eye on what’s in motion.</p></div><button class="panel-link" data-view="orders">All orders →</button></div><div class="panel-body"><div class="order-list">${lastOrder.length ? lastOrder.map(compactOrder).join('') : emptyState('Nothing in the wash yet', 'Book a pickup when you’re ready.', '<button class="button soft small-button" data-view="new-order">Create your first order</button>')}</div></div></section>
      <section class="panel"><div class="panel-header"><div><h2>Care menu</h2><p>Good care for every kind of day.</p></div></div><div class="panel-body"><div class="service-mini-grid">${state.services.slice(0, 4).map(serviceCard).join('') || emptyState('Services are loading', 'Refresh in a moment.')}</div></div></section>
    </div>`;
}

function adminDashboard() {
  const dashboard = state.dashboard || {};
  const orders = dashboard.recentOrders || state.orders.slice(0, 8);
  const action = `<button class="button soft" data-view="orders">View order desk →</button>`;
  return `${pageHeading('Operations overview', 'A clear view of today’s laundry, from intake to handoff.', action)}
    <div class="metric-grid">
      ${metric('All orders', dashboard.totalOrders ?? 0, 'Across the service', '▤')}
      ${metric('Needs attention', dashboard.pendingOrders ?? 0, 'Waiting for pickup assignment', '◷')}
      ${metric('In process', dashboard.processingOrders ?? 0, 'Currently being cared for', '◌')}
      ${metric('Recorded revenue', money(dashboard.revenue), 'Payments marked as received', '₹')}
    </div>
    <section class="panel"><div class="panel-header"><div><h2>Latest orders</h2><p>Review recent customer requests and move work along.</p></div><button class="panel-link" data-view="orders">Open order desk →</button></div><div class="panel-body"><div class="order-list">${orders.length ? orders.map(compactOrder).join('') : emptyState('No orders yet', 'New customer bookings will appear here.')}</div></div></section>`;
}

function staffDashboard() {
  const currentOrders = state.orders.filter(order => order.status !== 'DELIVERED' && order.status !== 'CANCELLED');
  return `${pageHeading(`Good day, ${escapeHtml((state.user.fullName || '').split(' ')[0])}`, 'Your assigned laundry work is gathered here.', `<button class="button soft" data-view="work">Open work queue →</button>`)}
    <div class="metric-grid">
      ${metric('Assigned to you', state.orders.length, 'Orders in your queue', '▤')}
      ${metric('Active today', currentOrders.length, 'Still moving through the service', '◌')}
      ${metric('Ready to move', state.orders.filter(order => nextStatus[order.status]).length, 'Orders with a next step', '→')}
      ${metric('Completed', state.orders.filter(order => order.status === 'DELIVERED').length, 'Delivered to customers', '✓')}
    </div>
    <section class="panel"><div class="panel-header"><div><h2>Your latest work</h2><p>Only orders assigned to your team are shown.</p></div></div><div class="panel-body"><div class="order-list">${state.orders.slice(0, 5).map(orderCard).join('') || emptyState('No assigned orders', 'Your work queue is clear for now.')}</div></div></section>`;
}

function orderCard(order) {
  const isAdmin = state.user.role === 'ADMIN';
  const isCustomer = state.user.role === 'CUSTOMER';
  const allowed = isAdmin
    || (state.user.role === 'DELIVERY_STAFF' && ['PICKUP_ASSIGNED', 'READY'].includes(order.status))
    || (state.user.role === 'LAUNDRY_STAFF' && ['COLLECTED', 'PROCESSING'].includes(order.status));
  const next = nextStatus[order.status];
  const actionButton = next && allowed
    ? `<button class="button primary small-button" data-action="advance-order" data-id="${order.id}" data-next="${next}">Move to ${escapeHtml(readable(next))}</button>`
    : '';
  const items = (order.items || []).map(item => `<li>${item.quantity} × ${escapeHtml(item.garmentType)} <span class="muted">· ${escapeHtml(item.serviceName)}</span></li>`).join('');
  const history = state.histories[order.id];
  const historyPanel = history
    ? `<div class="order-extra"><ul class="history-list">${history.map(event => `<li><span><strong>${escapeHtml(readable(event.toStatus))}</strong> · ${escapeHtml(event.note || '')}</span><span>${escapeHtml(dateTime(event.changedAt))}</span></li>`).join('') || '<li>No status updates yet.</li>'}</ul></div>`
    : '';
  const otp = isCustomer && order.deliveryOtp
    ? `<div class="order-extra"><div class="delivery-code">Your delivery code: ${escapeHtml(order.deliveryOtp)}</div><form class="inline-otp" data-form="delivery-confirm" data-id="${order.id}"><div class="field"><label for="otp-${order.id}">Confirm delivery</label><input id="otp-${order.id}" name="otp" inputmode="numeric" pattern="[0-9]{6}" minlength="6" maxlength="6" placeholder="6-digit code" required></div><button class="button soft small-button" type="submit">Confirm</button></form></div>`
    : '';
  const paymentAction = isCustomer && ['READY', 'OUT_FOR_DELIVERY', 'DELIVERED'].includes(order.status)
    ? `<button class="button soft small-button" data-action="record-payment" data-id="${order.id}">Record demo payment</button>`
    : '';
  return `<article class="order-row order-card">
    <div class="order-main"><div class="order-id">${escapeHtml(order.orderCode)} · ${escapeHtml(dateOnly(order.createdAt))}</div><div class="order-subline">${escapeHtml(order.address?.line1 || 'Address saved')} · Pickup ${escapeHtml(dateTime(order.pickupStartsAt))}</div><ul class="order-items">${items}</ul></div>
    ${statusPill(order.status)}
    <div class="order-price">${money(order.estimatedTotal)}</div>
    <div class="order-actions"><button class="button soft small-button" data-action="track-order" data-id="${order.id}">${history ? 'Hide updates' : 'Track updates'}</button>${actionButton}${paymentAction}</div>
    ${assignmentForm(order)}${measurementForm(order)}${otp}${historyPanel}
  </article>`;
}

function ordersPage() {
  const isAdmin = state.user.role === 'ADMIN';
  const isStaff = state.user.role !== 'ADMIN' && state.user.role !== 'CUSTOMER';
  const heading = isAdmin
    ? pageHeading('Order desk', 'Search orders and keep every handoff moving.')
    : isStaff
      ? pageHeading('My work', 'Review assigned orders and update the next service step.')
      : pageHeading('My orders', 'Follow each pickup from the first scan to the fresh-folded finish.', '<button class="button primary" data-view="new-order">＋ Book a pickup</button>');
  const search = isAdmin ? `<form class="search-row" data-form="order-search"><input class="search-box" name="query" value="${escapeHtml(state.orderQuery)}" placeholder="Search order, customer, or email"><select class="search-box" name="status"><option value="">Every status</option>${Object.keys(nextStatus).concat('DELIVERED').map(status => `<option value="${status}" ${state.orderStatus === status ? 'selected' : ''}>${escapeHtml(readable(status))}</option>`).join('')}</select><button class="button soft small-button" type="submit">Search</button></form>` : '';
  const listTitle = isAdmin ? 'All orders' : isStaff ? 'Assigned orders' : 'Order history';
  const listDescription = isAdmin
    ? 'Use the status actions to update a service step.'
    : isStaff
      ? 'Only orders assigned to your team are shown.'
      : 'Your current and completed pickups.';
  const emptyTitle = isAdmin ? 'No matching orders' : isStaff ? 'No assigned orders' : 'No orders yet';
  const emptyDetail = isAdmin
    ? 'Try a different search.'
    : isStaff
      ? 'Your work queue is clear for now.'
      : 'Your next pickup can be booked in a few taps.';
  return `${heading}<section class="panel"><div class="panel-header"><div><h2>${listTitle}</h2><p>${listDescription}</p></div></div><div class="panel-body">${search}<div class="order-list">${state.orders.map(orderCard).join('') || emptyState(emptyTitle, emptyDetail)}</div></div></section>`;
}

function serviceOptions(selectedId) {
  return `<option value="">Choose a service</option>${state.services.map(service => `<option value="${service.id}" data-price="${service.price}" ${Number(selectedId) === service.id ? 'selected' : ''}>${escapeHtml(service.name)} · ${money(service.price)}/${escapeHtml(service.unit)}</option>`).join('')}`;
}

function bookingLine(index) {
  const line = state.draftLines[index] || {};
  return `<div class="booking-line order-line" data-index="${index}">
    <div class="field"><label for="service-${index}">Care service</label><select id="service-${index}" name="serviceId" required>${serviceOptions(line.serviceId)}</select></div>
    <div class="field"><label for="garment-${index}">Garment or bag</label><input id="garment-${index}" name="garmentType" value="${escapeHtml(line.garmentType || '')}" placeholder="Everyday clothes" maxlength="100" required></div>
    <div class="field"><label for="quantity-${index}">Quantity</label><input id="quantity-${index}" name="quantity" type="number" min="1" max="100" value="${Number(line.quantity) || 1}" required></div>
    <button class="line-remove" type="button" data-action="remove-line" data-index="${index}" aria-label="Remove item">×</button>
  </div>`;
}

function bookingPage() {
  const addressOptions = state.addresses.map(address => `<option value="${address.id}">${escapeHtml(address.label)} · ${escapeHtml(address.line1)}, ${escapeHtml(address.city)}</option>`).join('');
  const slotOptions = state.slots.filter(slot => slot.remaining > 0).map(slot => `<option value="${slot.id}">${escapeHtml(dateTime(slot.startsAt))} · ${slot.remaining} spaces left</option>`).join('');
  const hasServices = state.services.length > 0;
  return `${pageHeading('Book a pickup', 'Tell us what needs care and choose a time that suits your day.')}
    <div class="booking-layout">
      <div class="stack">
        <section class="panel"><div class="panel-header"><div><h2>Your laundry list</h2><p>Add the care service and a simple description for each line.</p></div></div><div class="panel-body">
          ${!hasServices ? `<div class="notice warning">The service menu is unavailable right now. Please refresh before creating an order.</div>` : ''}
          <form data-form="booking" id="booking-form">
            <div class="booking-lines">${state.draftLines.map((_, index) => bookingLine(index)).join('')}</div>
            <button class="button soft small-button" style="margin-top:12px" type="button" data-action="add-line">＋ Add another item</button>
            <div class="form-grid" style="margin-top:19px">
              <div class="field"><label for="addressId">Pickup address</label><select id="addressId" name="addressId" required ${state.addresses.length ? '' : 'disabled'}><option value="">Choose an address</option>${addressOptions}</select></div>
              <div class="field"><label for="pickupSlotId">Pickup window</label><select id="pickupSlotId" name="pickupSlotId" required><option value="">Choose a time</option>${slotOptions}</select></div>
              <div class="field full"><label for="notes">Pickup notes (optional)</label><textarea id="notes" name="notes" maxlength="500" placeholder="Gate code, landmarks, or special handling"></textarea></div>
            </div>
            <div class="booking-total"><span>Estimated item total</span><strong id="booking-estimate">${money(0)}</strong></div>
            <p class="form-note">The final invoice may change after the laundry team records the actual item count.</p>
            <div class="form-footer"><p class="form-error hidden" data-error></p><button class="button primary" type="submit" ${!hasServices || !state.addresses.length || !slotOptions ? 'disabled' : ''}>Confirm pickup request →</button></div>
          </form>
        </div></section>
        <section class="panel"><div class="panel-header"><div><h2>Add a pickup address</h2><p>Save a place for collection and delivery.</p></div></div><div class="panel-body">
          <form data-form="address" class="form-grid">
            <div class="field"><label for="label">Address label</label><input id="label" name="label" placeholder="Home, work…" maxlength="40" required></div>
            <div class="field"><label for="postalCode">Postal code</label><input id="postalCode" name="postalCode" maxlength="20" required></div>
            <div class="field full"><label for="line1">Street address</label><input id="line1" name="line1" autocomplete="street-address" maxlength="200" required></div>
            <div class="field"><label for="line2">Apartment or unit (optional)</label><input id="line2" name="line2" maxlength="200"></div>
            <div class="field"><label for="city">City</label><input id="city" name="city" autocomplete="address-level2" maxlength="100" required></div>
            <div class="field full"><label for="instructions">Instructions (optional)</label><input id="instructions" name="instructions" maxlength="500" placeholder="Anything our driver should know?"></div>
            <div class="field full"><button class="button soft" type="submit">Save address</button></div>
          </form>
        </div></section>
      </div>
      <div class="stack">
        <section class="panel"><div class="panel-header"><div><h2>Pickup windows</h2><p>Choose an open time in your order.</p></div></div><div class="panel-body">${state.slots.filter(slot => slot.remaining > 0).map(slot => `<div class="address-card"><strong>${escapeHtml(dateTime(slot.startsAt))}</strong><p>${slot.remaining} of ${slot.capacity} pickup spots available</p></div>`).join('') || emptyState('No pickup times available', 'Please check back soon.')}</div></section>
        <section class="panel"><div class="panel-header"><div><h2>Our care menu</h2><p>Clear, per-item pricing.</p></div></div><div class="panel-body"><div class="service-mini-grid">${state.services.map(serviceCard).join('') || emptyState('No services to show', 'Refresh to reload the menu.')}</div></div></section>
        <div class="notice">Your estimate uses the current service prices. The final invoice is prepared by the laundry team when your order is ready.</div>
      </div>
    </div>`;
}

function accountPage() {
  return `${pageHeading('Your account', 'Manage your contact details and pickup places.')}
    <div class="content-grid">
      <section class="panel"><div class="panel-header"><div><h2>Profile</h2><p>Your account details.</p></div></div><div class="panel-body"><div class="staff-card"><span class="avatar">${escapeHtml(initials(state.user.fullName))}</span><div><strong>${escapeHtml(state.user.fullName)}</strong><small>${escapeHtml(state.user.email)}${state.user.phone ? ` · ${escapeHtml(state.user.phone)}` : ''}</small></div></div><p class="form-note">Account role: ${escapeHtml(roleLabel(state.user.role))}</p></div></section>
      <section class="panel"><div class="panel-header"><div><h2>Saved addresses</h2><p>Pickup and return locations.</p></div><button class="panel-link" data-view="new-order">Add address →</button></div><div class="panel-body">${state.addresses.map(address => `<div class="address-card"><strong>${escapeHtml(address.label)}</strong><p>${escapeHtml(address.line1)}${address.line2 ? `, ${escapeHtml(address.line2)}` : ''}<br>${escapeHtml(address.city)} · ${escapeHtml(address.postalCode)}</p></div>`).join('') || emptyState('No addresses saved', 'Add an address when booking your first pickup.')}</div></section>
    </div>`;
}

function adminServicesPage() {
  return `${pageHeading('Service menu', 'Set the services and prices customers can choose from.')}
    <div class="content-grid">
      <section class="panel"><div class="panel-header"><div><h2>Available services</h2><p>Inactive services remain visible to operations only.</p></div></div><div class="panel-body"><div class="table-wrap"><table class="service-table"><thead><tr><th>Service</th><th>Unit</th><th>Price</th><th>State</th><th></th></tr></thead><tbody>${state.services.map(service => `<tr><td><strong>${escapeHtml(service.name)}</strong><br><span class="muted small">${escapeHtml(service.description || '')}</span></td><td>${escapeHtml(service.unit)}</td><td>${money(service.price)}</td><td>${service.active ? 'Active' : 'Hidden'}</td><td><button class="button soft small-button" data-action="toggle-service" data-id="${service.id}" data-active="${service.active}">${service.active ? 'Hide' : 'Enable'}</button></td></tr>`).join('') || `<tr><td colspan="5">No services found.</td></tr>`}</tbody></table></div></div></section>
      <section class="panel"><div class="panel-header"><div><h2>Add a service</h2><p>New services become available to customers.</p></div></div><div class="panel-body"><form data-form="service" class="form-grid">
        <div class="field full"><label for="service-name">Service name</label><input id="service-name" name="name" maxlength="100" required></div>
        <div class="field full"><label for="service-description">Description</label><textarea id="service-description" name="description" maxlength="500"></textarea></div>
        <div class="field"><label for="service-unit">Unit</label><input id="service-unit" name="unit" value="item" maxlength="30" required></div>
        <div class="field"><label for="service-price">Price (₹)</label><input id="service-price" name="price" type="number" min="0.01" step="0.01" required></div>
        <div class="field full"><button class="button primary" type="submit">Add service</button></div>
      </form></div></section>
    </div>`;
}

function staffPage() {
  return `${pageHeading('Your team', 'Active laundry and delivery staff accounts.')}
    <div class="content-grid">
      <section class="panel"><div class="panel-header"><div><h2>Staff directory</h2><p>Team members available for order assignment.</p></div></div><div class="panel-body">${state.staff.map(member => `<div class="staff-card"><span class="avatar">${escapeHtml(initials(member.fullName))}</span><div><strong>${escapeHtml(member.fullName)}</strong><small>${escapeHtml(member.email)}${member.phone ? ` · ${escapeHtml(member.phone)}` : ''}</small></div><span class="role-tag">${escapeHtml(readable(member.role))}</span><button class="button soft small-button staff-remove-button" type="button" data-action="remove-staff" data-id="${member.id}" aria-label="Remove ${escapeHtml(member.fullName)} from active staff" title="Remove from active staff">Remove</button></div>`).join('') || emptyState('No staff accounts yet', 'Add a laundry or delivery team member to get started.')}</div></section>
      <section class="panel"><div class="panel-header"><div><h2>Add a team member</h2><p>They can sign in with the password you set.</p></div></div><div class="panel-body"><form data-form="staff" class="form-grid">
        <div class="field full"><label for="staff-name">Full name</label><input id="staff-name" name="fullName" maxlength="120" required></div>
        <div class="field full"><label for="staff-email">Email</label><input id="staff-email" name="email" type="email" required></div>
        <div class="field full"><label for="staff-phone">Phone (optional)</label><input id="staff-phone" name="phone" type="tel" maxlength="30"></div>
        <div class="field full"><label for="staff-role">Team role</label><select id="staff-role" name="role"><option value="LAUNDRY_STAFF">Laundry team</option><option value="DELIVERY_STAFF">Pickup and delivery</option></select></div>
        <div class="field full"><label for="staff-password">Temporary password</label><input id="staff-password" name="password" type="password" minlength="8" autocomplete="new-password" required></div>
        <div class="field full"><button class="button primary" type="submit">Add team member</button></div>
      </form></div></section>
    </div>`;
}

function renderPage() {
  if (state.user.role === 'ADMIN') {
    if (state.view === 'orders') return ordersPage();
    if (state.view === 'services') return adminServicesPage();
    if (state.view === 'staff') return staffPage();
    return adminDashboard();
  }
  if (state.user.role === 'CUSTOMER') {
    if (state.view === 'new-order') return bookingPage();
    if (state.view === 'orders') return ordersPage();
    if (state.view === 'account') return accountPage();
    return customerDashboard();
  }
  if (state.view === 'work') return ordersPage();
  return staffDashboard();
}

function captureDraftLines() {
  return [...root.querySelectorAll('.order-line')].map(row => ({
    serviceId: row.querySelector('[name="serviceId"]').value,
    garmentType: row.querySelector('[name="garmentType"]').value,
    quantity: row.querySelector('[name="quantity"]').value,
  }));
}

function updateBookingEstimate() {
  const estimateElement = root.querySelector('#booking-estimate');
  if (!estimateElement) return;
  const total = [...root.querySelectorAll('.order-line')].reduce((sum, row) => {
    const serviceId = Number(row.querySelector('[name="serviceId"]').value);
    const quantity = Number(row.querySelector('[name="quantity"]').value || 0);
    const service = state.services.find(item => item.id === serviceId);
    return sum + (service ? Number(service.price) * quantity : 0);
  }, 0);
  estimateElement.textContent = money(total);
}

async function loadData() {
  if (!state.user || !state.token) return;
  state.loading = true;
  renderShell();

  const safeRequest = async (path, fallback) => {
    try { return await request(path); } catch { return fallback; }
  };

  if (state.user.role === 'ADMIN') {
    const query = new URLSearchParams({ page: '0', size: '50', sort: 'createdAt', direction: 'desc' });
    if (state.orderQuery) query.set('query', state.orderQuery);
    if (state.orderStatus) query.set('status', state.orderStatus);
    const [dashboard, page, services, staff] = await Promise.all([
      safeRequest('/admin/dashboard', null),
      safeRequest(`/admin/orders?${query.toString()}`, { content: [] }),
      safeRequest('/admin/services', []),
      safeRequest('/admin/staff', []),
    ]);
    state.dashboard = dashboard;
    state.orders = page?.content || [];
    state.services = services || [];
    state.staff = staff || [];
  } else if (state.user.role === 'CUSTOMER') {
    const [services, addresses, slots, orders] = await Promise.all([
      safeRequest('/services', []),
      safeRequest('/addresses', []),
      safeRequest('/pickup-slots', []),
      safeRequest('/orders', []),
    ]);
    state.services = services || [];
    state.addresses = addresses || [];
    state.slots = slots || [];
    state.orders = orders || [];
  } else {
    state.orders = await safeRequest('/staff/orders', []);
  }

  state.loading = false;
  renderShell();
}

async function signInOrRegister(form) {
  const formData = new FormData(form);
  const payload = Object.fromEntries(formData.entries());
  const errorElement = form.querySelector('[data-error]');
  errorElement?.classList.add('hidden');

  try {
    const result = await request(`/auth/${state.authMode}`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
    state.token = result.token;
    state.user = result.user;
    localStorage.setItem('laundry-token', result.token);
    state.view = 'overview';
    state.draftLines = [{}];
    await loadData();
  } catch (error) {
    if (errorElement) {
      errorElement.textContent = error.message;
      errorElement.classList.remove('hidden');
    }
  }
}

function signOut(showMessage = true) {
  state.token = null;
  state.user = null;
  localStorage.removeItem('laundry-token');
  if (showMessage) showToast('You have signed out.');
  renderAuth();
}

async function addAddress(form) {
  const address = Object.fromEntries(new FormData(form).entries());
  await request('/addresses', { method: 'POST', body: JSON.stringify(address) });
  showToast('Address saved. You can use it for this pickup.');
  await loadData();
  state.view = 'new-order';
  renderShell();
}

async function createBooking(form) {
  const rows = [...form.querySelectorAll('.order-line')];
  const items = rows.map(row => ({
    serviceId: Number(row.querySelector('[name="serviceId"]').value),
    garmentType: row.querySelector('[name="garmentType"]').value.trim(),
    quantity: Number(row.querySelector('[name="quantity"]').value),
  }));
  const payload = {
    addressId: Number(form.elements.addressId.value),
    pickupSlotId: Number(form.elements.pickupSlotId.value),
    notes: form.elements.notes.value.trim(),
    items,
  };

  await request('/orders', { method: 'POST', body: JSON.stringify(payload) });
  state.view = 'orders';
  state.draftLines = [{}];
  showToast('Pickup requested. Your order is now in the queue.');
  await loadData();
}

async function createService(form) {
  const service = Object.fromEntries(new FormData(form).entries());
  service.price = Number(service.price);
  await request('/admin/services', { method: 'POST', body: JSON.stringify(service) });
  form.reset();
  showToast('Service added to the care menu.');
  await loadData();
}

async function createStaff(form) {
  const staffMember = Object.fromEntries(new FormData(form).entries());
  await request('/admin/staff', {
    method: 'POST',
    body: JSON.stringify(staffMember),
  });
  showToast('Staff account created. They can now be assigned to orders.');
  await loadData();
}

async function handleSubmit(event) {
  const form = event.target;
  const formType = form.dataset.form;
  if (!formType) return;
  event.preventDefault();

  try {
    if (formType === 'auth') return await signInOrRegister(form);
    if (formType === 'address') return await addAddress(form);
    if (formType === 'booking') return await createBooking(form);
    if (formType === 'service') return await createService(form);
    if (formType === 'staff') return await createStaff(form);
    if (formType === 'assignment') {
      const values = new FormData(form);
      const idOrNull = name => values.get(name) ? Number(values.get(name)) : null;
      await request(`/admin/orders/${form.dataset.id}/assign`, {
        method: 'PATCH',
        body: JSON.stringify({
          pickupStaffId: idOrNull('pickupStaffId'),
          laundryStaffId: idOrNull('laundryStaffId'),
          deliveryStaffId: idOrNull('deliveryStaffId'),
        }),
      });
      showToast('Order assignments saved.');
      await loadData();
      return;
    }
    if (formType === 'measurement') {
      const values = new FormData(form);
      const numberOrNull = name => values.get(name) ? Number(values.get(name)) : null;
      await request(`/orders/${form.dataset.id}/measurements`, {
        method: 'PATCH',
        body: JSON.stringify({
          actualWeightKg: numberOrNull('actualWeightKg'),
          actualItemCount: numberOrNull('actualItemCount'),
        }),
      });
      showToast('Laundry measurements saved.');
      await loadData();
      return;
    }
    if (formType === 'order-search') {
      const values = new FormData(form);
      state.orderQuery = String(values.get('query') || '').trim();
      state.orderStatus = String(values.get('status') || '');
      await loadData();
      return;
    }
    if (formType === 'delivery-confirm') {
      const orderId = form.dataset.id;
      const otp = String(new FormData(form).get('otp') || '').trim();
      await request(`/orders/${orderId}/delivery/confirm`, {
        method: 'POST',
        body: JSON.stringify({ otp }),
      });
      showToast('Delivery confirmed. Thank you!');
      await loadData();
    }
  } catch (error) {
    const errorElement = form.querySelector('[data-error]');
    if (errorElement) {
      errorElement.textContent = error.message;
      errorElement.classList.remove('hidden');
    } else {
      showToast(error.message, true);
    }
  }
}

async function handleClick(event) {
  const viewButton = event.target.closest('[data-view]');
  if (viewButton) {
    state.view = viewButton.dataset.view;
    renderShell();
    return;
  }

  const actionButton = event.target.closest('[data-action]');
  if (!actionButton) return;
  const { action } = actionButton.dataset;

  if (action === 'auth-mode') {
    state.authMode = actionButton.dataset.mode;
    renderAuth();
  } else if (action === 'remove-staff') {
    const staff = state.staff.find(member => member.id === Number(actionButton.dataset.id));
    if (!staff) return;
    if (!window.confirm(`Remove ${staff.fullName} from the active team? They will lose sign-in access and cannot receive new assignments. Past orders will be kept.`)) return;
    try {
      await request(`/admin/staff/${staff.id}`, { method: 'DELETE' });
      showToast(`${staff.fullName} removed from the active team.`);
      await loadData();
    } catch (error) {
      showToast(error.message, true);
    }
  } else if (action === 'sign-out') {
    signOut();
  } else if (action === 'refresh') {
    await loadData();
    showToast('Your workspace is up to date.');
  } else if (action === 'add-line') {
    state.draftLines = captureDraftLines();
    state.draftLines.push({});
    renderShell();
  } else if (action === 'remove-line') {
    state.draftLines = captureDraftLines();
    state.draftLines.splice(Number(actionButton.dataset.index), 1);
    if (!state.draftLines.length) state.draftLines.push({});
    renderShell();
  } else if (action === 'track-order') {
    const orderId = actionButton.dataset.id;
    if (state.histories[orderId]) {
      delete state.histories[orderId];
      renderShell();
      return;
    }
    try {
      state.histories[orderId] = await request(`/orders/${orderId}/history`);
      renderShell();
    } catch (error) {
      showToast(error.message, true);
    }
  } else if (action === 'advance-order') {
    try {
      await request(`/orders/${actionButton.dataset.id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status: actionButton.dataset.next, note: 'Updated from the FreshFold workspace' }),
      });
      showToast(`Order moved to ${readable(actionButton.dataset.next)}.`);
      await loadData();
    } catch (error) {
      showToast(error.message, true);
    }
  } else if (action === 'toggle-service') {
    const service = state.services.find(item => item.id === Number(actionButton.dataset.id));
    if (!service) return;
    try {
      await request(`/admin/services/${service.id}`, {
        method: 'PUT',
        body: JSON.stringify({ ...service, active: actionButton.dataset.active !== 'true' }),
      });
      showToast('Service availability updated.');
      await loadData();
    } catch (error) {
      showToast(error.message, true);
    }
  } else if (action === 'record-payment') {
    if (!window.confirm('Record a demo payment for this invoice? No external payment will be charged.')) return;
    try {
      await request(`/orders/${actionButton.dataset.id}/payments`, {
        method: 'POST',
        body: JSON.stringify({ method: 'UPI' }),
      });
      showToast('Demo payment recorded. No external payment was charged.');
    } catch (error) {
      showToast(error.message, true);
    }
  }
}

root.addEventListener('click', event => { void handleClick(event); });
root.addEventListener('submit', event => { void handleSubmit(event); });
root.addEventListener('input', event => {
  if (event.target.closest('#booking-form')) updateBookingEstimate();
});
root.addEventListener('change', event => {
  if (event.target.closest('#booking-form')) updateBookingEstimate();
});

async function start() {
  if (!state.token) {
    renderAuth();
    return;
  }

  try {
    state.user = await request('/me');
    await loadData();
  } catch {
    signOut(false);
  }
}

void start();
