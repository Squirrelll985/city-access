package com.classlibrary.dao;

import com.classlibrary.model.Student;
import com.classlibrary.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生数据访问层
 */
public class StudentDao {

    /**
     * 查询所有学生
     */
    public List<Student> findAll() throws SQLException {
        String sql = "SELECT id, student_code, name, gender, class_name, phone, created_at " +
                "FROM students ORDER BY id";
        return queryList(sql);
    }

    /**
     * 按关键字查询学生
     */
    public List<Student> search(String keyword) throws SQLException {
        String sql = "SELECT id, student_code, name, gender, class_name, phone, created_at " +
                "FROM students WHERE student_code LIKE ? OR name LIKE ? OR class_name LIKE ? ORDER BY id";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            String pattern = "%" + keyword + "%";
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            rs = ps.executeQuery();
            return mapResultSet(rs);
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 根据 ID 查询学生
     */
    public Student findById(int id) throws SQLException {
        String sql = "SELECT id, student_code, name, gender, class_name, phone, created_at " +
                "FROM students WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
            return null;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 添加学生
     */
    public int insert(Student student) throws SQLException {
        String sql = "INSERT INTO students (student_code, name, gender, class_name, phone) " +
                "VALUES (?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, student.getStudentCode());
            ps.setString(2, student.getName());
            ps.setString(3, student.getGender());
            ps.setString(4, student.getClassName());
            ps.setString(5, student.getPhone());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 修改学生
     */
    public boolean update(Student student) throws SQLException {
        String sql = "UPDATE students SET student_code=?, name=?, gender=?, class_name=?, phone=? WHERE id=?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, student.getStudentCode());
            ps.setString(2, student.getName());
            ps.setString(3, student.getGender());
            ps.setString(4, student.getClassName());
            ps.setString(5, student.getPhone());
            ps.setInt(6, student.getId());
            return ps.executeUpdate() > 0;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 删除学生
     */
    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM students WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 统计某学生未归还的借阅记录数量
     */
    public int countUnreturnedByStudentId(int studentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM borrow_records WHERE student_id = ? AND status IN ('借阅中', '已超期')";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, studentId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    private List<Student> queryList(String sql) throws SQLException {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            return mapResultSet(rs);
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    private List<Student> mapResultSet(ResultSet rs) throws SQLException {
        List<Student> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRow(rs));
        }
        return list;
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        Student student = new Student();
        student.setId(rs.getInt("id"));
        student.setStudentCode(rs.getString("student_code"));
        student.setName(rs.getString("name"));
        student.setGender(rs.getString("gender"));
        student.setClassName(rs.getString("class_name"));
        student.setPhone(rs.getString("phone"));
        if (rs.getTimestamp("created_at") != null) {
            student.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        }
        return student;
    }
}
