/**
 * API 请求封装
 * 统一与后端 Java 服务通信
 */
const API_BASE = 'http://localhost:8080';

/** 通用 fetch 请求 */
async function apiRequest(url, options = {}) {
    const defaultOptions = {
        headers: { 'Content-Type': 'application/json' },
    };
    const merged = { ...defaultOptions, ...options };
    if (merged.body && typeof merged.body === 'object') {
        merged.body = JSON.stringify(merged.body);
    }

    const response = await fetch(API_BASE + url, merged);
    const result = await response.json();

    if (result.code !== 200) {
        throw new Error(result.message || '请求失败');
    }
    return result.data;
}

/** 获取当前登录用户 */
function getCurrentUser() {
    const userStr = localStorage.getItem('user');
    if (!userStr) return null;
    try {
        return JSON.parse(userStr);
    } catch {
        return null;
    }
}

/** 保存登录用户 */
function saveUser(user) {
    localStorage.setItem('user', JSON.stringify(user));
}

/** 退出登录 */
function logout() {
    localStorage.removeItem('user');
    window.location.href = 'login.html';
}

/** 检查登录状态，未登录则跳转 */
function requireLogin(role) {
    const user = getCurrentUser();
    if (!user) {
        window.location.href = 'login.html';
        return null;
    }
    if (role && user.role !== role) {
        alert('无权访问此页面');
        window.location.href = user.role === 'ADMIN' ? 'admin.html' : 'student.html';
        return null;
    }
    return user;
}

/** 显示消息 */
function showMessage(containerId, message, type = 'error') {
    const container = document.getElementById(containerId);
    if (!container) return;
    container.innerHTML = `<div class="alert alert-${type}">${message}</div>`;
    if (type === 'success') {
        setTimeout(() => { container.innerHTML = ''; }, 3000);
    }
}

/** 格式化日期为 yyyy-MM-dd */
function formatDate(date) {
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
}

/** 获取明天日期 */
function getTomorrow() {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return formatDate(d);
}

/** 状态徽章 HTML */
function statusBadge(status) {
    const map = {
        'OPEN': '<span class="badge badge-open">开放</span>',
        'CLOSED': '<span class="badge badge-closed">关闭</span>',
        'RESERVED': '<span class="badge badge-reserved">已预约</span>',
        'CANCELLED': '<span class="badge badge-cancelled">已取消</span>',
        'FINISHED': '<span class="badge badge-finished">已完成</span>',
        'NORMAL': '<span class="badge badge-open">正常</span>',
        'REPAIR': '<span class="badge badge-repair">维修</span>',
    };
    return map[status] || status;
}
