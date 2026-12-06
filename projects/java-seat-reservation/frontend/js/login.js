document.getElementById('loginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const username = document.getElementById('username').value.trim();
    const password = document.getElementById('password').value;
    const role = document.getElementById('role').value;

    try {
        const user = await apiRequest('/api/login', {
            method: 'POST',
            body: { username, password, role }
        });
        saveUser(user);
        if (role === 'ADMIN') {
            window.location.href = 'admin.html';
        } else {
            window.location.href = 'student.html';
        }
    } catch (err) {
        showMessage('message', err.message);
    }
});

// 已登录则自动跳转
const user = getCurrentUser();
if (user) {
    window.location.href = user.role === 'ADMIN' ? 'admin.html' : 'student.html';
}
