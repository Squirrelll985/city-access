/* ============================================================
   墨读 · Web 演示端逻辑
   仅使用原生 JavaScript，与鸿蒙端共用同一套 Spring Boot 接口
   ============================================================ */
'use strict';

const API_BASE = '';
const TOKEN_KEY = 'rn_token';
const USER_KEY = 'rn_user';

const CATEGORIES = ['文学', '外国文学', '历史', '科幻', '心理', '社科', '技术', '其他'];
const PRESET_COVERS = [
  '/covers/huozhe.jpg', '/covers/bainian.jpg', '/covers/santi.jpg', '/covers/xiaowangzi.jpg',
  '/covers/beitaoyan.jpg', '/covers/renleijianshi.jpg', '/covers/yueliang.jpg', '/covers/wanli.jpg'
];

const state = {
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: readStoredUser(),
  view: 'feed',
  category: '',
  sort: 'latest',
  keyword: '',
  page: 1,
  size: 8,
  notes: [],
  total: 0,
  pages: 0,
  categories: [],
  hot: [],
  currentNote: null,
  currentComments: [],
  authMode: 'login',
  pendingView: '',
  pendingAction: '',
  editorRating: 5,
  editingId: 0,
  editingNote: null
};

const $ = (selector) => document.querySelector(selector);

function readStoredUser() {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch (error) {
    return null;
  }
}

function escapeHtml(value) {
  const div = document.createElement('div');
  div.textContent = value === undefined || value === null ? '' : String(value);
  return div.innerHTML;
}

function escapeAttr(value) {
  return escapeHtml(value).replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

function resolveImage(path) {
  if (!path) return '';
  if (path.startsWith('http://') || path.startsWith('https://')) return path;
  return path.startsWith('/') ? path : '/' + path;
}

function formatCount(value) {
  const number = Number(value) || 0;
  if (number >= 10000) return (number / 10000).toFixed(1) + 'w';
  return String(number);
}

function timeAgo(value) {
  if (!value) return '';
  const date = new Date(String(value).replace(/-/g, '/'));
  if (isNaN(date.getTime())) return value;
  const diff = Date.now() - date.getTime();
  if (diff < 0) return '刚刚';
  const minute = 60000;
  const hour = 60 * minute;
  const day = 24 * hour;
  if (diff < minute) return '刚刚';
  if (diff < hour) return Math.floor(diff / minute) + ' 分钟前';
  if (diff < day) return Math.floor(diff / hour) + ' 小时前';
  if (diff < 30 * day) return Math.floor(diff / day) + ' 天前';
  return String(value).slice(0, 10);
}

function ratingHtml(rating) {
  const full = Math.max(0, Math.min(5, Math.round(Number(rating) || 0)));
  return `<span class="rating">${'★'.repeat(full)}${'☆'.repeat(5 - full)}</span>`;
}

function avatarHtml(name, url, className) {
  const cls = className || 'mini-avatar';
  if (url) {
    return `<span class="${cls}"><img src="${escapeAttr(resolveImage(url))}" alt="" onerror="this.remove()"></span>`;
  }
  return `<span class="${cls}">${escapeHtml((name || '读').slice(0, 1))}</span>`;
}

function coverHtml(note, className) {
  const first = escapeHtml((note.bookName || note.title || '书').slice(0, 1));
  const fallback = `<div class="cover-fallback"><b>${first}</b><small>READING</small></div>`;
  const image = note.cover
    ? `<img src="${escapeAttr(resolveImage(note.cover))}" alt="${escapeAttr(note.bookName || '')}" loading="lazy" onerror="this.remove()">`
    : '';
  return `<div class="${className}">${fallback}${image}</div>`;
}

/* ---------------- 请求 ---------------- */
async function api(path, options) {
  const config = options || {};
  const headers = { 'Content-Type': 'application/json' };
  if (state.token) headers.Authorization = 'Bearer ' + state.token;
  const response = await fetch(API_BASE + path, {
    method: config.method || 'GET',
    headers: headers,
    body: config.body ? JSON.stringify(config.body) : undefined
  });
  let payload = null;
  try {
    payload = await response.json();
  } catch (error) {
    throw new Error('服务暂时不可用，请确认后端已启动');
  }
  if (!payload || payload.code !== 0) {
    if (payload && payload.code === 401 && !path.startsWith('/api/auth/login')) clearAuth(false);
    throw new Error(payload && payload.message ? payload.message : '请求失败');
  }
  return payload.data;
}

/* ---------------- 提示与弹窗 ---------------- */
let toastTimer = null;
function toast(message) {
  const element = $('#toast');
  element.textContent = message;
  element.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => element.classList.remove('show'), 2400);
}

function showModal(modal) {
  if (!modal) return;
  modal.classList.add('open');
  modal.setAttribute('aria-hidden', 'false');
  document.body.classList.add('modal-open');
}

function closeModal(modal) {
  if (!modal) return;
  modal.classList.remove('open');
  modal.setAttribute('aria-hidden', 'true');
  if (!document.querySelector('.modal.open')) {
    document.body.classList.remove('modal-open');
  }
}

function askConfirm(title, message, confirmText) {
  return new Promise((resolve) => {
    const wrap = document.createElement('div');
    wrap.className = 'modal open front';
    wrap.innerHTML = `
      <div class="modal-backdrop"></div>
      <div class="modal-panel confirm-panel" role="alertdialog" aria-modal="true">
        <h3>${escapeHtml(title)}</h3>
        <p>${escapeHtml(message)}</p>
        <div class="confirm-actions">
          <button class="btn ghost" data-confirm="no">取消</button>
          <button class="btn primary" data-confirm="yes">${escapeHtml(confirmText || '确定')}</button>
        </div>
      </div>`;
    document.body.appendChild(wrap);
    document.body.classList.add('modal-open');
    const finish = (value) => {
      wrap.remove();
      if (!document.querySelector('.modal.open')) document.body.classList.remove('modal-open');
      resolve(value);
    };
    wrap.addEventListener('click', (event) => {
      const button = event.target.closest('[data-confirm]');
      if (button) finish(button.dataset.confirm === 'yes');
      if (event.target.classList.contains('modal-backdrop')) finish(false);
    });
  });
}

/* ---------------- 登录态 ---------------- */
function updateAuthUI() {
  const avatar = $('#userAvatar');
  const name = $('#userName');
  if (state.user) {
    name.textContent = state.user.nickname;
    avatar.innerHTML = state.user.avatar
      ? `<img src="${escapeAttr(resolveImage(state.user.avatar))}" alt="" onerror="this.remove()">`
      : escapeHtml(state.user.nickname.slice(0, 1));
  } else {
    name.textContent = '登录';
    avatar.textContent = '登';
  }
}

function clearAuth(showMessage) {
  state.token = '';
  state.user = null;
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  updateAuthUI();
  if (showMessage) toast('登录状态已失效，请重新登录');
}

function requireAuth(action) {
  if (state.token && state.user) return true;
  state.pendingAction = action || '';
  openAuth('login');
  return false;
}

function openAuth(mode) {
  state.authMode = mode || 'login';
  $('#authError').textContent = '';
  setAuthMode(state.authMode);
  $('#authModal').classList.add('front');
  showModal($('#authModal'));
  setTimeout(() => $('#authUsername').focus(), 180);
}

function setAuthMode(mode) {
  state.authMode = mode;
  const isRegister = mode === 'register';
  document.querySelectorAll('[data-auth-mode]').forEach((button) => {
    button.classList.toggle('active', button.dataset.authMode === mode);
  });
  $('#nicknameField').classList.toggle('hidden', !isRegister);
  $('#confirmField').classList.toggle('hidden', !isRegister);
  $('#authSubmit').textContent = isRegister ? '注 册' : '登 录';
  $('#authTitle').textContent = isRegister ? '加入墨读' : '欢迎回到墨读';
  $('#authPassword').autocomplete = isRegister ? 'new-password' : 'current-password';
  $('#authError').textContent = '';
}

async function submitAuth(event) {
  event.preventDefault();
  const username = $('#authUsername').value.trim();
  const password = $('#authPassword').value;
  const confirm = $('#authConfirm').value;
  const nickname = $('#authNickname').value.trim();
  const error = $('#authError');
  error.textContent = '';
  if (username.length < 3) { error.textContent = '用户名至少 3 位'; return; }
  if (password.length < 6) { error.textContent = '密码至少 6 位'; return; }
  if (state.authMode === 'register' && password !== confirm) {
    error.textContent = '两次输入的密码不一致';
    return;
  }
  const submit = $('#authSubmit');
  const original = submit.textContent;
  submit.disabled = true;
  submit.textContent = '请稍候…';
  try {
    const result = state.authMode === 'register'
      ? await api('/api/auth/register', { method: 'POST', body: { username, password, nickname } })
      : await api('/api/auth/login', { method: 'POST', body: { username, password } });
    state.token = result.token;
    state.user = result.user;
    localStorage.setItem(TOKEN_KEY, result.token);
    localStorage.setItem(USER_KEY, JSON.stringify(result.user));
    updateAuthUI();
    closeModal($('#authModal'));
    toast(state.authMode === 'register' ? '注册成功，欢迎加入墨读' : '欢迎回来，' + result.user.nickname);
    const pendingView = state.pendingView;
    const pendingAction = state.pendingAction;
    state.pendingView = '';
    state.pendingAction = '';
    if (pendingView) {
      setView(pendingView);
    } else {
      await loadNotes();
    }
    if (pendingAction === 'new-note') {
      openEditor(null);
    }
    if ($('#detailModal').classList.contains('open') && state.currentNote) {
      refreshDetail(state.currentNote.id);
    }
  } catch (requestError) {
    error.textContent = requestError.message;
  } finally {
    submit.disabled = false;
    submit.textContent = original;
  }
}

/* ---------------- 顶栏 / 视图 ---------------- */
function setView(view) {
  if ((view === 'favorites' || view === 'mine') && !state.token) {
    state.pendingView = view;
    openAuth('login');
    return;
  }
  state.view = view;
  state.page = 1;
  state.category = '';
  state.keyword = '';
  $('#searchInput').value = '';
  updateViewChrome();
  if (state.categories.length > 0) renderCategories();
  loadNotes();
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function updateViewChrome() {
  const config = {
    feed: {
      kicker: 'DISCOVER · 发现',
      title: '正在发生',
      emptyTitle: '还没有找到笔记',
      emptyText: '换个关键词，或者写下第一篇笔记吧。'
    },
    favorites: {
      kicker: 'SAVED · 收藏夹',
      title: '想重读的句子',
      emptyTitle: '收藏夹还是空的',
      emptyText: '遇到喜欢的文字，点一下星标就会出现在这里。'
    },
    mine: {
      kicker: 'MY NOTES · 我的',
      title: '我的读书笔记',
      emptyTitle: '还没有写下笔记',
      emptyText: '从今天读到的一句话开始，写下第一篇吧。'
    }
  };
  const current = config[state.view];
  $('#viewKicker').textContent = current.kicker;
  $('#viewTitle').textContent = current.title;
  $('#emptyTitle').textContent = current.emptyTitle;
  $('#emptyText').textContent = current.emptyText;
  document.querySelectorAll('.nav-link').forEach((button) => {
    button.classList.toggle('active', button.dataset.view === state.view);
  });
  $('#sortList').style.opacity = state.view === 'favorites' ? '.45' : '1';
  document.body.dataset.currentView = state.view;
}

/* ---------------- 分类 / 落地统计 / 热榜 ---------------- */
async function loadCategories() {
  try {
    const list = await api('/api/notes/categories');
    state.categories = list || [];
    renderCategories();
    $('#statCategories').textContent = String(state.categories.length);
  } catch (error) {
    // 首页在无数据时也能正常展示，无需打断用户
  }
}

function renderCategories() {
  const total = state.categories.reduce((sum, item) => sum + Number(item.value), 0);
  const items = [{ name: '全部', value: total }].concat(state.categories);
  const showCount = state.view === 'feed';
  $('#categoryList').innerHTML = items.map((item) => {
    const active = (state.category || '全部') === item.name;
    return `<button class="category-btn ${active ? 'active' : ''}" data-category="${escapeAttr(item.name)}">
      <span>${escapeHtml(item.name)}</span>${showCount ? `<span class="count">${item.value}</span>` : ''}
    </button>`;
  }).join('');
}

async function loadLandingStats() {
  try {
    const data = await api('/api/notes?size=50&sort=latest');
    $('#statNotes').textContent = String(data.total);
    const likes = (data.list || []).reduce((sum, note) => sum + Number(note.likeCount || 0), 0);
    $('#statLikes').textContent = formatCount(likes);
    if (!state.categories.length) {
      const unique = new Set((data.list || []).map((note) => note.category));
      $('#statCategories').textContent = String(unique.size);
    }
  } catch (error) {
    // 离线时保留占位符
  }
}

async function loadHot() {
  try {
    state.hot = await api('/api/notes/hot?limit=5');
    renderHot();
  } catch (error) {
    $('#hotList').innerHTML = '<li class="comment-empty">暂无榜单</li>';
  }
}

function renderHot() {
  $('#hotList').innerHTML = state.hot.map((note, index) => `
    <li class="hot-item" data-hot-id="${note.id}">
      <span class="rank ${index < 3 ? 'top' : ''}">${String(index + 1).padStart(2, '0')}</span>
      ${coverHtml(note, 'hot-cover')}
      <div>
        <h4>${escapeHtml(note.title)}</h4>
        <p>${escapeHtml(note.bookName)} · ${formatCount(note.likeCount)} 共鸣</p>
      </div>
    </li>`).join('');
}

/* ---------------- 笔记列表 ---------------- */
async function loadNotes() {
  const grid = $('#noteGrid');
  grid.innerHTML = '<div class="loading-block">正在翻书…</div>';
  $('#emptyState').classList.add('hidden');
  $('#pager').innerHTML = '';
  const params = new URLSearchParams();
  params.set('page', String(state.page));
  params.set('size', String(state.size));
  let url = '';
  if (state.view === 'favorites') {
    url = '/api/notes/favorites?' + params.toString();
  } else if (state.view === 'mine') {
    if (state.keyword) params.set('keyword', state.keyword);
    if (state.category) params.set('category', state.category);
    params.set('sort', state.sort);
    url = '/api/notes/mine?' + params.toString();
  } else {
    if (state.keyword) params.set('keyword', state.keyword);
    if (state.category) params.set('category', state.category);
    params.set('sort', state.sort);
    url = '/api/notes?' + params.toString();
  }
  try {
    const data = await api(url);
    state.notes = data.list || [];
    state.total = data.total || 0;
    state.pages = data.pages || 0;
    state.page = data.page || 1;
    renderNotes();
    renderPager();
    $('#resultCount').textContent = state.total + ' 篇';
  } catch (error) {
    state.notes = [];
    state.total = 0;
    grid.innerHTML = '';
    $('#emptyState').classList.remove('hidden');
    $('#emptyTitle').textContent = '加载失败';
    $('#emptyText').textContent = error.message;
    $('#resultCount').textContent = '0 篇';
    if (!state.token && (state.view === 'favorites' || state.view === 'mine')) {
      setView('feed');
      openAuth('login');
    }
  }
}

function renderNotes() {
  const grid = $('#noteGrid');
  if (!state.notes.length) {
    grid.innerHTML = '';
    $('#emptyState').classList.remove('hidden');
    return;
  }
  $('#emptyState').classList.add('hidden');
  grid.innerHTML = state.notes.map((note) => noteCardHtml(note)).join('');
}

function noteCardHtml(note) {
  const privateBadge = note.isPublic === false ? '<span class="pill">仅自己可见</span>' : '';
  return `
    <article class="note-card" data-id="${note.id}">
      ${coverHtml(note, 'note-cover')}
      <div class="note-main">
        <div class="note-top">
          <span class="pill">${escapeHtml(note.category)}</span>
          <span>${privateBadge} ${ratingHtml(note.rating)}</span>
        </div>
        <h3>${escapeHtml(note.title)}</h3>
        <p class="note-book">《${escapeHtml(note.bookName)}》 · ${escapeHtml(note.bookAuthor || '佚名')}</p>
        <p class="note-excerpt">${escapeHtml(note.summary)}</p>
        <div class="note-author">
          ${avatarHtml(note.authorName, note.authorAvatar)}
          <span>${escapeHtml(note.authorName)}</span>
          <span>·</span>
          <span>${timeAgo(note.createdAt)}</span>
        </div>
        <div class="note-actions">
          <button class="${note.liked ? 'active-like' : ''}" data-act="like" data-id="${note.id}">
            ${note.liked ? '♥' : '♡'} ${formatCount(note.likeCount)}
          </button>
          <button class="${note.favorited ? 'active-fav' : ''}" data-act="fav" data-id="${note.id}">
            ${note.favorited ? '★' : '☆'} ${formatCount(note.favoriteCount)}
          </button>
          <span class="views">${formatCount(note.viewCount)} 阅读</span>
        </div>
      </div>
    </article>`;
}

function renderPager() {
  const pager = $('#pager');
  if (!state.pages || state.pages <= 1) {
    pager.innerHTML = '';
    return;
  }
  pager.innerHTML = `
    <button data-page="${state.page - 1}" ${state.page <= 1 ? 'disabled' : ''}>上一页</button>
    <span class="page-info">第 ${state.page} / ${state.pages} 页</span>
    <button data-page="${state.page + 1}" ${state.page >= state.pages ? 'disabled' : ''}>下一页</button>`;
}

/* ---------------- 点赞 / 收藏 ---------------- */
async function toggleLike(id) {
  if (!requireAuth('')) return;
  try {
    const result = await api('/api/notes/' + id + '/like', { method: 'POST' });
    applyNoteState(id, { liked: result.liked, likeCount: result.likeCount });
    if (state.currentNote && state.currentNote.id === id) {
      state.currentNote.liked = result.liked;
      state.currentNote.likeCount = result.likeCount;
      renderDetail(state.currentNote, state.currentComments);
    }
    toast(result.liked ? '已点赞' : '已取消点赞');
  } catch (error) {
    toast(error.message);
  }
}

async function toggleFavorite(id) {
  if (!requireAuth('')) return;
  try {
    const result = await api('/api/notes/' + id + '/favorite', { method: 'POST' });
    applyNoteState(id, { favorited: result.favorited, favoriteCount: result.favoriteCount });
    if (state.currentNote && state.currentNote.id === id) {
      state.currentNote.favorited = result.favorited;
      state.currentNote.favoriteCount = result.favoriteCount;
      renderDetail(state.currentNote, state.currentComments);
    }
    if (state.view === 'favorites' && !result.favorited) {
      await loadNotes();
    }
    toast(result.favorited ? '已加入收藏' : '已取消收藏');
  } catch (error) {
    toast(error.message);
  }
}

function applyNoteState(id, patch) {
  const note = state.notes.find((item) => item.id === id);
  if (!note) return;
  Object.assign(note, patch);
  renderNotes();
}

/* ---------------- 详情 ---------------- */
async function openDetail(id) {
  showModal($('#detailModal'));
  $('#detailBody').innerHTML = '<div class="loading-block">正在打开笔记…</div>';
  await refreshDetail(id);
}

async function refreshDetail(id) {
  try {
    const note = await api('/api/notes/' + id);
    const comments = await api('/api/notes/' + id + '/comments?page=1&size=50');
    state.currentNote = note;
    state.currentComments = comments.list || [];
    renderDetail(note, state.currentComments);
    const index = state.notes.findIndex((item) => item.id === id);
    if (index >= 0) state.notes[index] = note;
  } catch (error) {
    closeModal($('#detailModal'));
    toast(error.message);
  }
}

function renderDetail(note, comments) {
  const owner = state.user && state.user.id === note.userId;
  const tags = (note.tags || '').split(',').filter((tag) => tag.trim().length > 0);
  const tagHtml = tags.length
    ? `<div class="detail-tags">${tags.map((tag) => `<span>#${escapeHtml(tag.trim())}</span>`).join('')}</div>`
    : '';
  const commentHtml = comments.length
    ? comments.map((comment) => {
      const canDelete = state.user && (state.user.id === comment.userId || state.user.id === note.userId);
      return `<div class="comment">
        ${avatarHtml(comment.authorName, comment.authorAvatar, 'comment-avatar')}
        <div>
          <div class="comment-head">
            <b>${escapeHtml(comment.authorName)}</b>
            <time>${timeAgo(comment.createdAt)}</time>
            ${canDelete ? `<button data-comment-id="${comment.id}">删除</button>` : ''}
          </div>
          <p>${escapeHtml(comment.content)}</p>
        </div>
      </div>`;
    }).join('')
    : '<p class="comment-empty">还没有评论，来做第一个读者吧。</p>';

  $('#detailBody').innerHTML = `
    <section class="detail-hero">
      ${coverHtml(note, 'cover')}
      <div>
        <span class="pill">${escapeHtml(note.category)}${note.isPublic === false ? ' · 仅自己可见' : ''}</span>
        <h2>${escapeHtml(note.title)}</h2>
        <p class="detail-book">《${escapeHtml(note.bookName)}》 · ${escapeHtml(note.bookAuthor || '佚名')}</p>
        <div class="detail-author">
          ${avatarHtml(note.authorName, note.authorAvatar)}
          <span>${escapeHtml(note.authorName)}</span>
          <span>·</span>
          <span>${timeAgo(note.createdAt)}</span>
        </div>
        <div class="detail-stats">
          <span>${ratingHtml(note.rating)}</span>
          <span>${formatCount(note.viewCount)} 次阅读</span>
          <span>${formatCount(note.likeCount)} 次共鸣</span>
          <span>${formatCount(note.favoriteCount)} 人收藏</span>
        </div>
      </div>
    </section>
    <section class="detail-body">
      ${tagHtml}
      <div class="detail-content">${escapeHtml(note.content)}</div>
      <div class="detail-actions">
        <button class="action-pill ${note.liked ? 'liked' : ''}" data-detail-act="like">
          ${note.liked ? '♥' : '♡'} ${formatCount(note.likeCount)} 共鸣
        </button>
        <button class="action-pill ${note.favorited ? 'faved' : ''}" data-detail-act="fav">
          ${note.favorited ? '★' : '☆'} ${note.favorited ? '已收藏' : '收藏'}
        </button>
        <span class="action-spacer"></span>
        ${owner ? '<button class="action-pill" data-detail-act="edit">编辑</button>' : ''}
        ${owner ? '<button class="action-pill danger" data-detail-act="delete">删除</button>' : ''}
      </div>
      <div class="comments">
        <h3>评论 <span>${comments.length}</span></h3>
        <div class="comment-list">${commentHtml}</div>
        <form class="comment-form" id="commentForm">
          <textarea id="commentText" maxlength="500" placeholder="写下你的想法…"></textarea>
          <button class="btn primary" type="submit">发布</button>
        </form>
      </div>
    </section>`;
}

async function submitComment(event) {
  event.preventDefault();
  const textarea = $('#commentText');
  const content = textarea ? textarea.value.trim() : '';
  if (!content) { toast('先写点什么吧'); return; }
  if (!requireAuth('')) return;
  try {
    const comment = await api('/api/notes/' + state.currentNote.id + '/comments', {
      method: 'POST',
      body: { content: content }
    });
    state.currentComments.push(comment);
    state.currentNote.commentCount = (state.currentNote.commentCount || 0) + 1;
    renderDetail(state.currentNote, state.currentComments);
    toast('评论已发布');
  } catch (error) {
    toast(error.message);
  }
}

async function removeComment(id) {
  if (!await askConfirm('删除评论', '确定要删除这条评论吗？', '删除')) return;
  try {
    await api('/api/comments/' + id, { method: 'DELETE' });
    state.currentComments = state.currentComments.filter((item) => item.id !== id);
    state.currentNote.commentCount = Math.max(0, (state.currentNote.commentCount || 1) - 1);
    renderDetail(state.currentNote, state.currentComments);
    toast('评论已删除');
  } catch (error) {
    toast(error.message);
  }
}

async function deleteCurrentNote() {
  if (!state.currentNote) return;
  if (!await askConfirm('删除这篇笔记？', '删除后无法恢复，点赞与评论也会一并清除。', '删除')) return;
  try {
    await api('/api/notes/' + state.currentNote.id, { method: 'DELETE' });
    closeModal($('#detailModal'));
    state.currentNote = null;
    toast('笔记已删除');
    await loadNotes();
    loadLandingStats();
    loadHot();
    loadCategories();
  } catch (error) {
    toast(error.message);
  }
}

/* ---------------- 编辑器 ---------------- */
let editorCoverValue = '';

function openEditor(note) {
  if (!state.token) {
    state.pendingAction = 'new-note';
    openAuth('login');
    return;
  }
  state.editingNote = note || null;
  state.editingId = note ? note.id : 0;
  state.editorRating = note ? note.rating : 5;
  editorCoverValue = note ? note.cover : '';

  $('#editorTitle').textContent = note ? '编辑读书笔记' : '写一篇读书笔记';
  $('#editorSubmit').textContent = note ? '保存修改' : '发布笔记';
  $('#editTitle').value = note ? note.title : '';
  $('#editBook').value = note ? note.bookName : '';
  $('#editAuthor').value = note ? note.bookAuthor : '';
  $('#editTags').value = note ? note.tags : '';
  $('#editSummary').value = note ? note.summary : '';
  $('#editContent').value = note ? note.content : '';
  $('#editCover').value = editorCoverValue;
  $('#editPublic').checked = note ? note.isPublic : true;
  $('#editorError').textContent = '';

  const categories = CATEGORIES.slice();
  if (note && note.category && categories.indexOf(note.category) < 0) categories.unshift(note.category);
  $('#editCategory').innerHTML = categories.map((category) =>
    `<option value="${escapeAttr(category)}" ${note && note.category === category ? 'selected' : ''}>${escapeHtml(category)}</option>`
  ).join('');
  if (!note) $('#editCategory').value = '文学';

  $('#coverPresets').innerHTML = PRESET_COVERS.map((path) =>
    `<button type="button" data-cover="${escapeAttr(path)}" class="${editorCoverValue === path ? 'active' : ''}">
      <img src="${escapeAttr(path)}" alt="">
    </button>`).join('');

  renderEditorCover();
  renderEditorRating();
  showModal($('#editorModal'));
  setTimeout(() => $('#editTitle').focus(), 180);
}

function renderEditorCover() {
  const preview = $('#editorCoverPreview');
  const first = escapeHtml(($('#editBook').value || $('#editTitle').value || '书').slice(0, 1));
  preview.innerHTML = `
    <div class="cover-fallback"><b>${first}</b><small>READING</small></div>
    ${editorCoverValue ? `<img src="${escapeAttr(resolveImage(editorCoverValue))}" alt="" onerror="this.remove()">` : ''}`;
  document.querySelectorAll('#coverPresets [data-cover]').forEach((button) => {
    button.classList.toggle('active', button.dataset.cover === editorCoverValue);
  });
}

function renderEditorRating() {
  $('#ratingInput').innerHTML = [1, 2, 3, 4, 5].map((star) =>
    `<button type="button" data-star="${star}" class="${star <= state.editorRating ? 'on' : ''}" aria-label="${star} 星">★</button>`
  ).join('');
}

async function submitEditor(event) {
  event.preventDefault();
  const error = $('#editorError');
  error.textContent = '';
  const title = $('#editTitle').value.trim();
  const bookName = $('#editBook').value.trim();
  const content = $('#editContent').value.trim();
  if (!title) { error.textContent = '给这篇笔记起个标题吧'; return; }
  if (!bookName) { error.textContent = '请填写书名'; return; }
  if (!content) { error.textContent = '笔记正文不能为空'; return; }
  const payload = {
    title: title,
    bookName: bookName,
    bookAuthor: $('#editAuthor').value.trim(),
    category: $('#editCategory').value,
    cover: editorCoverValue,
    summary: $('#editSummary').value.trim(),
    content: content,
    rating: state.editorRating,
    isPublic: $('#editPublic').checked,
    tags: $('#editTags').value.trim()
  };
  const submit = $('#editorSubmit');
  const original = submit.textContent;
  submit.disabled = true;
  submit.textContent = '保存中…';
  try {
    const saved = state.editingId
      ? await api('/api/notes/' + state.editingId, { method: 'PUT', body: payload })
      : await api('/api/notes', { method: 'POST', body: payload });
    closeModal($('#editorModal'));
    toast(state.editingId ? '修改已保存' : '笔记已发布');
    await loadNotes();
    loadLandingStats();
    loadHot();
    loadCategories();
    if ($('#detailModal').classList.contains('open') && state.currentNote && state.currentNote.id === saved.id) {
      state.currentNote = saved;
      await refreshDetail(saved.id);
    }
  } catch (requestError) {
    error.textContent = requestError.message;
  } finally {
    submit.disabled = false;
    submit.textContent = original;
  }
}

/* ---------------- 个人中心 ---------------- */
async function openProfile() {
  if (!state.token || !state.user) { openAuth('login'); return; }
  showModal($('#profileModal'));
  $('#profileBody').innerHTML = '<div class="loading-block">正在整理你的书房…</div>';
  try {
    const overview = await api('/api/stats/overview');
    renderProfile(overview);
  } catch (error) {
    $('#profileBody').innerHTML = `<div class="loading-block">${escapeHtml(error.message)}</div>`;
  }
}

function renderProfile(overview) {
  const user = state.user;
  const max = Math.max(1, ...(overview.categories || []).map((item) => item.value));
  const bars = (overview.categories || []).map((item) => `
    <div class="profile-bar">
      <span>${escapeHtml(item.name)}</span>
      <span class="track"><span class="fill" style="width:${Math.max(6, Math.round(item.value / max * 100))}%"></span></span>
      <span>${item.value}</span>
    </div>`).join('');
  $('#profileBody').innerHTML = `
    <div class="profile-head">
      ${user.avatar
        ? `<span class="profile-avatar"><img src="${escapeAttr(resolveImage(user.avatar))}" alt="" onerror="this.remove()"></span>`
        : `<span class="profile-avatar">${escapeHtml(user.nickname.slice(0, 1))}</span>`}
      <div>
        <h2>${escapeHtml(user.nickname)}</h2>
        <p>@${escapeHtml(user.username)} · 加入于 ${escapeHtml(String(user.createdAt || '').slice(0, 10))}</p>
      </div>
    </div>
    ${user.bio ? `<p class="profile-bio">${escapeHtml(user.bio)}</p>` : ''}
    <div class="profile-stats">
      <div class="profile-stat"><strong>${overview.noteCount}</strong><span>篇笔记</span></div>
      <div class="profile-stat"><strong>${formatCount(overview.likeCount)}</strong><span>获赞</span></div>
      <div class="profile-stat"><strong>${formatCount(overview.favoriteCount)}</strong><span>被收藏</span></div>
    </div>
    <div class="profile-bars">${bars || '<p class="comment-empty">写下一篇笔记后，这里会长出你的阅读地图。</p>'}</div>
    <div class="profile-stats" style="margin-top:0">
      <div class="profile-stat"><strong>${formatCount(overview.viewCount)}</strong><span>累计阅读</span></div>
      <div class="profile-stat"><strong>${formatCount(overview.commentCount)}</strong><span>收到评论</span></div>
      <div class="profile-stat"><strong>+${overview.weekNotes}</strong><span>本周新增</span></div>
    </div>
    <div class="profile-actions">
      <button class="btn primary" data-profile="mine">查看我的笔记</button>
      <button class="btn ghost" data-profile="new">写一篇新笔记</button>
      <button class="btn ghost" data-profile="logout">退出登录</button>
    </div>
    <p class="profile-note">数据实时来自 Spring Boot 接口</p>`;
}

/* ---------------- 事件绑定 ---------------- */
function bindEvents() {
  document.addEventListener('click', async (event) => {
    const viewButton = event.target.closest('[data-view]');
    if (viewButton) {
      setView(viewButton.dataset.view);
      return;
    }

    const closeButton = event.target.closest('[data-close]');
    if (closeButton) {
      closeModal(closeButton.closest('.modal'));
      return;
    }

    const actionButton = event.target.closest('[data-action]');
    if (actionButton) {
      const action = actionButton.dataset.action;
      if (action === 'new-note') {
        if (requireAuth('new-note')) openEditor(null);
      }
      if (action === 'scroll-feed') {
        $('#feedSection').scrollIntoView({ behavior: 'smooth', block: 'start' });
      }
      return;
    }

    const sortButton = event.target.closest('[data-sort]');
    if (sortButton) {
      if (state.view === 'favorites') {
        state.view = 'feed';
        updateViewChrome();
      }
      state.sort = sortButton.dataset.sort;
      state.page = 1;
      document.querySelectorAll('[data-sort]').forEach((button) => {
        button.classList.toggle('active', button.dataset.sort === state.sort);
      });
      loadNotes();
      return;
    }

    const categoryButton = event.target.closest('[data-category]');
    if (categoryButton) {
      if (state.view === 'favorites') {
        state.view = 'feed';
        updateViewChrome();
      }
      state.category = categoryButton.dataset.category === '全部' ? '' : categoryButton.dataset.category;
      state.page = 1;
      renderCategories();
      loadNotes();
      return;
    }

    const authTab = event.target.closest('[data-auth-mode]');
    if (authTab) {
      setAuthMode(authTab.dataset.authMode);
      return;
    }

    const userButton = event.target.closest('#userBtn');
    if (userButton) {
      if (state.token && state.user) openProfile();
      else openAuth('login');
      return;
    }

    const hotItem = event.target.closest('[data-hot-id]');
    if (hotItem) {
      openDetail(Number(hotItem.dataset.hotId));
      return;
    }

    if (event.target.id === 'demoFill') {
      $('#authUsername').value = 'demo';
      $('#authPassword').value = '123456';
      setAuthMode('login');
      $('#authError').textContent = '';
      return;
    }
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      const openModals = document.querySelectorAll('.modal.open');
      if (openModals.length) closeModal(openModals[openModals.length - 1]);
    }
  });

  $('#authForm').addEventListener('submit', submitAuth);
  $('#editorForm').addEventListener('submit', submitEditor);

  let searchTimer = null;
  $('#searchInput').addEventListener('input', (event) => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => {
      const keyword = event.target.value.trim();
      if (keyword && state.view !== 'feed' && state.view !== 'mine') {
        state.view = 'feed';
        updateViewChrome();
      }
      state.keyword = keyword;
      state.page = 1;
      loadNotes();
    }, 380);
  });

  $('#noteGrid').addEventListener('click', async (event) => {
    const action = event.target.closest('[data-act]');
    if (action) {
      event.stopPropagation();
      const id = Number(action.dataset.id);
      if (action.dataset.act === 'like') await toggleLike(id);
      if (action.dataset.act === 'fav') await toggleFavorite(id);
      return;
    }
    const card = event.target.closest('.note-card');
    if (card) openDetail(Number(card.dataset.id));
  });

  $('#pager').addEventListener('click', (event) => {
    const button = event.target.closest('[data-page]');
    if (!button || button.disabled) return;
    state.page = Number(button.dataset.page);
    loadNotes();
    $('#feedSection').scrollIntoView({ behavior: 'smooth', block: 'start' });
  });

  $('#detailBody').addEventListener('click', async (event) => {
    const action = event.target.closest('[data-detail-act]');
    if (action) {
      const type = action.dataset.detailAct;
      if (type === 'like') await toggleLike(state.currentNote.id);
      if (type === 'fav') await toggleFavorite(state.currentNote.id);
      if (type === 'edit') openEditor(state.currentNote);
      if (type === 'delete') await deleteCurrentNote();
      return;
    }
    const commentButton = event.target.closest('[data-comment-id]');
    if (commentButton) {
      await removeComment(Number(commentButton.dataset.commentId));
    }
  });

  $('#detailBody').addEventListener('submit', async (event) => {
    if (event.target.id === 'commentForm') {
      event.preventDefault();
      await submitComment(event);
    }
  });

  $('#ratingInput').addEventListener('click', (event) => {
    const star = event.target.closest('[data-star]');
    if (!star) return;
    state.editorRating = Number(star.dataset.star);
    renderEditorRating();
  });

  $('#coverPresets').addEventListener('click', (event) => {
    const button = event.target.closest('[data-cover]');
    if (!button) return;
    editorCoverValue = button.dataset.cover;
    $('#editCover').value = editorCoverValue;
    renderEditorCover();
  });

  $('#editCover').addEventListener('input', (event) => {
    editorCoverValue = event.target.value.trim();
    renderEditorCover();
  });

  ['#editBook', '#editTitle'].forEach((selector) => {
    $(selector).addEventListener('input', renderEditorCover);
  });

  $('#profileBody').addEventListener('click', (event) => {
    const button = event.target.closest('[data-profile]');
    if (!button) return;
    const action = button.dataset.profile;
    if (action === 'mine') {
      closeModal($('#profileModal'));
      setView('mine');
    }
    if (action === 'new') {
      closeModal($('#profileModal'));
      openEditor(null);
    }
    if (action === 'logout') {
      clearAuth(false);
      closeModal($('#profileModal'));
      setView('feed');
      toast('已退出登录，下次见');
    }
  });
}

document.addEventListener('DOMContentLoaded', async () => {
  bindEvents();
  updateAuthUI();
  updateViewChrome();
  const params = new URLSearchParams(location.search);

  // 演示入口：/demo/?demo=1 自动登录演示账号，方便答辩投屏
  if (params.get('demo') === '1') {
    try {
      const result = await api('/api/auth/login', {
        method: 'POST',
        body: { username: 'demo', password: '123456' }
      });
      state.token = result.token;
      state.user = result.user;
      localStorage.setItem(TOKEN_KEY, result.token);
      localStorage.setItem(USER_KEY, JSON.stringify(result.user));
      updateAuthUI();
    } catch (error) {
      toast(error.message);
    }
  }

  await loadNotes();
  loadCategories();
  loadLandingStats();
  loadHot();

  const noteId = Number(params.get('note') || 0);
  if (noteId > 0) openDetail(noteId);
  if (params.get('login') === '1') openAuth('login');
});
