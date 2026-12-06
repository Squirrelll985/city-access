function normalizeAdminText(value) {
  const text = String(value ?? '').trim();
  if (!text) return '';
  if (text === '超级管理员') return '管理员';
  if (text.startsWith('超级')) return text.replace(/^超级+/, '');
  return text;
}

export function normalizeUserForDisplay(user) {
  if (!user || typeof user !== 'object') return user;
  if (user.role !== 'ADMIN') return user;
  return {
    ...user,
    nickname: normalizeAdminText(user.nickname) || user.nickname,
    realName: normalizeAdminText(user.realName) || user.realName,
  };
}
