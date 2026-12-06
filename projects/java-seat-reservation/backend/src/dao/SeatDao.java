package dao;

import model.Seat;
import util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 座位数据访问层
 */
public class SeatDao {

    /** 根据自习室 ID 查询座位 */
    public List<Seat> findByRoomId(int roomId) throws SQLException {
        String sql = "SELECT * FROM seats WHERE room_id = ? ORDER BY seat_no";
        List<Seat> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        }
        return list;
    }

    /** 根据 ID 查询座位 */
    public Seat findById(int id) throws SQLException {
        String sql = "SELECT * FROM seats WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        }
        return null;
    }

    /** 新增座位 */
    public boolean insert(Seat seat) throws SQLException {
        String sql = "INSERT INTO seats (room_id, seat_no, status) VALUES (?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, seat.getRoomId());
            ps.setString(2, seat.getSeatNo());
            ps.setString(3, seat.getStatus());
            return ps.executeUpdate() > 0;
        }
    }

    /** 更新座位 */
    public boolean update(Seat seat) throws SQLException {
        String sql = "UPDATE seats SET seat_no=?, status=? WHERE id=?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, seat.getSeatNo());
            ps.setString(2, seat.getStatus());
            ps.setInt(3, seat.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /** 删除座位 */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM seats WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** 统计座位总数 */
    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM seats";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }

    /** 统计某自习室正常座位数 */
    public int countNormalByRoom(int roomId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM seats WHERE room_id = ? AND status = 'NORMAL'";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    private Seat mapRow(ResultSet rs) throws SQLException {
        Seat seat = new Seat();
        seat.setId(rs.getInt("id"));
        seat.setRoomId(rs.getInt("room_id"));
        seat.setSeatNo(rs.getString("seat_no"));
        seat.setStatus(rs.getString("status"));
        seat.setCreateTime(rs.getString("create_time"));
        return seat;
    }
}
