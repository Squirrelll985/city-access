const user = requireLogin('STUDENT');
const params = new URLSearchParams(window.location.search);
const roomId = params.get('roomId');
const roomName = decodeURIComponent(params.get('roomName') || '自习室');
let selectedSeatId = null;

if (user) {
    document.getElementById('userInfo').textContent = `${user.name}（${user.username}）`;
}
document.getElementById('pageTitle').textContent = `选座预约 - ${roomName}`;

// 设置默认日期为明天
const dateInput = document.getElementById('reserveDate');
dateInput.min = formatDate(new Date());
dateInput.value = getTomorrow();

async function loadSeats() {
    const date = document.getElementById('reserveDate').value;
    const startTime = document.getElementById('startTime').value;
    const endTime = document.getElementById('endTime').value;

    if (!date || !startTime || !endTime) {
        showMessage('message', '请填写完整的日期和时间');
        return;
    }

    selectedSeatId = null;
    document.getElementById('submitBtn').disabled = true;

    const grid = document.getElementById('seatGrid');
    grid.innerHTML = '<div class="empty">加载中...</div>';

    try {
        const seats = await apiRequest(
            `/api/rooms/${roomId}/seats?date=${date}&startTime=${startTime}&endTime=${endTime}`
        );

        if (!seats || seats.length === 0) {
            grid.innerHTML = '<div class="empty">该自习室暂无座位</div>';
            return;
        }

        grid.innerHTML = seats.map(seat => {
            let cls = 'seat-free';
            let clickable = true;
            if (seat.reserveStatus === 'RESERVED') {
                cls = 'seat-reserved';
                clickable = false;
            } else if (seat.reserveStatus === 'REPAIR') {
                cls = 'seat-repair';
                clickable = false;
            }
            return `<button class="seat-btn ${cls}" data-id="${seat.id}"
                ${clickable ? `onclick="selectSeat(${seat.id}, this)"` : 'disabled'}
                >${seat.seatNo}</button>`;
        }).join('');
    } catch (err) {
        grid.innerHTML = `<div class="empty">加载失败：${err.message}</div>`;
    }
}

function selectSeat(seatId, el) {
    document.querySelectorAll('.seat-btn.seat-free').forEach(btn => btn.classList.remove('seat-selected'));
    el.classList.add('seat-selected');
    selectedSeatId = seatId;
    document.getElementById('submitBtn').disabled = false;
}

async function submitReservation() {
    if (!selectedSeatId) {
        showMessage('message', '请先选择一个座位');
        return;
    }

    const reserveDate = document.getElementById('reserveDate').value;
    const startTime = document.getElementById('startTime').value;
    const endTime = document.getElementById('endTime').value;

    try {
        await apiRequest('/api/reservations', {
            method: 'POST',
            body: {
                userId: user.id,
                roomId: parseInt(roomId),
                seatId: selectedSeatId,
                reserveDate,
                startTime,
                endTime
            }
        });
        showMessage('message', '预约成功！', 'success');
        selectedSeatId = null;
        document.getElementById('submitBtn').disabled = true;
        loadSeats();
    } catch (err) {
        showMessage('message', err.message);
    }
}

// 页面加载后自动查询座位
loadSeats();
