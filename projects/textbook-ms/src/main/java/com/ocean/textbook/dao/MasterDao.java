package com.ocean.textbook.dao;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * 基础数据访问：出版社、教材类型、院系、班级
 */
@Repository
public class MasterDao extends BaseDao {

    // ---------------- 出版社 ----------------
    public List<Map<String, Object>> publishers(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return query("""
                    SELECT p.*, (SELECT COUNT(*) FROM t_textbook b WHERE b.pub_id = p.pub_id) AS book_count
                      FROM t_publisher p ORDER BY p.pub_id
                    """);
        }
        return query("""
                SELECT p.*, (SELECT COUNT(*) FROM t_textbook b WHERE b.pub_id = p.pub_id) AS book_count
                  FROM t_publisher p
                 WHERE p.pub_name LIKE ? OR p.linkman LIKE ?
                 ORDER BY p.pub_id
                """, like(keyword), like(keyword));
    }

    public Map<String, Object> publisher(int id) {
        return queryOne("SELECT * FROM t_publisher WHERE pub_id = ?", id);
    }

    public int insertPublisher(String name, String address, String linkman, String phone, String postcode) {
        return update("INSERT INTO t_publisher(pub_name, address, linkman, phone, postcode) VALUES (?, ?, ?, ?, ?)",
                name, address, linkman, phone, postcode);
    }

    public int updatePublisher(int id, String name, String address, String linkman, String phone, String postcode) {
        return update("""
                UPDATE t_publisher SET pub_name = ?, address = ?, linkman = ?, phone = ?, postcode = ?
                 WHERE pub_id = ?
                """, name, address, linkman, phone, postcode, id);
    }

    public int deletePublisher(int id) {
        return update("DELETE FROM t_publisher WHERE pub_id = ?", id);
    }

    // ---------------- 教材类型 ----------------
    public List<Map<String, Object>> bookTypes() {
        return query("""
                SELECT t.*, (SELECT COUNT(*) FROM t_textbook b WHERE b.type_id = t.type_id) AS book_count
                  FROM t_booktype t ORDER BY t.type_id
                """);
    }

    public int insertBookType(String name, String remark) {
        return update("INSERT INTO t_booktype(type_name, remark) VALUES (?, ?)", name, remark);
    }

    public int updateBookType(int id, String name, String remark) {
        return update("UPDATE t_booktype SET type_name = ?, remark = ? WHERE type_id = ?", name, remark, id);
    }

    public int deleteBookType(int id) {
        return update("DELETE FROM t_booktype WHERE type_id = ?", id);
    }

    // ---------------- 院系 ----------------
    public List<Map<String, Object>> depts() {
        return query("""
                SELECT d.*, (SELECT COUNT(*) FROM t_class c WHERE c.dept_id = d.dept_id) AS class_count
                  FROM t_dept d ORDER BY d.dept_id
                """);
    }

    // ---------------- 班级 ----------------
    public List<Map<String, Object>> classes(String keyword) {
        String sql = """
                SELECT c.*, d.dept_name
                  FROM t_class c JOIN t_dept d ON c.dept_id = d.dept_id
                """;
        if (keyword == null || keyword.isBlank()) {
            return query(sql + " ORDER BY c.class_id");
        }
        return query(sql + " WHERE c.class_name LIKE ? OR d.dept_name LIKE ? ORDER BY c.class_id",
                like(keyword), like(keyword));
    }

    public Map<String, Object> classById(int id) {
        return queryOne("""
                SELECT c.*, d.dept_name FROM t_class c JOIN t_dept d ON c.dept_id = d.dept_id
                 WHERE c.class_id = ?
                """, id);
    }

    public int updateClass(int id, int stuCount, String linkman, String phone) {
        return update("UPDATE t_class SET stu_count = ?, linkman = ?, phone = ? WHERE class_id = ?",
                stuCount, linkman, phone, id);
    }
}
