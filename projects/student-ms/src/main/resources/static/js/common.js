/* ============================================================
   学生信息管理系统 公共脚本
   包含：接口请求封装、页面框架渲染、提示框、弹窗、分页等公共方法
   ============================================================ */

/* ---------------------------- 图标（内联 SVG，无需外部字体） ---------------------------- */
const ICONS = {
    home: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10.5 12 3l9 7.5"/><path d="M5 9.5V21h14V9.5"/></svg>',
    users: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3.2"/><path d="M3 20c0-3.3 2.7-5.5 6-5.5s6 2.2 6 5.5"/><path d="M16 5.5a3 3 0 0 1 0 5.8"/><path d="M18 14.5c2 .7 3 2.2 3 4"/></svg>',
    book: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H20v15H6.5A2.5 2.5 0 0 0 4 20.5z"/><path d="M4 20.5A2.5 2.5 0 0 1 6.5 18H20v3H6.5A2.5 2.5 0 0 1 4 20.5z"/></svg>',
    chart: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 20V10"/><path d="M10 20V4"/><path d="M16 20v-7"/><path d="M22 20H2"/></svg>',
    bell: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 15V10a6 6 0 1 0-12 0v5l-1.5 3h15z"/><path d="M10 21h4"/></svg>',
    key: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="8" cy="8" r="4"/><path d="M11 11l9 9"/><path d="M17.5 17.5 19 16"/><path d="M14.5 14.5 16 13"/></svg>',
    user: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="3.5"/><path d="M5 20c0-3.5 3.1-5.5 7-5.5s7 2 7 5.5"/></svg>',
    school: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3 2 8l10 5 10-5z"/><path d="M6 11v5c0 1.7 2.7 3 6 3s6-1.3 6-3v-5"/></svg>',
    id: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="2.5" y="5" width="19" height="14" rx="2.5"/><circle cx="8.5" cy="11" r="2.2"/><path d="M5.5 16c.5-1.6 1.6-2.4 3-2.4s2.5.8 3 2.4"/><path d="M15 10h4"/><path d="M15 14h3"/></svg>',
    right: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6"/></svg>'
};

/* ---------------------------- 导航菜单配置 ---------------------------- */
const NAV_ADMIN = [
    { key: 'dashboard', name: '首页概览', href: '/admin/dashboard.html', icon: 'home' },
    { key: 'student', name: '学生信息管理', href: '/admin/student.html', icon: 'users' },
    { key: 'clazz', name: '班级信息管理', href: '/admin/clazz.html', icon: 'school' },
    { key: 'course', name: '课程信息管理', href: '/admin/course.html', icon: 'book' },
    { key: 'score', name: '成绩信息管理', href: '/admin/score.html', icon: 'chart' },
    { key: 'notice', name: '通知公告管理', href: '/admin/notice.html', icon: 'bell' },
    { key: 'user', name: '系统账号管理', href: '/admin/user.html', icon: 'key' },
    { key: 'profile', name: '个人中心', href: '/admin/profile.html', icon: 'user' }
];

const NAV_STUDENT = [
    { key: 'home', name: '我的首页', href: '/student/home.html', icon: 'home' },
    { key: 'info', name: '个人信息', href: '/student/info.html', icon: 'id' },
    { key: 'score', name: '我的成绩', href: '/student/score.html', icon: 'chart' },
    { key: 'notice', name: '通知公告', href: '/student/notice.html', icon: 'bell' },
    { key: 'password', name: '修改密码', href: '/student/password.html', icon: 'key' }
];

/* ---------------------------- 接口请求封装 ---------------------------- */
/**
 * 统一的 fetch 封装
 * @param {string} url 接口地址
 * @param {object} options { method, body }
 * @returns {Promise<any>} 接口返回的 data 部分
 */
async function api(url, options = {}) {
    const opt = {
        method: options.method || 'GET',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'same-origin'
    };
    if (options.body !== undefined) {
        opt.body = JSON.stringify(options.body);
    }
    const res = await fetch(url, opt);
    let data;
    try {
        data = await res.json();
    } catch (e) {
        throw new Error('服务器返回数据格式错误');
    }
    if (data.code === 401) {
        // 登录失效，跳转登录页
        window.location.href = '/login.html';
        throw new Error('未登录');
    }
    if (data.code !== 200) {
        toast(data.msg || '操作失败', 'error');
        throw new Error(data.msg || '操作失败');
    }
    return data.data;
}

/* ---------------------------- 通用工具 ---------------------------- */
/** HTML 转义，防止 XSS 攻击（把用户输入当作纯文本显示） */
function esc(value) {
    if (value === null || value === undefined) return '';
    return String(value)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

/** 轻提示 */
function toast(msg, type = 'info') {
    let box = document.querySelector('.toast-box');
    if (!box) {
        box = document.createElement('div');
        box.className = 'toast-box';
        document.body.appendChild(box);
    }
    const item = document.createElement('div');
    item.className = 'toast ' + (type === 'error' ? 'error' : type === 'success' ? 'success' : '');
    item.textContent = msg;
    box.appendChild(item);
    setTimeout(() => {
        item.style.opacity = '0';
        item.style.transition = 'opacity .25s';
        setTimeout(() => item.remove(), 250);
    }, 2200);
}

/** 日期显示：只取年月日 */
function fmtDate(value) {
    if (!value) return '—';
    return String(value).substring(0, 10);
}

/** 学籍状态徽标 */
function statusBadge(status) {
    if (status === 1) return '<span class="badge badge-green">在读</span>';
    if (status === 2) return '<span class="badge badge-orange">休学</span>';
    if (status === 3) return '<span class="badge badge-gray">毕业</span>';
    return '<span class="badge badge-gray">未知</span>';
}

/** 成绩徽标：不及格标红 */
function scoreBadge(score) {
    const n = Number(score);
    const cls = n < 60 ? 'badge-red' : n >= 90 ? 'badge-green' : 'badge-blue';
    return '<span class="badge ' + cls + ' mono">' + n.toFixed(1) + '</span>';
}

/* ---------------------------- 页面框架 ---------------------------- */
/**
 * 渲染左侧菜单与顶部栏
 * @param {string} role admin / student
 * @param {string} active 当前菜单 key
 * @param {string} title 页面标题
 * @returns {Promise<object>} 当前登录用户
 */
async function boot(role, active, title) {
    const user = await api('/api/auth/current');
    const nav = role === 'admin' ? NAV_ADMIN : NAV_STUDENT;
    const menuHtml = nav.map(item => `
        <a class="nav-item ${item.key === active ? 'active' : ''}" href="${item.href}">
            ${ICONS[item.icon] || ''}<span>${item.name}</span>
        </a>`).join('');

    const roleName = user.role === 'admin' ? '管理员' : '学生';
    const shell = document.createElement('div');
    shell.className = 'layout';
    shell.innerHTML = `
        <aside class="sidebar">
            <div class="brand">
                <h1>学生信息管理系统</h1>
                <p>STUDENT MANAGEMENT</p>
            </div>
            <nav class="nav">${menuHtml}</nav>
            <div class="sidebar-foot">信息工程学院 · 2024级</div>
        </aside>
        <div class="main">
            <header class="topbar">
                <div class="crumb">${role === 'admin' ? '管理员端' : '学生端'} / <b>${esc(title)}</b></div>
                <div class="user-box">
                    <div class="avatar">${esc((user.realName || user.username).charAt(0))}</div>
                    <div>
                        <div>${esc(user.realName || user.username)}</div>
                        <div class="role-tag">${roleName} · ${esc(user.username)}</div>
                    </div>
                    <button class="logout-btn" onclick="doLogout()">退出登录</button>
                </div>
            </header>
            <main class="content" id="page"></main>
        </div>`;
    document.body.appendChild(shell);
    document.title = title + ' - 学生信息管理系统';
    return user;
}

/** 退出登录 */
async function doLogout() {
    try {
        await api('/api/auth/logout', { method: 'POST' });
    } catch (e) {
        /* 忽略异常，直接跳转 */
    }
    window.location.href = '/login.html';
}

/* ---------------------------- 弹窗 ---------------------------- */
/** 打开弹窗，传入标题与主体 HTML，返回弹窗元素 */
function openModal(title, bodyHtml, footHtml) {
    closeModal();
    const mask = document.createElement('div');
    mask.className = 'modal-mask show';
    mask.innerHTML = `
        <div class="modal">
            <div class="modal-head">
                <h4>${esc(title)}</h4>
                <button class="modal-close" type="button" onclick="closeModal()">&times;</button>
            </div>
            <div class="modal-body">${bodyHtml}</div>
            <div class="modal-foot">${footHtml || ''}</div>
        </div>`;
    document.body.appendChild(mask);
    return mask;
}

function closeModal() {
    const mask = document.querySelector('.modal-mask');
    if (mask) mask.remove();
}

/** 确认对话框，返回 Promise<boolean> */
function confirmDialog(message, okText = '确定删除') {
    return new Promise(resolve => {
        const mask = openModal('操作确认',
            `<p style="font-size:13px;color:#374151;line-height:1.9">${esc(message)}</p>`,
            `<button class="btn btn-ghost" type="button" id="cfCancel">取消</button>
             <button class="btn btn-danger" type="button" id="cfOk">${esc(okText)}</button>`);
        mask.querySelector('#cfCancel').onclick = () => {
            closeModal();
            resolve(false);
        };
        mask.querySelector('#cfOk').onclick = () => {
            closeModal();
            resolve(true);
        };
    });
}

/* ---------------------------- 分页条 ---------------------------- */
/**
 * 生成分页 HTML
 * @param {number} total 总条数
 * @param {number} page 当前页
 * @param {number} size 每页条数
 * @param {string} fnName 点击页码时调用的全局函数名
 */
function pagerHtml(total, page, size, fnName) {
    const pages = Math.max(1, Math.ceil(total / size));
    const cur = Math.min(Math.max(1, page), pages);
    const buttons = [];
    buttons.push(`<button ${cur === 1 ? 'disabled' : ''} onclick="${fnName}(${cur - 1})">上一页</button>`);
    let start = Math.max(1, cur - 2);
    let end = Math.min(pages, start + 4);
    start = Math.max(1, end - 4);
    for (let i = start; i <= end; i++) {
        buttons.push(`<button class="${i === cur ? 'active' : ''}" onclick="${fnName}(${i})">${i}</button>`);
    }
    buttons.push(`<button ${cur === pages ? 'disabled' : ''} onclick="${fnName}(${cur + 1})">下一页</button>`);
    return `<div class="pager">
        <span>共 ${total} 条记录，第 ${cur} / ${pages} 页</span>
        <div class="pages">${buttons.join('')}</div>
    </div>`;
}

/* ---------------------------- 表单校验提示 ---------------------------- */
/** 在字段下显示错误提示 */
function showFieldError(input, msg) {
    const field = input.closest('.field');
    if (!field) return;
    field.classList.add('has-error');
    let err = field.querySelector('.err');
    if (!err) {
        err = document.createElement('div');
        err.className = 'err';
        field.appendChild(err);
    }
    err.textContent = msg;
}

/** 清除字段错误提示 */
function clearFieldErrors(scope) {
    (scope || document).querySelectorAll('.field.has-error').forEach(f => {
        f.classList.remove('has-error');
        const err = f.querySelector('.err');
        if (err) err.textContent = '';
    });
}

/** 读取表单数据（按 name 属性收集） */
function formData(scope) {
    const data = {};
    scope.querySelectorAll('[name]').forEach(el => {
        let v = el.value;
        if (typeof v === 'string') v = v.trim();
        data[el.name] = v === '' ? null : v;
    });
    return data;
}
