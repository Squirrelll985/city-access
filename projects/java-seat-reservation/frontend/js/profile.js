const user = requireLogin('STUDENT');
if (user) {
    document.getElementById('userInfo').textContent = `${user.name}（${user.username}）`;
}

async function loadProfile() {
    try {
        const profile = await apiRequest(`/api/profile?userId=${user.id}`);
        document.getElementById('username').value = profile.username;
        document.getElementById('name').value = profile.name;
        document.getElementById('phone').value = profile.phone || '';
    } catch (err) {
        showMessage('message', err.message);
    }
}

document.getElementById('profileForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const name = document.getElementById('name').value.trim();
    const phone = document.getElementById('phone').value.trim();

    try {
        await apiRequest('/api/profile/update', {
            method: 'POST',
            body: { userId: user.id, name, phone }
        });
        user.name = name;
        user.phone = phone;
        saveUser(user);
        document.getElementById('userInfo').textContent = `${name}（${user.username}）`;
        showMessage('message', '修改成功', 'success');
    } catch (err) {
        showMessage('message', err.message);
    }
});

loadProfile();
