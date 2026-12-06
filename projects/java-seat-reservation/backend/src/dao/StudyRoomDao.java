package dao;

import model.StudyRoom;
import util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 自习室数据访问层
 */
public class StudyRoomDao {

    /** 查询所有开放的自习室（学生端） */
    public List<StudyRoom> findAllOpen() throws SQLException {
        String sql = "SELECT sr.*, " +
                "(SELECT COUNT(*) FROM seats s WHERE s.room_id = sr.id) AS total_seats, " +
                "(SELECT COUNT(*) FROM seats s WHERE s.room_id = sr.id AND s.status = 'NORMAL') AS free_seats " +
                "FROM study_rooms sr WHERE sr.status = 'OPEN' ORDER BY sr.id";
        return queryList(sql);
    }

    /** 查询所有自习室（管理员端） */
    public List<StudyRoom> findAll() throws SQLException {
        String sql = "SELECT sr.*, " +
                "(SELECT COUNT(*) FROM seats s WHERE s.room_id = sr.id) AS total_seats, " +
                "(SELECT COUNT(*) FROM seats s WHERE s.room_id = sr.id AND s.status = 'NORMAL') AS free_seats " +
                "FROM study_rooms sr ORDER BY sr.id";
        return queryList(sql);
    }

    /** 根据 ID 查询自习室 */
    public StudyRoom findById(int id) throws SQLException {
        String sql = "SELECT sr.*, " +
                "(SELECT COUNT(*) FROM seats s WHERE s.room_id = sr.id) AS total_seats, " +
                "(SELECT COUNT(*) FROM seats s WHERE s.room_id = sr.id AND s.status = 'NORMAL') AS free_seats " +
                "FROM study_rooms sr WHERE sr.id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    /** 新增自习室 */
    public boolean insert(StudyRoom room) throws SQLException {
        String sql = "INSERT INTO study_rooms (name, location, open_time, close_time, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, room.getName());
            ps.setString(2, room.getLocation());
            ps.setString(3, room.getOpenTime());
            ps.setString(4, room.getCloseTime());
            ps.setString(5, room.getStatus());
            return ps.executeUpdate() > 0;
        }
    }

    /** 更新自习室 */
    public boolean update(StudyRoom room) throws SQLException {
        String sql = "UPDATE study_rooms SET name=?, location=?, open_time=?, close_time=?, status=? WHERE id=?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, room.getName());
            ps.setString(2, room.getLocation());
            ps.setString(3, room.getOpenTime());
            ps.setString(4, room.getCloseTime());
            ps.setString(5, room.getStatus());
            ps.setInt(6, room.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /** 删除自习室 */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM study_rooms WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** 统计自习室总数 */
    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM study_rooms";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }

    private List<StudyRoom> queryList(String sql) throws SQLException {
        List<StudyRoom> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
        }
        return list;
    }

    private StudyRoom mapRow(ResultSet rs) throws SQLException {
        StudyRoom room = new StudyRoom();
        room.setId(rs.getInt("id"));
        room.setName(rs.getString("name"));
        room.setLocation(rs.getString("location"));
        room.setOpenTime(formatTime(rs.getString("open_time")));
        room.setCloseTime(formatTime(rs.getString("close_time")));
        room.setStatus(rs.getString("status"));
        room.setCreateTime(rs.getString("create_time"));
        room.setTotalSeats(rs.getInt("total_seats"));
        room.setFreeSeats(rs.getInt("free_seats"));
        return room;
    }

    private String formatTime(String time) {
        if (time == null) return "";
        return time.length() >= 5 ? time.substring(0, 5) : time;
    }
}
