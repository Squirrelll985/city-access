const user = requireLogin('STUDENT');
if (user) {
    document.getElementById('userInfo').textContent = `${user.name}（${user.username}）`;
}

async function loadRooms() {
    const container = document.getElementById('roomList');
    try {
        const rooms = await apiRequest('/api/rooms');
        if (!rooms || rooms.length === 0) {
            container.innerHTML = '<div class="empty">暂无开放的自习室</div>';
            return;
        }
        container.innerHTML = rooms.map(room => `
            <div class="room-card">
                <h3>${room.name}</h3>
                <div class="info">
                    <div>📍 位置：${room.location}</div>
                    <div>🕐 开放时间：${room.openTime} - ${room.closeTime}</div>
                    <div>状态：${statusBadge(room.status)}</div>
                </div>
                <div class="stats">
                    <div class="stat-item">
                        <div class="num">${room.totalSeats}</div>
                        <div class="label">总座位</div>
                    </div>
                    <div class="stat-item">
                        <div class="num">${room.freeSeats}</div>
                        <div class="label">可用座位</div>
                    </div>
                </div>
                <a href="seat.html?roomId=${room.id}&roomName=${encodeURIComponent(room.name)}" class="btn btn-primary btn-block">选座预约</a>
            </div>
        `).join('');
    } catch (err) {
        container.innerHTML = `<div class="empty">加载失败：${err.message}</div>`;
    }
}

loadRooms();
