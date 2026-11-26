'use strict';

(() => {
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => Array.from(root.querySelectorAll(selector));
  const state = {
    token: localStorage.getItem('jingyuan_admin_token') || '',
    user: null,
    meta: null,
    route: 'dashboard',
    params: {},
    roomId: null,
    requestId: 0,
    loginBusy: false,
  };

  const ICONS = {
    dashboard: '<svg viewBox="0 0 24 24" fill="none"><rect x="3.5" y="3.5" width="7" height="7" rx="1.5" stroke="currentColor" stroke-width="1.7"/><rect x="13.5" y="3.5" width="7" height="7" rx="1.5" stroke="currentColor" stroke-width="1.7"/><rect x="3.5" y="13.5" width="7" height="7" rx="1.5" stroke="currentColor" stroke-width="1.7"/><rect x="13.5" y="13.5" width="7" height="7" rx="1.5" stroke="currentColor" stroke-width="1.7"/></svg>',
    rooms: '<svg viewBox="0 0 24 24" fill="none"><path d="M4 20V8.8L12 4l8 4.8V20" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M9 20v-6h6v6M2.5 20h19" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>',
    seats: '<svg viewBox="0 0 24 24" fill="none"><path d="M6 11V6.5A2.5 2.5 0 0 1 8.5 4h7A2.5 2.5 0 0 1 18 6.5V11M5 11h14a1.5 1.5 0 0 1 1.5 1.5V16H3.5v-3.5A1.5 1.5 0 0 1 5 11Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M6 16v4M18 16v4M8 11V8h8v3" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/></svg>',
    calendar: '<svg viewBox="0 0 24 24" fill="none"><rect x="3.5" y="5" width="17" height="15.5" rx="2" stroke="currentColor" stroke-width="1.7"/><path d="M3.5 9.5h17M8 3v4M16 3v4" stroke="currentColor" stroke-width="1.7" stroke-linecap="round"/><path d="M8 13h2M14 13h2M8 17h2M14 17h2" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    alert: '<svg viewBox="0 0 24 24" fill="none"><path d="M12 3.8 21 20H3L12 3.8Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M12 9v5M12 17.2v.2" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    shield: '<svg viewBox="0 0 24 24" fill="none"><path d="M12 3.5 20 6v5.5c0 4.5-3.2 7.6-8 9-4.8-1.4-8-4.5-8-9V6l8-2.5Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="m8.5 12 2.3 2.3 4.7-4.7" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/></svg>',
    message: '<svg viewBox="0 0 24 24" fill="none"><path d="M20.5 11.5a8 8 0 0 1-8.3 8 9.2 9.2 0 0 1-3.4-.7L4 20l1.2-4.2a8 8 0 0 1-1.2-4.3 8 8 0 0 1 8.2-8 8 8 0 0 1 8.3 8Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="M8.5 11.5h.1M12.2 11.5h.1M15.9 11.5h.1" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"/></svg>',
    menu: '<svg viewBox="0 0 24 24" fill="none"><path d="M4 7h16M4 12h16M4 17h16" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    plus: '<svg viewBox="0 0 24 24" fill="none"><path d="M12 5v14M5 12h14" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>',
    edit: '<svg viewBox="0 0 24 24" fill="none"><path d="m5 19 3.8-.8L19 8a2.2 2.2 0 0 0-3.1-3.1L5.8 15.2 5 19Z" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round"/><path d="m14.5 6.5 3 3" stroke="currentColor" stroke-width="1.7"/></svg>',
  };

  function icon(name) {
    return `<span class="inline-icon">${ICONS[name] || ''}</span>`;
  }

  function hydrateIcons(root = document) {
    $$('[data-icon]', root).forEach((node) => {
      node.innerHTML = ICONS[node.dataset.icon] || '';
    });
  }

  const esc = (value) => String(value == null ? '' : value)
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;').replace(/'/g, '&#39;');

  const n = (value) => Number(value || 0).toLocaleString('zh-CN');
  const dt = (value) => value ? String(value).slice(0, 16) : '—';
  const dateText = (value) => {
    if (!value) return '—';
    const [y, m, d] = value.split('-');
    return `${y}.${m}.${d}`;
  };

  const STATUS_CLASS = {
    reserved: 'badge-gold',
    checked_in: 'badge-green',
    completed: 'badge-blue',
    cancelled: 'badge-gray',
    no_show: 'badge-danger',
    leave_timeout: 'badge-warn',
    pending: 'badge-warn',
    processing: 'badge-gold',
    resolved: 'badge-green',
    active: 'badge-danger',
    released: 'badge-gray',
    expired: 'badge-gray',
  };

  function badge(status, text) {
    return `<span class="badge ${STATUS_CLASS[status] || 'badge-gray'}">${esc(text || status)}</span>`;
  }

  function toast(message, type = '') {
    const node = document.createElement('div');
    node.className = `toast ${type}`;
    node.textContent = message;
    $('#toast-root').appendChild(node);
    setTimeout(() => {
      node.style.opacity = '0';
      node.style.transition = 'opacity .25s';
      setTimeout(() => node.remove(), 260);
    }, 2700);
  }

  class ApiError extends Error {
    constructor(message, code, status) {
      super(message);
      this.code = code;
      this.status = status;
    }
  }

  async function api(path, { method = 'GET', body, auth = true } = {}) {
    const headers = { 'Content-Type': 'application/json' };
    if (auth && state.token) headers.Authorization = `Bearer ${state.token}`;
    const response = await fetch(`/api${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
    let payload = null;
    try { payload = await response.json(); } catch { /* 非 JSON 响应 */ }
    if (!response.ok || !payload || payload.ok === false) {
      if (response.status === 401 && auth) {
        clearSession();
        showLogin('登录状态已失效，请重新登录');
      }
      throw new ApiError(
        payload?.error?.message || '网络请求失败，请稍后重试',
        payload?.error?.code || 'REQUEST_FAILED',
        response.status,
      );
    }
    return payload.data;
  }

  function clearSession() {
    state.token = '';
    state.user = null;
    localStorage.removeItem('jingyuan_admin_token');
    $('#app-view').classList.add('hidden');
    $('#login-view').classList.remove('hidden');
  }

  function showLogin(message = '') {
    clearSession();
    $('#login-view').classList.remove('hidden');
    $('#login-error').textContent = message;
    setTimeout(() => $('#login-username').focus(), 50);
  }

  function showApp() {
    $('#login-view').classList.add('hidden');
    $('#app-view').classList.remove('hidden');
    $('#sidebar-name').textContent = state.user?.name || '系统管理员';
  }

  function setToday() {
    const now = new Date();
    const week = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'];
    $('#today-date').textContent = new Intl.DateTimeFormat('zh-CN', {
      year: 'numeric', month: '2-digit', day: '2-digit',
    }).format(now).replace(/\//g, '.');
    $('#today-week').textContent = week[now.getDay()];
  }

  function parseRoute() {
    const raw = location.hash.replace(/^#\/?/, '') || 'dashboard';
    const [path, queryString = ''] = raw.split('?');
    const params = Object.fromEntries(new URLSearchParams(queryString).entries());
    return { path: path || 'dashboard', params };
  }

  function go(hash) {
    if (location.hash === hash) renderRoute();
    else location.hash = hash;
  }

  const PAGE_META = {
    dashboard: ['工作台', '查看今日自习室运行情况'],
    rooms: ['自习室管理', '维护楼宇、楼层与开放时间'],
    seats: ['座位管理', '按房间维护座位布局与可用状态'],
    reservations: ['预约记录', '查询全部学生的预约与使用情况'],
    violations: ['违规记录', '爽约与暂离超时的处理留痕'],
    blacklist: ['黑名单管理', '查看限制状态，必要时人工解除'],
    feedback: ['留言反馈', '处理自习室设施与环境问题'],
  };

  function setPage(route) {
    const [title, subtitle] = PAGE_META[route] || PAGE_META.dashboard;
    $('#page-title').textContent = title;
    $('#page-subtitle').textContent = subtitle;
    document.title = `${title} · 静园自习室管理`;
    $$('#nav a').forEach((link) => link.classList.toggle('active', link.dataset.nav === route));
    $('#sidebar').classList.remove('open');
  }

  function loading() {
    $('#content').innerHTML = '<div class="loading-block"><span class="spinner"></span><p>正在加载数据</p></div>';
  }

  function showContentError(error) {
    $('#content').innerHTML = `
      <div class="card empty-block">
        <strong>暂时无法加载页面</strong>
        <p>${esc(error.message || '请稍后再试')}</p>
      </div>`;
  }

  function pagination(data, onPage) {
    const wrap = document.createElement('div');
    wrap.className = 'pagination';
    if (!data || data.pages <= 1) {
      wrap.innerHTML = `共 ${n(data?.total || 0)} 条记录`;
      return wrap;
    }
    wrap.innerHTML = `
      <span>共 ${n(data.total)} 条</span>
      <button type="button" data-page="${data.page - 1}" ${data.page <= 1 ? 'disabled' : ''}>‹</button>
      <span><strong>${data.page}</strong> / ${data.pages}</span>
      <button type="button" data-page="${data.page + 1}" ${data.page >= data.pages ? 'disabled' : ''}>›</button>`;
    wrap.addEventListener('click', (event) => {
      const button = event.target.closest('[data-page]');
      if (button && !button.disabled) onPage(Number(button.dataset.page));
    });
    return wrap;
  }

  function emptyRow(colspan, text = '暂无记录') {
    return `<tr><td colspan="${colspan}"><div class="empty-block"><strong>${esc(text)}</strong><p>当前筛选条件下没有数据</p></div></td></tr>`;
  }

  function seatIconSvg() {
    return '<svg viewBox="0 0 24 24" fill="none"><path d="M6 11V6.5A2.5 2.5 0 0 1 8.5 4h7A2.5 2.5 0 0 1 18 6.5V11M5 11h14a1.5 1.5 0 0 1 1.5 1.5V16H3.5v-3.5A1.5 1.5 0 0 1 5 11Z" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/><path d="M6 16v4M18 16v4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"/></svg>';
  }

  function roomThumb(cover) {
    return `<span class="room-thumb ${cover === 'seminar' ? 'gold' : cover === 'teaching' ? 'blue' : ''}">${seatIconSvg()}</span>`;
  }

  // ---------- 工作台 ----------
  async function renderDashboard() {
    const data = await api('/admin/overview');
    const cards = [
      ['今日预约', data.cards.todayReservations, '笔', '按自然日统计', false],
      ['今日签到', data.cards.todayCheckIns, '人次', `到馆率 ${data.cards.todayReservations ? Math.round(data.cards.todayCheckIns / data.cards.todayReservations * 100) : 0}%`, true],
      ['在册学生', data.cards.students, '人', '已绑定学号', false],
      ['可用座位', data.cards.seats, '个', '全部开放房间', false],
      ['近 7 日爽约', data.cards.noShow7d, '次', '自动记录违规', false],
      ['黑名单', data.cards.blacklist, '人', '当前限制预约', false],
      ['待处理反馈', data.cards.pendingFeedback, '条', '来自学生留言', false],
      ['自习室', data.cards.rooms, '间', '含各楼宇房间', false],
    ];
    const maxTrend = Math.max(1, ...data.trend.map((item) => item.count));
    const maxSeats = Math.max(1, ...data.buildings.map((item) => item.seats));
    const content = `
      <div class="page-stack">
        <div class="page-head">
          <div>
            <h2>空间运行概览</h2>
            <p>数据更新于 ${esc(dt(data.serverTime))}，预约状态由服务端定时任务维护。</p>
          </div>
          <button class="btn btn-ghost btn-small" type="button" id="refresh-dashboard">刷新数据</button>
        </div>
        <div class="stats-grid">
          ${cards.map(([label, value, unit, foot, accent]) => `
            <article class="card stat-card ${accent ? 'accent' : ''}">
              <p class="stat-label">${label}</p>
              <p class="stat-value">${n(value)}<small>${unit}</small></p>
              <p class="stat-foot"><i class="stat-dot"></i>${foot}</p>
            </article>`).join('')}
        </div>
        <div class="dashboard-grid">
          <section class="card">
            <div class="card-head">
              <div><h3>近七日预约趋势</h3><p>包含已取消与已完成的预约记录</p></div>
              <a class="head-link" href="#/reservations">查看全部 →</a>
            </div>
            <div class="chart-wrap">
              <div class="bar-chart">
                ${data.trend.map((item, index) => `
                  <div class="bar-item">
                    <span class="bar-value">${item.count}</span>
                    <div class="bar-track"><i class="bar ${index === data.trend.length - 1 ? 'today' : ''}" style="height:${Math.max(4, item.count / maxTrend * 100)}%"></i></div>
                    <span class="bar-label">${esc(item.label)}</span>
                  </div>`).join('')}
              </div>
              <div class="chart-legend"><span><i></i>历史预约</span><span><i class="dark"></i>今日</span></div>
            </div>
          </section>
          <section class="card">
            <div class="card-head"><div><h3>楼宇座位分布</h3><p>按校区楼宇统计座位数量</p></div></div>
            <div class="building-list">
              ${data.buildings.map((item) => `
                <div class="building-row">
                  <div class="building-row-top"><strong>${esc(item.building)}</strong><span>${item.rooms} 间自习室</span></div>
                  <div class="usage-bar"><i style="width:${Math.max(6, item.seats / maxSeats * 100)}%"></i></div>
                  <div class="building-meta"><span>座位总数</span><span>${n(item.seats)} 个</span></div>
                </div>`).join('')}
            </div>
          </section>
        </div>
        <section class="card">
          <div class="card-head">
            <div><h3>最近预约</h3><p>最新产生的 8 条预约记录</p></div>
            <a class="head-link" href="#/reservations">预约记录 →</a>
          </div>
          <div class="table-wrap">
            <table class="data-table">
              <thead><tr><th>预约单号</th><th>学生</th><th>自习室 / 座位</th><th>时段</th><th>状态</th></tr></thead>
              <tbody>
                ${data.recent.length ? data.recent.map((row) => `
                  <tr>
                    <td><span class="mono">${esc(row.orderNo)}</span></td>
                    <td><div class="cell-main">${esc(row.userName)}</div><div class="cell-sub">${esc(row.studentNo)}</div></td>
                    <td><div class="cell-main">${esc(row.roomName)}</div><div class="cell-sub">${esc(row.seatNo)} 号座</div></td>
                    <td><div class="cell-main">${esc(dateText(row.date))}</div><div class="cell-sub">${esc(row.startTime)}—${esc(row.endTime)}</div></td>
                    <td>${badge(row.status, row.statusText)}</td>
                  </tr>`).join('') : emptyRow(5)}
              </tbody>
            </table>
          </div>
        </section>
      </div>`;
    $('#content').innerHTML = content;
    $('#refresh-dashboard').addEventListener('click', () => renderRoute(true));
  }

  // ---------- 自习室 ----------
  async function renderRooms() {
    const rooms = await api('/admin/rooms');
    $('#content').innerHTML = `
      <div class="page-stack">
        <div class="page-head">
          <div><h2>自习室与开放时间</h2><p>共 ${rooms.length} 间自习室，停用后不会出现在学生端。</p></div>
          <div class="actions"><button class="btn btn-primary" id="add-room" type="button">${icon('plus')}新增自习室</button></div>
        </div>
        <section class="card">
          <div class="table-wrap">
            <table class="data-table">
              <thead><tr><th>自习室</th><th>位置</th><th>开放时间</th><th>座位</th><th>状态</th><th>操作</th></tr></thead>
              <tbody>
                ${rooms.length ? rooms.map((room) => `
                  <tr>
                    <td><div class="room-cell">${roomThumb(room.cover)}<div><div class="cell-main">${esc(room.name)}</div><div class="cell-sub">编号 R${String(room.id).padStart(3, '0')}</div></div></div></td>
                    <td><div class="cell-main">${esc(room.building)}</div><div class="cell-sub">${room.floor} 层</div></td>
                    <td><span class="mono">${esc(room.openTime)} — ${esc(room.closeTime)}</span></td>
                    <td><div class="cell-main">${room.seatCount} 个</div><div class="cell-sub">启用 ${room.enabledSeats} 个</div></td>
                    <td>${room.status === 'open' ? badge('checked_in', '开放中') : badge('cancelled', '已停用')}</td>
                    <td><div class="actions">
                      <button class="btn btn-ghost btn-small" data-edit="${room.id}" type="button">编辑</button>
                      <button class="btn btn-ghost btn-small" data-seats="${room.id}" type="button">座位</button>
                      <button class="btn btn-danger btn-small" data-delete="${room.id}" type="button">删除</button>
                    </div></td>
                  </tr>`).join('') : emptyRow(6, '还没有自习室')}
              </tbody>
            </table>
          </div>
        </section>
      </div>`;
    $('#add-room').addEventListener('click', () => openRoomModal());
    $$('[data-edit]').forEach((button) => button.addEventListener('click', () => {
      openRoomModal(rooms.find((room) => room.id === Number(button.dataset.edit)));
    }));
    $$('[data-seats]').forEach((button) => button.addEventListener('click', () => {
      go(`#/seats?room=${button.dataset.seats}`);
    }));
    $$('[data-delete]').forEach((button) => button.addEventListener('click', async () => {
      const room = rooms.find((item) => item.id === Number(button.dataset.delete));
      if (!window.confirm(`确定删除“${room.name}”吗？已有预约记录的房间不能删除。`)) return;
      try {
        await api(`/admin/rooms/${room.id}`, { method: 'DELETE' });
        toast('自习室已删除');
        renderRoute(true);
      } catch (error) { toast(error.message, 'error'); }
    }));
  }

  function openRoomModal(room = null) {
    const editing = Boolean(room);
    openModal({
      title: editing ? '编辑自习室' : '新增自习室',
      subtitle: editing ? '修改后会立即同步到学生端' : '创建后可继续批量添加座位',
      body: `
        <div class="modal-grid">
          <label class="field full"><span>自习室名称</span><input name="name" value="${esc(room?.name || '')}" placeholder="例如：图书馆三层 A 区" required maxlength="40"></label>
          <label class="field"><span>所属楼宇</span><input name="building" value="${esc(room?.building || '')}" placeholder="例如：图书馆" required maxlength="20"></label>
          <label class="field"><span>楼层</span><input name="floor" type="number" min="1" max="30" value="${room?.floor || 3}" required></label>
          <label class="field"><span>开放时间</span><input name="openTime" type="time" value="${esc(room?.openTime || '08:00')}" required></label>
          <label class="field"><span>关闭时间</span><input name="closeTime" type="time" value="${esc(room?.closeTime || '22:00')}" required></label>
          <label class="field"><span>空间类型</span>
            <select name="cover">
              <option value="library" ${!room || room.cover === 'library' ? 'selected' : ''}>普通阅览区</option>
              <option value="seminar" ${room?.cover === 'seminar' ? 'selected' : ''}>研习讨论区</option>
              <option value="teaching" ${room?.cover === 'teaching' ? 'selected' : ''}>教学楼自习室</option>
            </select>
          </label>
          <label class="field"><span>运行状态</span>
            <select name="status">
              <option value="open" ${!room || room.status === 'open' ? 'selected' : ''}>开放</option>
              <option value="closed" ${room?.status === 'closed' ? 'selected' : ''}>停用</option>
            </select>
          </label>
          <label class="field full"><span>空间说明</span><textarea name="description" maxlength="200" placeholder="简要说明环境特点、适合的使用场景">${esc(room?.description || '')}</textarea></label>
        </div>`,
      submitText: editing ? '保存修改' : '创建自习室',
      onSubmit: async (form) => {
        const body = Object.fromEntries(new FormData(form).entries());
        body.floor = Number(body.floor);
        const result = editing
          ? await api(`/admin/rooms/${room.id}`, { method: 'PUT', body })
          : await api('/admin/rooms', { method: 'POST', body });
        toast(editing ? '自习室信息已保存' : '自习室已创建');
        closeModal();
        if (!editing && result?.id) go(`#/seats?room=${result.id}`);
        else renderRoute(true);
      },
    });
  }

  // ---------- 座位 ----------
  async function renderSeats() {
    const rooms = await api('/admin/rooms');
    if (!rooms.length) {
      $('#content').innerHTML = '<div class="card empty-block"><strong>请先创建自习室</strong><p>有了自习室之后才能添加座位。</p></div>';
      return;
    }
    const requested = Number(state.params.room);
    const selected = rooms.find((room) => room.id === requested) || rooms.find((room) => room.id === state.roomId) || rooms[0];
    state.roomId = selected.id;
    const data = await api(`/admin/rooms/${selected.id}/seats`);
    const seats = data.seats;
    const cols = Math.max(1, ...seats.map((seat) => seat.col));
    const active = seats.filter((seat) => seat.activeCount > 0).length;
    const disabled = seats.filter((seat) => !seat.enabled).length;
    $('#content').innerHTML = `
      <div class="page-stack">
        <div class="page-head">
          <div><h2>座位布局与状态</h2><p>点击座位可修改编号、类型或停用；已有预约的座位建议停用而非删除。</p></div>
          <button class="btn btn-primary" id="batch-seats" type="button">${icon('plus')}批量添加座位</button>
        </div>
        <section class="card">
          <div class="seat-toolbar">
            <select id="seat-room-select" aria-label="选择自习室">
              ${rooms.map((room) => `<option value="${room.id}" ${room.id === selected.id ? 'selected' : ''}>${esc(room.name)}</option>`).join('')}
            </select>
            <span class="filter-count">${seats.length} 个座位 · 使用中 ${active} 个 · 停用 ${disabled} 个</span>
            <div class="seat-legend">
              <span><i class="legend-dot on"></i>可用</span>
              <span><i class="legend-dot busy"></i>有预约</span>
              <span><i class="legend-dot off"></i>停用</span>
            </div>
          </div>
          <div class="seat-map">
            ${seats.length ? `<div class="seat-map-grid" style="grid-template-columns:repeat(${cols}, 53px)">
              ${seats.map((seat) => `
                <button class="seat-admin ${!seat.enabled ? 'disabled' : ''} ${seat.activeCount ? 'has-active' : ''}"
                  style="grid-row:${seat.row};grid-column:${seat.col}" data-seat="${seat.id}"
                  title="${esc(seat.seatNo)} · ${seat.type === 'window' ? '靠窗' : seat.type === 'power' ? '带电源' : '普通'}${seat.activeCount ? ' · 有进行中的预约' : ''}">
                  <span>${esc(seat.seatNo)}</span><small>${seat.enabled ? (seat.activeCount ? '预约中' : '可用') : '停用'}</small>
                  <i class="seat-dot"></i>
                </button>`).join('')}
            </div>` : '<div class="empty-block"><strong>该房间还没有座位</strong><p>使用右上角“批量添加座位”生成座位布局。</p></div>'}
          </div>
        </section>
        <div class="notice"><span>提示</span><div><strong>座位编号在同一自习室内唯一。</strong>批量添加会接在现有座位之后，按“前缀 + 两位序号”自动编号，例如 A33。删除座位前请确认没有预约记录。</div></div>
      </div>`;
    $('#seat-room-select').addEventListener('change', (event) => {
      state.roomId = Number(event.target.value);
      go(`#/seats?room=${state.roomId}`);
    });
    $('#batch-seats').addEventListener('click', () => openBatchSeats(selected));
    $$('[data-seat]').forEach((button) => button.addEventListener('click', () => {
      const seat = seats.find((item) => item.id === Number(button.dataset.seat));
      openSeatModal(selected, seat);
    }));
  }

  function openBatchSeats(room) {
    openModal({
      title: '批量添加座位',
      subtitle: `${room.name} · 当前 ${room.seatCount} 个座位`,
      body: `
        <div class="modal-grid">
          <label class="field"><span>座位前缀</span><input name="prefix" value="A" maxlength="2" required><p class="form-tip">1—2 位字母，例如 A</p></label>
          <label class="field"><span>新增行数</span><input name="rowCount" type="number" min="1" max="10" value="4" required></label>
          <label class="field full"><span>每行座位数</span><input name="colCount" type="number" min="1" max="12" value="6" required><p class="form-tip">单次最多添加 100 个座位，窗口位自动设置在每行两侧。</p></label>
        </div>`,
      submitText: '生成座位',
      onSubmit: async (form) => {
        const body = Object.fromEntries(new FormData(form).entries());
        body.rowCount = Number(body.rowCount);
        body.colCount = Number(body.colCount);
        const result = await api(`/admin/rooms/${room.id}/seats/batch`, { method: 'POST', body });
        toast(`已添加 ${result.added} 个座位`);
        closeModal();
        renderRoute(true);
      },
    });
  }

  function openSeatModal(room, seat) {
    openModal({
      title: '编辑座位',
      subtitle: `${room.name} · R${seat.row} 排 C${seat.col} 列`,
      body: `
        <div class="modal-grid">
          <label class="field"><span>座位编号</span><input name="seatNo" value="${esc(seat.seatNo)}" maxlength="10" required></label>
          <label class="field"><span>座位类型</span>
            <select name="type">
              <option value="standard" ${seat.type === 'standard' ? 'selected' : ''}>普通座位</option>
              <option value="window" ${seat.type === 'window' ? 'selected' : ''}>靠窗座位</option>
              <option value="power" ${seat.type === 'power' ? 'selected' : ''}>带电源</option>
            </select>
          </label>
          <label class="field full"><span>启用状态</span>
            <select name="enabled">
              <option value="1" ${seat.enabled ? 'selected' : ''}>启用，可被预约</option>
              <option value="0" ${!seat.enabled ? 'selected' : ''}>停用，不在学生端显示</option>
            </select>
          </label>
        </div>
        <p class="form-tip">已有进行中的预约时，停用座位不会自动取消预约。</p>`,
      submitText: '保存座位',
      extra: `<button class="btn btn-danger" type="button" data-delete-seat>删除座位</button>`,
      onSubmit: async (form) => {
        const body = Object.fromEntries(new FormData(form).entries());
        body.enabled = body.enabled === '1';
        await api(`/admin/seats/${seat.id}`, { method: 'PATCH', body });
        toast('座位信息已保存');
        closeModal();
        renderRoute(true);
      },
      onReady: (modal) => {
        $('[data-delete-seat]', modal).addEventListener('click', async () => {
          if (!window.confirm(`确定删除座位 ${seat.seatNo} 吗？已有预约的座位不能删除。`)) return;
          try {
            await api(`/admin/seats/${seat.id}`, { method: 'DELETE' });
            toast('座位已删除');
            closeModal();
            renderRoute(true);
          } catch (error) { toast(error.message, 'error'); }
        });
      },
    });
  }

  // ---------- 预约记录 ----------
  async function renderReservations() {
    const page = Number(state.params.page) || 1;
    const filters = {
      date: state.params.date || '',
      status: state.params.status || '',
      keyword: state.params.keyword || '',
      page,
      pageSize: 12,
    };
    const query = new URLSearchParams();
    Object.entries(filters).forEach(([key, value]) => { if (value) query.set(key, value); });
    const data = await api(`/admin/reservations?${query}`);
    $('#content').innerHTML = `
      <div class="page-stack">
        <div class="page-head"><div><h2>全部预约记录</h2><p>可按日期、状态或学生信息筛选，记录只读展示。</p></div></div>
        <section class="card">
          <form class="filters" id="reservation-filters">
            <label class="field"><span>日期</span><input type="date" name="date" value="${esc(filters.date)}"></label>
            <label class="field"><span>状态</span>
              <select name="status">
                <option value="">全部状态</option>
                ${Object.entries({ reserved: '已预约', checked_in: '使用中', completed: '已完成', cancelled: '已取消', no_show: '爽约', leave_timeout: '暂离超时' }).map(([value, label]) => `<option value="${value}" ${filters.status === value ? 'selected' : ''}>${label}</option>`).join('')}
              </select>
            </label>
            <label class="field"><span>关键词</span><input class="search-input" name="keyword" value="${esc(filters.keyword)}" placeholder="姓名 / 学号 / 单号 / 座位"></label>
            <button class="btn btn-primary btn-small" type="submit">查询</button>
            <button class="btn btn-ghost btn-small" type="button" id="reset-filters">重置</button>
            <span class="filter-spacer"></span>
            <span class="filter-count">共 ${n(data.total)} 条</span>
          </form>
          <div class="table-wrap">
            <table class="data-table">
              <thead><tr><th>预约单号</th><th>学生</th><th>自习室 / 座位</th><th>预约时段</th><th>状态</th><th>创建时间</th></tr></thead>
              <tbody>
                ${data.items.length ? data.items.map((row) => `
                  <tr>
                    <td><span class="mono">${esc(row.orderNo)}</span></td>
                    <td><div class="cell-main">${esc(row.userName)}</div><div class="cell-sub">${esc(row.studentNo)}</div></td>
                    <td><div class="cell-main">${esc(row.roomName)}</div><div class="cell-sub">${esc(row.building)} · ${esc(row.seatNo)} 号座</div></td>
                    <td><div class="cell-main">${esc(dateText(row.date))}</div><div class="cell-sub">${esc(row.startTime)}—${esc(row.endTime)}</div></td>
                    <td>${badge(row.status, row.statusText)}</td>
                    <td><span class="mono">${esc(dt(row.createdAt))}</span></td>
                  </tr>`).join('') : emptyRow(6)}
              </tbody>
            </table>
          </div>
          <div id="pager"></div>
        </section>
      </div>`;
    $('#reservation-filters').addEventListener('submit', (event) => {
      event.preventDefault();
      const form = new FormData(event.currentTarget);
      const params = new URLSearchParams();
      for (const key of ['date', 'status', 'keyword']) {
        const value = String(form.get(key) || '').trim();
        if (value) params.set(key, value);
      }
      go(`#/reservations?${params}`);
    });
    $('#reset-filters').addEventListener('click', () => go('#/reservations'));
    $('#pager').appendChild(pagination(data, (nextPage) => {
      const params = new URLSearchParams();
      for (const key of ['date', 'status', 'keyword']) {
        if (filters[key]) params.set(key, filters[key]);
      }
      params.set('page', nextPage);
      go(`#/reservations?${params}`);
    }));
  }

  // ---------- 违规 ----------
  async function renderViolations() {
    const page = Number(state.params.page) || 1;
    const type = state.params.type || '';
    const query = new URLSearchParams({ page, pageSize: 12 });
    if (type) query.set('type', type);
    const data = await api(`/admin/violations?${query}`);
    $('#content').innerHTML = `
      <div class="page-stack">
        <div class="page-head"><div><h2>违规处理记录</h2><p>爽约达到 3 次将自动进入 24 小时黑名单，暂离超时单独记录但不计入爽约次数。</p></div></div>
        <section class="card">
          <form class="filters" id="violation-filters">
            <label class="field"><span>违规类型</span>
              <select name="type">
                <option value="">全部类型</option>
                <option value="no_show" ${type === 'no_show' ? 'selected' : ''}>爽约</option>
                <option value="leave_timeout" ${type === 'leave_timeout' ? 'selected' : ''}>暂离超时</option>
              </select>
            </label>
            <button class="btn btn-primary btn-small" type="submit">筛选</button>
            <span class="filter-spacer"></span>
            <span class="filter-count">共 ${n(data.total)} 条记录</span>
          </form>
          <div class="table-wrap">
            <table class="data-table">
              <thead><tr><th>学生</th><th>类型</th><th>关联预约</th><th>位置</th><th>发生时间</th><th>说明</th></tr></thead>
              <tbody>
                ${data.items.length ? data.items.map((row) => `
                  <tr>
                    <td><div class="cell-main">${esc(row.userName)}</div><div class="cell-sub">${esc(row.studentNo)}</div></td>
                    <td>${badge(row.type === 'no_show' ? 'no_show' : 'leave_timeout', row.typeText)}</td>
                    <td><span class="mono">${esc(row.orderNo || '—')}</span><div class="cell-sub">${esc(row.date || '')} ${esc(row.startTime || '')}</div></td>
                    <td><div class="cell-main">${esc(row.roomName || '—')}</div><div class="cell-sub">${esc(row.seatNo || '')}</div></td>
                    <td><span class="mono">${esc(dt(row.occurredAt))}</span></td>
                    <td><span class="cell-sub" style="display:block;max-width:260px">${esc(row.description)}</span></td>
                  </tr>`).join('') : emptyRow(6, '暂无违规记录')}
              </tbody>
            </table>
          </div>
          <div id="pager"></div>
        </section>
      </div>`;
    $('#violation-filters').addEventListener('submit', (event) => {
      event.preventDefault();
      const selected = new FormData(event.currentTarget).get('type');
      go(selected ? `#/violations?type=${selected}` : '#/violations');
    });
    $('#pager').appendChild(pagination(data, (nextPage) => {
      const params = new URLSearchParams({ page: nextPage });
      if (type) params.set('type', type);
      go(`#/violations?${params}`);
    }));
  }

  // ---------- 黑名单 ----------
  async function renderBlacklist() {
    const page = Number(state.params.page) || 1;
    const data = await api(`/admin/blacklist?page=${page}&pageSize=12`);
    $('#content').innerHTML = `
      <div class="page-stack">
        <div class="page-head"><div><h2>黑名单与预约限制</h2><p>7 天内累计 3 次爽约自动生效 24 小时；到期由定时任务解除，也可人工解除。</p></div></div>
        <div class="notice"><span>规则</span><div><strong>解除后立即恢复预约权限。</strong>管理员操作会记录操作人和解除时间，历史违规记录仍保留，便于后续核查。</div></div>
        <section class="card">
          <div class="table-wrap">
            <table class="data-table">
              <thead><tr><th>学生</th><th>限制原因</th><th>生效时间</th><th>解除时间</th><th>状态</th><th>操作</th></tr></thead>
              <tbody>
                ${data.items.length ? data.items.map((row) => `
                  <tr>
                    <td><div class="cell-main">${esc(row.userName)}</div><div class="cell-sub">${esc(row.studentNo)}</div></td>
                    <td><span class="cell-sub" style="display:block;max-width:240px">${esc(row.reason)}</span></td>
                    <td><span class="mono">${esc(dt(row.startAt))}</span></td>
                    <td><span class="mono">${esc(dt(row.endAt))}</span>${row.releasedAt ? `<div class="cell-sub">操作于 ${esc(dt(row.releasedAt))}</div>` : ''}</td>
                    <td>${badge(row.statusText === '生效中' ? 'active' : row.statusText === '已解除' ? 'released' : 'expired', row.statusText)}</td>
                    <td>${row.statusText === '生效中' ? `<button class="btn btn-danger btn-small" data-release="${row.id}" type="button">解除限制</button>` : '<span class="cell-sub">—</span>'}</td>
                  </tr>`).join('') : emptyRow(6, '暂无黑名单记录')}
              </tbody>
            </table>
          </div>
          <div id="pager"></div>
        </section>
      </div>`;
    $$('[data-release]').forEach((button) => button.addEventListener('click', async () => {
      if (!window.confirm('确认提前解除该学生的预约限制吗？')) return;
      try {
        await api(`/admin/blacklist/${button.dataset.release}/release`, { method: 'POST' });
        toast('限制已解除');
        renderRoute(true);
      } catch (error) { toast(error.message, 'error'); }
    }));
    $('#pager').appendChild(pagination(data, (nextPage) => go(`#/blacklist?page=${nextPage}`)));
  }

  // ---------- 反馈 ----------
  async function renderFeedback() {
    const page = Number(state.params.page) || 1;
    const status = state.params.status || '';
    const query = new URLSearchParams({ page, pageSize: 10 });
    if (status) query.set('status', status);
    const data = await api(`/admin/feedback?${query}`);
    $('#content').innerHTML = `
      <div class="page-stack">
        <div class="page-head"><div><h2>学生留言反馈</h2><p>处理设施报修、环境问题与使用建议，回复内容会显示在学生端。</p></div></div>
        <section class="card">
          <div class="filters">
            <label class="field"><span>处理状态</span>
              <select id="feedback-status">
                <option value="">全部状态</option>
                <option value="pending" ${status === 'pending' ? 'selected' : ''}>待处理</option>
                <option value="processing" ${status === 'processing' ? 'selected' : ''}>处理中</option>
                <option value="resolved" ${status === 'resolved' ? 'selected' : ''}>已解决</option>
              </select>
            </label>
            <span class="filter-spacer"></span>
            <span class="filter-count">共 ${n(data.total)} 条</span>
          </div>
          <div class="feedback-list">
            ${data.items.length ? data.items.map((row) => `
              <article class="feedback-item">
                <span class="feedback-avatar">${esc((row.userName || '同').slice(0, 1))}</span>
                <div class="feedback-main">
                  <h4>${esc(row.userName)}<span>${esc(row.studentNo)} · ${esc(row.roomName)} · ${esc(row.category)}</span></h4>
                  <p class="feedback-content">${esc(row.content)}</p>
                  ${row.reply ? `<div class="feedback-reply">管理员回复：${esc(row.reply)}</div>` : ''}
                  <p class="feedback-meta">提交于 ${esc(dt(row.createdAt))}${row.contact ? ` · 联系方式 ${esc(row.contact)}` : ''}${row.repliedAt ? ` · 回复于 ${esc(dt(row.repliedAt))}` : ''}</p>
                </div>
                <div class="feedback-side">
                  ${badge(row.status, row.statusText)}
                  <button class="btn btn-ghost btn-small" data-feedback="${row.id}" type="button">处理</button>
                </div>
              </article>`).join('') : '<div class="empty-block"><strong>暂无反馈</strong><p>当前筛选条件下没有待处理的留言。</p></div>'}
          </div>
          <div id="pager"></div>
        </section>
      </div>`;
    $('#feedback-status').addEventListener('change', (event) => {
      go(event.target.value ? `#/feedback?status=${event.target.value}` : '#/feedback');
    });
    $$('[data-feedback]').forEach((button) => button.addEventListener('click', () => {
      openFeedbackModal(data.items.find((row) => row.id === Number(button.dataset.feedback)));
    }));
    $('#pager').appendChild(pagination(data, (nextPage) => {
      const params = new URLSearchParams({ page: nextPage });
      if (status) params.set('status', status);
      go(`#/feedback?${params}`);
    }));
  }

  function openFeedbackModal(row) {
    openModal({
      title: '处理学生反馈',
      subtitle: `${row.userName} · ${row.roomName} · ${row.category}`,
      body: `
        <div style="padding:12px 14px;background:#fbf8f1;border:1px solid #ebe4d6;border-radius:9px;margin-bottom:16px;font-size:12px;line-height:1.8">${esc(row.content)}</div>
        <div class="modal-grid">
          <label class="field full"><span>处理状态</span>
            <select name="status">
              <option value="pending" ${row.status === 'pending' ? 'selected' : ''}>待处理</option>
              <option value="processing" ${row.status === 'processing' ? 'selected' : ''}>处理中</option>
              <option value="resolved" ${row.status === 'resolved' ? 'selected' : ''}>已解决</option>
            </select>
          </label>
          <label class="field full"><span>回复内容</span><textarea name="reply" maxlength="300" placeholder="填写处理进展或结果，学生端可见">${esc(row.reply || '')}</textarea></label>
        </div>`,
      submitText: '保存处理结果',
      onSubmit: async (form) => {
        const body = Object.fromEntries(new FormData(form).entries());
        await api(`/admin/feedback/${row.id}`, { method: 'PATCH', body });
        toast('反馈处理结果已保存');
        closeModal();
        renderRoute(true);
      },
    });
  }

  // ---------- 弹窗 ----------
  function openModal({ title, subtitle = '', body, submitText = '确定', onSubmit, extra = '', onReady }) {
    const root = $('#modal-root');
    root.innerHTML = `
      <div class="modal-backdrop" role="presentation">
        <div class="modal" role="dialog" aria-modal="true" aria-label="${esc(title)}">
          <div class="modal-head">
            <div><h3>${esc(title)}</h3><p>${esc(subtitle)}</p></div>
            <button class="modal-close" type="button" aria-label="关闭" data-close>×</button>
          </div>
          <form id="modal-form">
            <div class="modal-body">${body}</div>
            <div class="modal-foot">
              ${extra}
              <button class="btn btn-ghost" type="button" data-close>取消</button>
              <button class="btn btn-primary" type="submit">${esc(submitText)}</button>
            </div>
          </form>
        </div>
      </div>`;
    const backdrop = $('.modal-backdrop', root);
    const form = $('#modal-form', root);
    const close = () => closeModal();
    $$('[data-close]', root).forEach((button) => button.addEventListener('click', close));
    backdrop.addEventListener('click', (event) => { if (event.target === backdrop) close(); });
    const escHandler = (event) => { if (event.key === 'Escape') close(); };
    document.addEventListener('keydown', escHandler);
    root.dataset.escHandler = '1';
    document._modalEscHandler = escHandler;
    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      const submitButton = $('button[type="submit"]', form);
      const original = submitButton.textContent;
      submitButton.disabled = true;
      submitButton.textContent = '正在保存…';
      try {
        await onSubmit(form);
      } catch (error) {
        toast(error.message || '保存失败', 'error');
        submitButton.disabled = false;
        submitButton.textContent = original;
      }
    });
    if (onReady) onReady(root);
    const firstInput = $('input,select,textarea', root);
    if (firstInput) setTimeout(() => firstInput.focus(), 60);
  }

  function closeModal() {
    $('#modal-root').innerHTML = '';
    if (document._modalEscHandler) {
      document.removeEventListener('keydown', document._modalEscHandler);
      document._modalEscHandler = null;
    }
  }

  // ---------- 路由与启动 ----------
  const ROUTES = {
    dashboard: renderDashboard,
    rooms: renderRooms,
    seats: renderSeats,
    reservations: renderReservations,
    violations: renderViolations,
    blacklist: renderBlacklist,
    feedback: renderFeedback,
  };

  async function renderRoute(force = false) {
    const { path, params } = parseRoute();
    if (!ROUTES[path]) {
      go('#/dashboard');
      return;
    }
    if (!force && state.route === path && JSON.stringify(state.params) === JSON.stringify(params) && $('#content').dataset.ready === '1') {
      return;
    }
    state.route = path;
    state.params = params;
    setPage(path);
    loading();
    $('#content').dataset.ready = '0';
    const requestId = ++state.requestId;
    try {
      await ROUTES[path]();
      if (requestId === state.requestId) $('#content').dataset.ready = '1';
    } catch (error) {
      if (requestId !== state.requestId) return;
      if (error.status === 401) return;
      showContentError(error);
    }
  }

  async function boot() {
    hydrateIcons();
    setToday();
    $('#login-form').addEventListener('submit', async (event) => {
      event.preventDefault();
      if (state.loginBusy) return;
      const username = $('#login-username').value.trim();
      const password = $('#login-password').value;
      const errorNode = $('#login-error');
      errorNode.textContent = '';
      if (!username || !password) {
        errorNode.textContent = '请输入管理员账号和密码';
        return;
      }
      state.loginBusy = true;
      const button = $('#login-form button[type="submit"]');
      button.disabled = true;
      button.textContent = '正在验证…';
      try {
        const data = await api('/auth/admin-login', {
          method: 'POST',
          body: { username, password },
          auth: false,
        });
        if (data.user.role !== 'admin') throw new Error('该账号没有管理权限');
        state.token = data.token;
        state.user = data.user;
        localStorage.setItem('jingyuan_admin_token', data.token);
        $('#login-password').value = '';
        showApp();
        await loadMeta();
        if (!location.hash || location.hash === '#/login') location.hash = '#/dashboard';
        await renderRoute(true);
        toast(`欢迎回来，${data.user.name}`);
      } catch (error) {
        errorNode.textContent = error.message;
        $('#login-password').select();
      } finally {
        state.loginBusy = false;
        button.disabled = false;
        button.textContent = '进入管理后台';
      }
    });

    $('#logout-button').addEventListener('click', () => {
      clearSession();
      showLogin('已安全退出');
      location.hash = '';
    });
    $('#menu-button').addEventListener('click', () => $('#sidebar').classList.toggle('open'));
    document.addEventListener('click', (event) => {
      if ($('#sidebar').classList.contains('open')
        && !event.target.closest('#sidebar')
        && !event.target.closest('#menu-button')) {
        $('#sidebar').classList.remove('open');
      }
    });
    window.addEventListener('hashchange', () => {
      if (state.token) renderRoute();
    });

    if (!state.token) {
      showLogin();
      return;
    }
    try {
      const user = await api('/me');
      if (user.role !== 'admin') {
        showLogin('该账号没有管理权限');
        return;
      }
      state.user = user;
      showApp();
      await loadMeta();
      if (!location.hash || location.hash === '#/login') location.hash = '#/dashboard';
      await renderRoute(true);
    } catch (error) {
      showLogin(error.message || '登录状态已失效');
    }
  }

  async function loadMeta() {
    try {
      state.meta = await api('/meta', { auth: false });
    } catch { /* 元数据不是关键路径 */ }
  }

  document.addEventListener('DOMContentLoaded', boot);
})();
