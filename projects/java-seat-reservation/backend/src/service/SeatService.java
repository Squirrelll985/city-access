package service;

import dao.ReservationDao;
import dao.SeatDao;
import dao.StudyRoomDao;
import model.Seat;
import model.StudyRoom;

import java.sql.SQLException;
import java.util.*;

/**
 * 座位服务层
 */
public class SeatService {

    private final SeatDao seatDao = new SeatDao();
    private final ReservationDao reservationDao = new ReservationDao();
    private final StudyRoomDao roomDao = new StudyRoomDao();

    /** 查询座位（含动态预约状态） */
    public List<Map<String, Object>> listSeatsWithStatus(int roomId, String date, String startTime, String endTime) throws SQLException {
        StudyRoom room = roomDao.findById(roomId);
        if (room == null) throw new RuntimeException("自习室不存在");

        List<Seat> seats = seatDao.findByRoomId(roomId);
        List<Integer> reservedIds = new ArrayList<>();
        if (date != null && startTime != null && endTime != null) {
            reservedIds = reservationDao.findReservedSeatIds(roomId, date, startTime + ":00", endTime + ":00");
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (Seat seat : seats) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", seat.getId());
            m.put("roomId", seat.getRoomId());
            m.put("seatNo", seat.getSeatNo());
            m.put("status", seat.getStatus());

            String reserveStatus;
            if ("REPAIR".equals(seat.getStatus())) {
                reserveStatus = "REPAIR";
            } else if (reservedIds.contains(seat.getId())) {
                reserveStatus = "RESERVED";
            } else {
                reserveStatus = "FREE";
            }
            m.put("reserveStatus", reserveStatus);
            list.add(m);
        }
        return list;
    }

    /** 管理员查询座位列表 */
    public List<Map<String, Object>> listSeats(int roomId) throws SQLException {
        List<Seat> seats = seatDao.findByRoomId(roomId);
        List<Map<String, Object>> list = new ArrayList<>();
        for (Seat seat : seats) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", seat.getId());
            m.put("roomId", seat.getRoomId());
            m.put("seatNo", seat.getSeatNo());
            m.put("status", seat.getStatus());
            list.add(m);
        }
        return list;
    }

    /** 新增座位 */
    public void addSeat(int roomId, String seatNo, String status) throws SQLException {
        Seat seat = new Seat();
        seat.setRoomId(roomId);
        seat.setSeatNo(seatNo);
        seat.setStatus(status != null ? status : "NORMAL");
        try {
            if (!seatDao.insert(seat)) throw new RuntimeException("新增座位失败");
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("Duplicate")) {
                throw new RuntimeException("座位号已存在");
            }
            throw e;
        }
    }

    /** 更新座位 */
    public void updateSeat(int id, String seatNo, String status) throws SQLException {
        Seat seat = new Seat();
        seat.setId(id);
        seat.setSeatNo(seatNo);
        seat.setStatus(status);
        if (!seatDao.update(seat)) throw new RuntimeException("更新座位失败");
    }

    /** 删除座位 */
    public void deleteSeat(int id) throws SQLException {
        if (!seatDao.delete(id)) throw new RuntimeException("删除座位失败");
    }
}
