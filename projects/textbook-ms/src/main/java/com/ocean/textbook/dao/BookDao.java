package com.ocean.textbook.dao;

import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 教材数据访问
 */
@Repository
public class BookDao extends BaseDao {

    /** 按关键字、类型、出版社组合查询教材 */
    public List<Map<String, Object>> search(String keyword, Integer typeId, Integer pubId, String orderBy) {
        StringBuilder sql = new StringBuilder("""
                SELECT b.book_id, b.isbn, b.book_name, b.author, b.edition, b.price,
                       b.stock_qty, b.min_qty, b.pub_date, b.status, b.remark,
                       p.pub_name, t.type_name,
                       CASE WHEN b.stock_qty = 0 THEN '缺货'
                            WHEN b.stock_qty < b.min_qty THEN '偏低'
                            ELSE '正常' END AS stock_state
                  FROM t_textbook b
                  JOIN t_publisher p ON b.pub_id = p.pub_id
                  JOIN t_booktype t ON b.type_id = t.type_id
                 WHERE 1 = 1
                """);
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (b.book_name LIKE ? OR b.isbn LIKE ? OR b.author LIKE ?)");
            args.add(like(keyword));
            args.add(like(keyword));
            args.add(like(keyword));
        }
        if (typeId != null) {
            sql.append(" AND b.type_id = ?");
            args.add(typeId);
        }
        if (pubId != null) {
            sql.append(" AND b.pub_id = ?");
            args.add(pubId);
        }
        sql.append(orderSql(orderBy));
        return query(sql.toString(), args.toArray());
    }

    private String orderSql(String orderBy) {
        if (orderBy == null) {
            return " ORDER BY b.book_id";
        }
        return switch (orderBy) {
            case "stockAsc" -> " ORDER BY b.stock_qty, b.book_id";
            case "stockDesc" -> " ORDER BY b.stock_qty DESC, b.book_id";
            case "priceAsc" -> " ORDER BY b.price, b.book_id";
            case "priceDesc" -> " ORDER BY b.price DESC, b.book_id";
            case "nameAsc" -> " ORDER BY CONVERT(b.book_name USING gbk)";
            default -> " ORDER BY b.book_id";
        };
    }

    public Map<String, Object> findById(int bookId) {
        return queryOne("""
                SELECT b.*, p.pub_name, t.type_name
                  FROM t_textbook b
                  JOIN t_publisher p ON b.pub_id = p.pub_id
                  JOIN t_booktype t ON b.type_id = t.type_id
                 WHERE b.book_id = ?
                """, bookId);
    }

    public int insert(String isbn, String bookName, String author, int pubId, int typeId,
                      String edition, double price, int minQty, String pubDate, String remark) {
        return update("""
                INSERT INTO t_textbook(isbn, book_name, author, pub_id, type_id, edition,
                                       price, stock_qty, min_qty, pub_date, status, remark)
                VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?, ?, 1, ?)
                """, isbn, bookName, author, pubId, typeId, edition, price, minQty, pubDate, remark);
    }

    public int updateBook(int bookId, String isbn, String bookName, String author, int pubId, int typeId,
                          String edition, double price, int minQty, String pubDate, String remark) {
        return update("""
                UPDATE t_textbook
                   SET isbn = ?, book_name = ?, author = ?, pub_id = ?, type_id = ?,
                       edition = ?, price = ?, min_qty = ?, pub_date = ?, remark = ?
                 WHERE book_id = ?
                """, isbn, bookName, author, pubId, typeId, edition, price, minQty, pubDate, remark, bookId);
    }

    public int delete(int bookId) {
        return update("DELETE FROM t_textbook WHERE book_id = ?", bookId);
    }

    public int countByIsbn(String isbn, int exceptId) {
        Integer c = jdbc.queryForObject(
                "SELECT COUNT(*) FROM t_textbook WHERE isbn = ? AND book_id <> ?",
                Integer.class, isbn, exceptId);
        return c == null ? 0 : c;
    }

    /** 下拉框使用的教材清单 */
    public List<Map<String, Object>> options() {
        return query("""
                SELECT book_id, isbn, book_name, price, stock_qty
                  FROM t_textbook WHERE status = 1 ORDER BY CONVERT(book_name USING gbk)
                """);
    }
}
