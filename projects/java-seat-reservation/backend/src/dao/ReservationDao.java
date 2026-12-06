package dao;

import model.Reservation;
import util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 预约数据访问层
 */
public class ReservationDao {

    /** 创建预约 */
    public boolean insert(Reservation res) throws SQLException {
        String sql = "INSERT INTO reservations (user_id, room_id, seat_id, reserve_date, start_time, end_time, status) VALUES (?, ?, ?, ?, ?, ?, 'RESERVED')";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, res.getUserId());
            ps.setInt(2, res.getRoomId());
            ps.setInt(3, res.getSeatId());
            ps.setString(4, res.getReserveDate());
            ps.setString(5, res.getStartTime());
            ps.setString(6, res.getEndTime());
            return ps.executeUpdate() > 0;
        }
    }

    /** 取消预约 */
    public boolean cancel(int id) throws SQLException {
        String sql = "UPDATE reservations SET status = 'CANCELLED' WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** 根据 ID 查询预约 */
    public Reservation findById(int id) throws SQLException {
        String sql = "SELECT r.*, u.name AS user_name, sr.name AS room_name, s.seat_no " +
                "FROM reservations r " +
                "JOIN users u ON r.user_id = u.id " +
                "JOIN study_rooms sr ON r.room_id = sr.id " +
                "JOIN seats s ON r.seat_id = s.id " +
                "WHERE r.id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    /** 查询用户预约列表 */
    public List<Reservation> findByUserId(int userId) throws SQLException {
        String sql = "SELECT r.*, u.name AS user_name, sr.name AS room_name, s.seat_no " +
                "FROM reservations r " +
                "JOIN users u ON r.user_id = u.id " +
                "JOIN study_rooms sr ON r.room_id = sr.id " +
                "JOIN seats s ON r.seat_id = s.id " +
                "WHERE r.user_id = ? ORDER BY r.reserve_date DESC, r.start_time DESC";
        return queryList(sql, userId);
    }

    /** 查询所有预约（管理员） */
    public List<Reservation> findAll() throws SQLException {
        String sql = "SELECT r.*, u.name AS user_name, sr.name AS room_name, s.seat_no " +
                "FROM reservations r " +
                "JOIN users u ON r.user_id = u.id " +
                "JOIN study_rooms sr ON r.room_id = sr.id " +
                "JOIN seats s ON r.seat_id = s.id " +
                "ORDER BY r.reserve_date DESC, r.start_time DESC";
        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    /** 检查座位在指定时间段是否有冲突预约 */
    public boolean hasSeatConflict(int seatId, String date, String startTime, String endTime) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE seat_id = ? AND reserve_date = ? " +
                "AND status = 'RESERVED' AND start_time < ? AND end_time > ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, seatId);
            ps.setString(2, date);
            ps.setString(3, endTime);
            ps.setString(4, startTime);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        }
        return false;
    }

    /** 检查用户在同一时间段是否有冲突预约 */
    public boolean hasUserConflict(int userId, String date, String startTime, String endTime) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE user_id = ? AND reserve_date = ? " +
                "AND status = 'RESERVED' AND start_time < ? AND end_time > ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, date);
            ps.setString(3, endTime);
            ps.setString(4, startTime);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        }
        return false;
    }

    /** 查询某自习室某日期某时段已预约的座位 ID 列表 */
    public List<Integer> findReservedSeatIds(int roomId, String date, String startTime, String endTime) throws SQLException {
        String sql = "SELECT seat_id FROM reservations WHERE room_id = ? AND reserve_date = ? " +
                "AND status = 'RESERVED' AND start_time < ? AND end_time > ?";
        List<Integer> ids = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setString(2, date);
            ps.setString(3, endTime);
            ps.setString(4, startTime);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt("seat_id"));
            }
        }
        return ids;
    }

    /** 统计今日预约数 */
    public int countToday() throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE reserve_date = CURDATE() AND status = 'RESERVED'";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }

    /** 统计当前有效预约数 */
    public int countActive() throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE status = 'RESERVED'";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }

    /** 各自习室预约次数统计 */
    public Map<String, Integer> countByRoom() throws SQLException {
        String sql = "SELECT sr.name, COUNT(r.id) AS cnt FROM study_rooms sr " +
                "LEFT JOIN reservations r ON sr.id = r.room_id AND r.status != 'CANCELLED' " +
                "GROUP BY sr.id, sr.name ORDER BY sr.id";
        Map<String, Integer> map = new LinkedHashMap<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) map.put(rs.getString("name"), rs.getInt("cnt"));
        }
        return map;
    }

    /** 查询历史相似时段预约数（用于 AI 预测） */
    public int countSimilarTimeSlot(int roomId, String startTime, String endTime) throws SQLException {
        String sql = "SELECT COUNT(*) FROM reservations WHERE room_id = ? AND status != 'CANCELLED' " +
                "AND start_time < ? AND end_time > ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setString(2, endTime);
            ps.setString(3, startTime);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    private List<Reservation> queryList(String sql, int userId) throws SQLException {
        List<Reservation> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Reservation mapRow(ResultSet rs) throws SQLException {
        Reservation res = new Reservation();
        res.setId(rs.getInt("id"));
        res.setUserId(rs.getInt("user_id"));
        res.setRoomId(rs.getInt("room_id"));
        res.setSeatId(rs.getInt("seat_id"));
        res.setReserveDate(rs.getString("reserve_date"));
        res.setStartTime(formatTime(rs.getString("start_time")));
        res.setEndTime(formatTime(rs.getString("end_time")));
        res.setStatus(rs.getString("status"));
        res.setCreateTime(rs.getString("create_time"));
        res.setUserName(rs.getString("user_name"));
        res.setRoomName(rs.getString("room_name"));
        res.setSeatNo(rs.getString("seat_no"));
        return res;
    }

    private String formatTime(String time) {
        if (time == null) return "";
        return time.length() >= 5 ? time.substring(0, 5) : time;
    }
}
