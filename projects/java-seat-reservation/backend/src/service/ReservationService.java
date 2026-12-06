package service;

import dao.ReservationDao;
import dao.SeatDao;
import dao.StudyRoomDao;
import model.Reservation;
import model.Seat;
import model.StudyRoom;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 预约服务层
 * 实现预约业务规则校验
 */
public class ReservationService {

    private final ReservationDao reservationDao = new ReservationDao();
    private final SeatDao seatDao = new SeatDao();
    private final StudyRoomDao roomDao = new StudyRoomDao();

    /** 创建预约 */
    public void createReservation(int userId, int roomId, int seatId, String date, String startTime, String endTime) throws SQLException {
        validateTime(date, startTime, endTime);

        StudyRoom room = roomDao.findById(roomId);
        if (room == null) throw new RuntimeException("自习室不存在");
        if ("CLOSED".equals(room.getStatus())) throw new RuntimeException("该自习室已关闭，无法预约");

        Seat seat = seatDao.findById(seatId);
        if (seat == null) throw new RuntimeException("座位不存在");
        if (seat.getRoomId() != roomId) throw new RuntimeException("座位不属于该自习室");
        if ("REPAIR".equals(seat.getStatus())) throw new RuntimeException("该座位正在维修，无法预约");

        String start = startTime.length() == 5 ? startTime + ":00" : startTime;
        String end = endTime.length() == 5 ? endTime + ":00" : endTime;

        if (reservationDao.hasSeatConflict(seatId, date, start, end)) {
            throw new RuntimeException("该时间段座位已被预约");
        }
        if (reservationDao.hasUserConflict(userId, date, start, end)) {
            throw new RuntimeException("您在该时间段已有其他预约");
        }

        Reservation res = new Reservation();
        res.setUserId(userId);
        res.setRoomId(roomId);
        res.setSeatId(seatId);
        res.setReserveDate(date);
        res.setStartTime(startTime);
        res.setEndTime(endTime);

        if (!reservationDao.insert(res)) throw new RuntimeException("预约失败");
    }

    /** 学生取消预约 */
    public void cancelReservation(int id, int userId) throws SQLException {
        Reservation res = reservationDao.findById(id);
        if (res == null) throw new RuntimeException("预约不存在");
        if (res.getUserId() != userId) throw new RuntimeException("无权取消此预约");
        if (!"RESERVED".equals(res.getStatus())) throw new RuntimeException("只能取消已预约状态的记录");

        if (!isNotStarted(res)) {
            throw new RuntimeException("只能取消未开始的预约");
        }

        if (!reservationDao.cancel(id)) throw new RuntimeException("取消失败");
    }

    /** 管理员强制取消预约 */
    public void adminCancelReservation(int id) throws SQLException {
        Reservation res = reservationDao.findById(id);
        if (res == null) throw new RuntimeException("预约不存在");
        if (!"RESERVED".equals(res.getStatus())) throw new RuntimeException("只能取消已预约状态的记录");
        if (!reservationDao.cancel(id)) throw new RuntimeException("取消失败");
    }

    /** 查询用户预约列表 */
    public List<Map<String, Object>> listByUser(int userId) throws SQLException {
        List<Reservation> list = reservationDao.findByUserId(userId);
        return toMapList(list);
    }

    /** 查询所有预约（管理员） */
    public List<Map<String, Object>> listAll() throws SQLException {
        return toMapList(reservationDao.findAll());
    }

    /** 校验时间规则 */
    private void validateTime(String date, String startTime, String endTime) {
        LocalDate reserveDate = LocalDate.parse(date);
        LocalDate today = LocalDate.now();
        if (reserveDate.isBefore(today)) {
            throw new RuntimeException("不能预约过去的日期");
        }

        LocalTime start = LocalTime.parse(startTime, DateTimeFormatter.ofPattern("HH:mm"));
        LocalTime end = LocalTime.parse(endTime, DateTimeFormatter.ofPattern("HH:mm"));
        if (!end.isAfter(start)) {
            throw new RuntimeException("结束时间必须晚于开始时间");
        }

        if (reserveDate.isEqual(today)) {
            LocalTime now = LocalTime.now();
            if (start.isBefore(now)) {
                throw new RuntimeException("不能预约过去的时间");
            }
        }
    }

    /** 判断预约是否未开始 */
    private boolean isNotStarted(Reservation res) {
        LocalDate date = LocalDate.parse(res.getReserveDate());
        LocalTime start = LocalTime.parse(res.getStartTime(), DateTimeFormatter.ofPattern("HH:mm"));
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        return date.isAfter(today) || (date.isEqual(today) && start.isAfter(now));
    }

    private List<Map<String, Object>> toMapList(List<Reservation> list) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Reservation r : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("userId", r.getUserId());
            m.put("userName", r.getUserName());
            m.put("roomId", r.getRoomId());
            m.put("roomName", r.getRoomName());
            m.put("seatId", r.getSeatId());
            m.put("seatNo", r.getSeatNo());
            m.put("reserveDate", r.getReserveDate());
            m.put("startTime", r.getStartTime());
            m.put("endTime", r.getEndTime());
            m.put("status", r.getStatus());
            m.put("canCancel", "RESERVED".equals(r.getStatus()) && isNotStarted(r));
            result.add(m);
        }
        return result;
    }
}
