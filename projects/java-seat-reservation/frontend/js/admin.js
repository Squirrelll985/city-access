const user = requireLogin('ADMIN');
if (user) {
    document.getElementById('userInfo').textContent = `管理员：${user.name}`;
}

let allRooms = [];
let editingRoomId = null;
let editingSeatId = null;

// 面板切换
function switchPanel(panel) {
    document.querySelectorAll('.admin-panel').forEach(p => p.classList.remove('active'));
    document.querySelectorAll('.menu-item').forEach(m => m.classList.remove('active'));
    document.getElementById('panel-' + panel).classList.add('active');
    document.querySelector(`.menu-item[data-panel="${panel}"]`).classList.add('active');

    if (panel === 'rooms') loadRooms();
    if (panel === 'seats') loadRoomSelect();
    if (panel === 'reservations') loadReservations();
    if (panel === 'statistics') loadStatistics();
    if (panel === 'ai') initPredictDate();
}

// ========== 自习室管理 ==========
async function loadRooms() {
    const tbody = document.getElementById('roomTable');
    try {
        allRooms = await apiRequest('/api/admin/rooms');
        if (!allRooms.length) {
            tbody.innerHTML = '<tr><td colspan="8" class="empty">暂无自习室</td></tr>';
            return;
        }
        tbody.innerHTML = allRooms.map(r => `
            <tr>
                <td>${r.id}</td><td>${r.name}</td><td>${r.location}</td>
                <td>${r.openTime}</td><td>${r.closeTime}</td>
                <td>${r.totalSeats}</td><td>${statusBadge(r.status)}</td>
                <td>
                    <button class="btn btn-primary btn-sm" onclick="editRoom(${r.id})">编辑</button>
                    <button class="btn btn-danger btn-sm" onclick="deleteRoom(${r.id})">删除</button>
                </td>
            </tr>
        `).join('');
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="8">加载失败：${err.message}</td></tr>`;
    }
}

function showRoomModal(room) {
    editingRoomId = room ? room.id : null;
    document.getElementById('roomModalTitle').textContent = room ? '编辑自习室' : '新增自习室';
    document.getElementById('roomId').value = room ? room.id : '';
    document.getElementById('roomName').value = room ? room.name : '';
    document.getElementById('roomLocation').value = room ? room.location : '';
    document.getElementById('roomOpenTime').value = room ? room.openTime : '08:00';
    document.getElementById('roomCloseTime').value = room ? room.closeTime : '22:00';
    document.getElementById('roomStatus').value = room ? room.status : 'OPEN';
    document.getElementById('roomModal').classList.add('show');
}

function closeRoomModal() {
    document.getElementById('roomModal').classList.remove('show');
}

function editRoom(id) {
    const room = allRooms.find(r => r.id === id);
    if (room) showRoomModal(room);
}

async function deleteRoom(id) {
    if (!confirm('确定删除该自习室？关联座位将一并删除。')) return;
    try {
        await apiRequest('/api/admin/rooms/delete', { method: 'POST', body: { id } });
        showMessage('message', '删除成功', 'success');
        loadRooms();
    } catch (err) {
        showMessage('message', err.message);
    }
}

document.getElementById('roomForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const data = {
        name: document.getElementById('roomName').value.trim(),
        location: document.getElementById('roomLocation').value.trim(),
        openTime: document.getElementById('roomOpenTime').value,
        closeTime: document.getElementById('roomCloseTime').value,
        status: document.getElementById('roomStatus').value
    };
    try {
        if (editingRoomId) {
            data.id = editingRoomId;
            await apiRequest('/api/admin/rooms/update', { method: 'POST', body: data });
        } else {
            await apiRequest('/api/admin/rooms/add', { method: 'POST', body: data });
        }
        closeRoomModal();
        showMessage('message', '保存成功', 'success');
        loadRooms();
    } catch (err) {
        showMessage('message', err.message);
    }
});

// ========== 座位管理 ==========
async function loadRoomSelect() {
    const select = document.getElementById('seatRoomSelect');
    try {
        allRooms = await apiRequest('/api/admin/rooms');
        select.innerHTML = allRooms.map(r =>
            `<option value="${r.id}">${r.name}</option>`
        ).join('');
        if (allRooms.length) loadSeats();
    } catch (err) {
        select.innerHTML = '<option>加载失败</option>';
    }
}

async function loadSeats() {
    const roomId = document.getElementById('seatRoomSelect').value;
    const tbody = document.getElementById('seatTable');
    if (!roomId) return;
    try {
        const seats = await apiRequest(`/api/admin/seats?roomId=${roomId}`);
        if (!seats.length) {
            tbody.innerHTML = '<tr><td colspan="4" class="empty">暂无座位</td></tr>';
            return;
        }
        tbody.innerHTML = seats.map(s => `
            <tr>
                <td>${s.id}</td><td>${s.seatNo}</td><td>${statusBadge(s.status)}</td>
                <td>
                    <button class="btn btn-primary btn-sm" onclick="editSeat(${s.id}, '${s.seatNo}', '${s.status}')">编辑</button>
                    <button class="btn btn-danger btn-sm" onclick="deleteSeat(${s.id})">删除</button>
                </td>
            </tr>
        `).join('');
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="4">加载失败：${err.message}</td></tr>`;
    }
}

function showSeatModal(seat) {
    editingSeatId = seat ? seat.id : null;
    document.getElementById('seatModalTitle').textContent = seat ? '编辑座位' : '新增座位';
    document.getElementById('seatId').value = seat ? seat.id : '';
    document.getElementById('seatNo').value = seat ? seat.seatNo : '';
    document.getElementById('seatStatus').value = seat ? seat.status : 'NORMAL';
    document.getElementById('seatModal').classList.add('show');
}

function closeSeatModal() {
    document.getElementById('seatModal').classList.remove('show');
}

function editSeat(id, seatNo, status) {
    showSeatModal({ id, seatNo, status });
}

async function deleteSeat(id) {
    if (!confirm('确定删除该座位？')) return;
    try {
        await apiRequest('/api/admin/seats/delete', { method: 'POST', body: { id } });
        showMessage('message', '删除成功', 'success');
        loadSeats();
    } catch (err) {
        showMessage('message', err.message);
    }
}

document.getElementById('seatForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const roomId = parseInt(document.getElementById('seatRoomSelect').value);
    const data = {
        seatNo: document.getElementById('seatNo').value.trim(),
        status: document.getElementById('seatStatus').value
    };
    try {
        if (editingSeatId) {
            data.id = editingSeatId;
            await apiRequest('/api/admin/seats/update', { method: 'POST', body: data });
        } else {
            data.roomId = roomId;
            await apiRequest('/api/admin/seats/add', { method: 'POST', body: data });
        }
        closeSeatModal();
        showMessage('message', '保存成功', 'success');
        loadSeats();
    } catch (err) {
        showMessage('message', err.message);
    }
});

// ========== 预约管理 ==========
async function loadReservations() {
    const tbody = document.getElementById('reservationTable');
    try {
        const list = await apiRequest('/api/admin/reservations');
        if (!list.length) {
            tbody.innerHTML = '<tr><td colspan="8" class="empty">暂无预约</td></tr>';
            return;
        }
        tbody.innerHTML = list.map(r => `
            <tr>
                <td>${r.id}</td><td>${r.userName}</td><td>${r.roomName}</td>
                <td>${r.seatNo}</td><td>${r.reserveDate}</td>
                <td>${r.startTime}-${r.endTime}</td>
                <td>${statusBadge(r.status)}</td>
                <td>
                    ${r.status === 'RESERVED'
                        ? `<button class="btn btn-danger btn-sm" onclick="adminCancel(${r.id})">强制取消</button>`
                        : '-'}
                </td>
            </tr>
        `).join('');
    } catch (err) {
        tbody.innerHTML = `<tr><td colspan="8">加载失败：${err.message}</td></tr>`;
    }
}

async function adminCancel(id) {
    if (!confirm('确定强制取消该预约？')) return;
    try {
        await apiRequest(`/api/admin/reservations/${id}/cancel`, { method: 'POST', body: {} });
        showMessage('message', '取消成功', 'success');
        loadReservations();
    } catch (err) {
        showMessage('message', err.message);
    }
}

// ========== 统计看板 ==========
async function loadStatistics() {
    try {
        const stats = await apiRequest('/api/admin/statistics');
        document.getElementById('statsCards').innerHTML = `
            <div class="stat-card"><div class="value">${stats.roomCount}</div><div class="label">自习室总数</div></div>
            <div class="stat-card"><div class="value">${stats.seatCount}</div><div class="label">座位总数</div></div>
            <div class="stat-card"><div class="value">${stats.todayReservations}</div><div class="label">今日预约数</div></div>
            <div class="stat-card"><div class="value">${stats.activeReservations}</div><div class="label">有效预约数</div></div>
        `;

        const counts = stats.roomReservationCounts;
        let tableHtml = '<table><thead><tr><th>自习室</th><th>预约次数</th></tr></thead><tbody>';
        for (const [name, count] of Object.entries(counts)) {
            tableHtml += `<tr><td>${name}</td><td>${count}</td></tr>`;
        }
        tableHtml += '</tbody></table>';
        document.getElementById('roomStatsTable').innerHTML = tableHtml;
    } catch (err) {
        showMessage('message', err.message);
    }
}

// ========== AI 预测 ==========
function initPredictDate() {
    const input = document.getElementById('predictDate');
    input.min = formatDate(new Date());
    input.value = getTomorrow();
}

async function runPredict() {
    const date = document.getElementById('predictDate').value;
    const startTime = document.getElementById('predictStart').value;
    const endTime = document.getElementById('predictEnd').value;
    const container = document.getElementById('predictResults');

    if (!date || !startTime || !endTime) {
        showMessage('message', '请填写完整的预测参数');
        return;
    }

    container.innerHTML = '<div class="empty">预测中，请稍候...</div>';

    try {
        const results = await apiRequest('/api/admin/ai-predict', {
            method: 'POST',
            body: { date, startTime, endTime }
        });

        container.innerHTML = results.map(r => {
            const crowdClass = r.crowdLevel === '拥挤' ? 'crowd-high'
                : r.crowdLevel === '适中' ? 'crowd-mid' : 'crowd-low';
            return `
                <div class="predict-card">
                    <div class="room-name">${r.roomName}</div>
                    <div>总座位：${r.totalSeats} | 预测预约：${r.predictCount} | 占用率：${r.predictRate}%</div>
                    <div class="crowd ${crowdClass}">${r.crowdLevel}</div>
                    <div class="suggestion">${r.suggestion}</div>
                </div>
            `;
        }).join('');
    } catch (err) {
        container.innerHTML = `<div class="empty">预测失败：${err.message}</div>`;
    }
}

// 初始化
loadRooms();
