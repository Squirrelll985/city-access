const pad = (value) => String(value).padStart(2, '0');

function formatDate(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

function formatMonthDay(date) {
  return `${pad(date.getMonth() + 1)}.${pad(date.getDate())}`;
}

function addDays(date, days) {
  const next = new Date(date.getFullYear(), date.getMonth(), date.getDate());
  next.setDate(next.getDate() + days);
  return next;
}

function buildDateOptions(days = 7) {
  const base = new Date();
  const weekdays = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
  const result = [];
  for (let index = 0; index < days; index += 1) {
    const day = addDays(base, index);
    result.push({
      date: formatDate(day),
      label: index === 0 ? '今天' : index === 1 ? '明天' : weekdays[day.getDay()],
      sub: formatMonthDay(day),
      weekday: weekdays[day.getDay()],
    });
  }
  return result;
}

function pad2(value) {
  return String(value).padStart(2, '0');
}

function dateTimeText(value) {
  if (!value) return '—';
  return String(value).slice(5, 16).replace(/-/g, '.');
}

function timeText(value) {
  return value ? String(value).slice(0, 5) : '';
}

function minutesToTime(minutes) {
  const hour = Math.floor(minutes / 60);
  return `${pad2(hour)}:${pad2(minutes % 60)}`;
}

function timeToMinutes(value) {
  if (!value) return 0;
  const [hour, minute] = String(value).split(':').map(Number);
  return hour * 60 + minute;
}

function formatDuration(minutes) {
  const total = Number(minutes || 0);
  if (total < 60) return `${total} 分钟`;
  const hours = Math.floor(total / 60);
  const rest = total % 60;
  return rest ? `${hours} 小时 ${rest} 分` : `${hours} 小时`;
}

function formatHours(minutes) {
  return (Number(minutes || 0) / 60).toFixed(1);
}

function greeting() {
  const hour = new Date().getHours();
  if (hour < 6) return '夜深了';
  if (hour < 11) return '早上好';
  if (hour < 14) return '中午好';
  if (hour < 18) return '下午好';
  return '晚上好';
}

function formatCountdown(seconds) {
  const total = Math.max(0, Number(seconds || 0));
  const minute = Math.floor(total / 60);
  const second = total % 60;
  return `${pad2(minute)}:${pad2(second)}`;
}

function statusClass(status) {
  return {
    reserved: 'tag-gold',
    checked_in: 'tag-green',
    completed: 'tag-blue',
    cancelled: 'tag-gray',
    no_show: 'tag-red',
    leave_timeout: 'tag-red',
    pending: 'tag-gold',
    processing: 'tag-blue',
    resolved: 'tag-green',
  }[status] || 'tag-gray';
}

function statusText(status) {
  return {
    reserved: '已预约',
    checked_in: '使用中',
    completed: '已完成',
    cancelled: '已取消',
    no_show: '爽约',
    leave_timeout: '暂离超时',
    pending: '待处理',
    processing: '处理中',
    resolved: '已解决',
  }[status] || status;
}

function seatTypeText(type) {
  return { window: '窗', power: '电', standard: '' }[type] || '';
}

module.exports = {
  addDays,
  buildDateOptions,
  dateTimeText,
  formatCountdown,
  formatDate,
  formatDuration,
  formatHours,
  greeting,
  minutesToTime,
  pad2,
  seatTypeText,
  statusClass,
  statusText,
  timeText,
  timeToMinutes,
};
