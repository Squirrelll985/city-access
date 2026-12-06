package service;

import dao.ReservationDao;
import dao.SeatDao;
import dao.StudyRoomDao;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * 统计服务层
 */
public class StatisticsService {

    private final StudyRoomDao roomDao = new StudyRoomDao();
    private final SeatDao seatDao = new SeatDao();
    private final ReservationDao reservationDao = new ReservationDao();

    /** 获取统计数据 */
    public Map<String, Object> getStatistics() throws SQLException {
        Map<String, Object> stats = new HashMap<>();
        stats.put("roomCount", roomDao.count());
        stats.put("seatCount", seatDao.count());
        stats.put("todayReservations", reservationDao.countToday());
        stats.put("activeReservations", reservationDao.countActive());
        stats.put("roomReservationCounts", reservationDao.countByRoom());
        return stats;
    }
}
