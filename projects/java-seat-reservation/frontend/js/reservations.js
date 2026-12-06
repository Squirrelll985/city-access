const user = requireLogin('STUDENT');
if (user) {
    document.getElementById('userInfo').textContent = `${user.name}（${user.username}）`;
}

async function loadReservations() {
    const tbody = document.getElementById('reservationList');
    try {
        const list = await apiRequest(`/api/my-reservations?userId=${user.id}`);
        if (!list || list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="7" class="empty">暂无预约记录</td></tr>';
            return;
        }
        tbody.innerHTML = list.map(r => `
            <tr>
                <td>${r.roomName}</td>
                <td>${r.seatNo}</td>
                <td>${r.reserveDate}</td>
                <td>${r.startTime}</td>
                <td>${r.endTime}</td>
                <td>${statusBadge(r.status)}</td>
                <td>
                    ${r.canCancel
                        ? `<button class="btn btn-danger btn-sm" onclick="cancelReservation(${r.id})">取消预约</button>`
                        : '-'}
                </td>
            </tr>
        `).join('');
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="7" class="empty">加载失败：${err.message}</td></tr>`;
    }
}

async function cancelReservation(id) {
    if (!confirm('确定要取消此预约吗？')) return;
    try {
        await apiRequest(`/api/reservations/${id}/cancel`, {
            method: 'POST',
            body: { userId: user.id }
        });
        showMessage('message', '取消成功', 'success');
        loadReservations();
    } catch (err) {
        showMessage('message', err.message);
    }
}

loadReservations();
