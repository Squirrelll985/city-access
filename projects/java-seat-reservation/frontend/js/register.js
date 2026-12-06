document.getElementById('registerForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const username = document.getElementById('username').value.trim();
    const name = document.getElementById('name').value.trim();
    const phone = document.getElementById('phone').value.trim();
    const password = document.getElementById('password').value;
    const confirmPassword = document.getElementById('confirmPassword').value;

    if (password !== confirmPassword) {
        showMessage('message', '两次输入的密码不一致');
        return;
    }

    try {
        await apiRequest('/api/register', {
            method: 'POST',
            body: { username, password, name, phone }
        });
        showMessage('message', '注册成功，即将跳转登录页...', 'success');
        setTimeout(() => { window.location.href = 'login.html'; }, 1500);
    } catch (err) {
        showMessage('message', err.message);
    }
});
