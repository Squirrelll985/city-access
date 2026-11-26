package com.supermarket.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.entity.Inventory;
import com.supermarket.forecast.vo.InventoryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface InventoryMapper extends BaseMapper<Inventory> {

    @Select("<script>"
            + "SELECT i.*, p.product_code, p.product_name, p.unit, p.purchase_price, p.sale_price, "
            + "c.category_name, s.store_name, "
            + "IFNULL((SELECT SUM(d.qty) FROM sales_daily d WHERE d.store_id = i.store_id "
            + "AND d.product_id = i.product_id AND d.sale_date &gt;= DATE_SUB(CURDATE(), INTERVAL 14 DAY)), 0) AS recent_sales, "
            + "CASE WHEN i.stock_qty &lt;= i.safety_stock THEN 2 WHEN i.stock_qty &lt;= i.reorder_point THEN 1 ELSE 0 END AS stock_level "
            + "FROM inventory i JOIN product p ON i.product_id = p.id "
            + "LEFT JOIN category c ON p.category_id = c.id JOIN store s ON i.store_id = s.id "
            + "<where>"
            + "<if test='storeId != null'> AND i.store_id = #{storeId}</if>"
            + "<if test='kw != null and kw != \"\"'> AND (p.product_name LIKE CONCAT('%', #{kw}, '%') "
            + "OR p.product_code LIKE CONCAT('%', #{kw}, '%'))</if>"
            + "<if test='level != null and level == 1'> AND i.stock_qty &lt;= i.reorder_point AND i.stock_qty &gt; i.safety_stock</if>"
            + "<if test='level != null and level == 2'> AND i.stock_qty &lt;= i.safety_stock</if>"
            + "<if test='level != null and level == 0'> AND i.stock_qty &gt; i.reorder_point</if>"
            + "</where> ORDER BY stock_level DESC, i.stock_qty ASC"
            + "</script>")
    Page<InventoryVO> selectInventoryPage(Page<InventoryVO> page,
                                          @Param("storeId") Long storeId,
                                          @Param("kw") String kw,
                                          @Param("level") Integer level);

    @Select("SELECT i.*, p.product_code, p.product_name, p.unit, p.purchase_price, p.sale_price, "
            + "c.category_name, s.store_name FROM inventory i JOIN product p ON i.product_id = p.id "
            + "LEFT JOIN category c ON p.category_id = c.id JOIN store s ON i.store_id = s.id "
            + "WHERE i.store_id = #{storeId} ORDER BY i.id")
    List<InventoryVO> selectByStore(@Param("storeId") Long storeId);

    @Select("<script>SELECT COUNT(*) FROM inventory WHERE stock_qty &lt;= reorder_point"
            + "<if test='storeId != null'> AND store_id = #{storeId}</if></script>")
    int countNeedReplenish(@Param("storeId") Long storeId);

    @Select("<script>SELECT COUNT(*) FROM inventory WHERE stock_qty &lt;= safety_stock"
            + "<if test='storeId != null'> AND store_id = #{storeId}</if></script>")
    int countLowStock(@Param("storeId") Long storeId);

    @Select("SELECT IFNULL(SUM(stock_qty), 0) FROM inventory WHERE store_id = #{storeId}")
    Long sumStockQty(@Param("storeId") Long storeId);

    @Select("SELECT p.product_name AS name, i.stock_qty AS stock, i.safety_stock AS safety, i.reorder_point AS reorderPoint, "
            + "s.store_name AS storeName FROM inventory i JOIN product p ON i.product_id = p.id "
            + "JOIN store s ON i.store_id = s.id WHERE i.stock_qty <= i.reorder_point "
            + "ORDER BY (i.stock_qty - i.safety_stock) ASC LIMIT #{limit}")
    List<Map<String, Object>> selectLowStockTop(@Param("limit") int limit);
}
