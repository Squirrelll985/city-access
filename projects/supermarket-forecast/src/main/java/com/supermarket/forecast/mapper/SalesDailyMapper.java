package com.supermarket.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.supermarket.forecast.entity.SalesDaily;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SalesDailyMapper extends BaseMapper<SalesDaily> {

    @Select("SELECT IFNULL(SUM(amount), 0) FROM sales_daily WHERE store_id = #{storeId} AND sale_date = #{date}")
    java.math.BigDecimal sumAmountByDate(@Param("storeId") Long storeId, @Param("date") String date);

    @Select("SELECT IFNULL(SUM(qty), 0) FROM sales_daily WHERE store_id = #{storeId} AND sale_date = #{date}")
    Integer sumQtyByDate(@Param("storeId") Long storeId, @Param("date") String date);

    @Select("SELECT IFNULL(SUM(amount), 0) FROM sales_daily WHERE store_id = #{storeId} AND sale_date BETWEEN #{start} AND #{end}")
    java.math.BigDecimal sumAmountBetween(@Param("storeId") Long storeId, @Param("start") String start, @Param("end") String end);

    @Select("SELECT IFNULL(SUM(qty), 0) FROM sales_daily WHERE store_id = #{storeId} AND sale_date BETWEEN #{start} AND #{end}")
    Long sumQtyBetween(@Param("storeId") Long storeId, @Param("start") String start, @Param("end") String end);

    @Select("SELECT IFNULL(SUM(order_count), 0) FROM sales_daily WHERE store_id = #{storeId} AND sale_date = #{date}")
    Long sumOrderCountByDate(@Param("storeId") Long storeId, @Param("date") String date);

    @Select("SELECT sale_date AS date, SUM(amount) AS amount, SUM(qty) AS qty, SUM(order_count) AS orders "
            + "FROM sales_daily WHERE store_id = #{storeId} AND sale_date BETWEEN #{start} AND #{end} "
            + "GROUP BY sale_date ORDER BY sale_date")
    List<Map<String, Object>> selectDailyTrend(@Param("storeId") Long storeId,
                                               @Param("start") String start,
                                               @Param("end") String end);

    @Select("SELECT DATE_FORMAT(sale_date, '%Y-%m') AS month, SUM(amount) AS amount, SUM(qty) AS qty "
            + "FROM sales_daily WHERE store_id = #{storeId} AND sale_date >= #{start} "
            + "GROUP BY DATE_FORMAT(sale_date, '%Y-%m') ORDER BY month")
    List<Map<String, Object>> selectMonthlyTrend(@Param("storeId") Long storeId, @Param("start") String start);

    @Select("SELECT c.category_name AS name, SUM(d.amount) AS amount, SUM(d.qty) AS qty "
            + "FROM sales_daily d JOIN product p ON d.product_id = p.id JOIN category c ON p.category_id = c.id "
            + "WHERE d.store_id = #{storeId} AND d.sale_date BETWEEN #{start} AND #{end} "
            + "GROUP BY c.id, c.category_name ORDER BY amount DESC")
    List<Map<String, Object>> selectCategoryStat(@Param("storeId") Long storeId,
                                                 @Param("start") String start,
                                                 @Param("end") String end);

    @Select("SELECT p.product_name AS name, SUM(d.qty) AS qty, SUM(d.amount) AS amount "
            + "FROM sales_daily d JOIN product p ON d.product_id = p.id "
            + "WHERE d.store_id = #{storeId} AND d.sale_date BETWEEN #{start} AND #{end} "
            + "GROUP BY p.id, p.product_name ORDER BY qty DESC LIMIT #{limit}")
    List<Map<String, Object>> selectTopProducts(@Param("storeId") Long storeId,
                                                @Param("start") String start,
                                                @Param("end") String end,
                                                @Param("limit") int limit);

    @Select("SELECT s.store_name AS name, SUM(d.amount) AS amount, SUM(d.qty) AS qty "
            + "FROM sales_daily d JOIN store s ON d.store_id = s.id "
            + "WHERE d.sale_date BETWEEN #{start} AND #{end} "
            + "GROUP BY s.id, s.store_name ORDER BY amount DESC")
    List<Map<String, Object>> selectStoreRank(@Param("start") String start, @Param("end") String end);

    @Select("SELECT d.product_id AS productId, d.sale_date AS date, d.qty AS qty "
            + "FROM sales_daily d WHERE d.store_id = #{storeId} AND d.product_id = #{productId} "
            + "AND d.sale_date BETWEEN #{start} AND #{end} ORDER BY d.sale_date")
    List<Map<String, Object>> selectProductSeries(@Param("storeId") Long storeId,
                                                  @Param("productId") Long productId,
                                                  @Param("start") String start,
                                                  @Param("end") String end);

    @Select("SELECT WEEKDAY(sale_date) AS weekday, AVG(qty) AS avgQty FROM sales_daily "
            + "WHERE store_id = #{storeId} AND product_id = #{productId} "
            + "AND sale_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY) GROUP BY WEEKDAY(sale_date)")
    List<Map<String, Object>> selectWeekdayIndex(@Param("storeId") Long storeId,
                                                 @Param("productId") Long productId,
                                                 @Param("days") int days);

    @Select("SELECT product_id AS productId, sale_date AS date, qty AS qty FROM sales_daily "
            + "WHERE store_id = #{storeId} AND sale_date BETWEEN #{start} AND #{end} ORDER BY sale_date")
    List<Map<String, Object>> selectRange(@Param("storeId") Long storeId,
                                          @Param("start") String start,
                                          @Param("end") String end);

    @Select("SELECT IFNULL(SUM(qty), 0) FROM sales_daily WHERE store_id = #{storeId} AND product_id = #{productId} "
            + "AND sale_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY)")
    Integer sumRecentQty(@Param("storeId") Long storeId,
                         @Param("productId") Long productId,
                         @Param("days") int days);

    @Select("SELECT IFNULL(AVG(qty), 0) FROM sales_daily WHERE store_id = #{storeId} AND product_id = #{productId} "
            + "AND sale_date >= DATE_SUB(CURDATE(), INTERVAL #{days} DAY)")
    java.math.BigDecimal avgRecentQty(@Param("storeId") Long storeId,
                                      @Param("productId") Long productId,
                                      @Param("days") int days);
}
