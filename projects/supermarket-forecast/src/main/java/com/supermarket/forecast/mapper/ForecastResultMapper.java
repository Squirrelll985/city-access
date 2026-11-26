package com.supermarket.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.entity.ForecastResult;
import com.supermarket.forecast.vo.ForecastVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ForecastResultMapper extends BaseMapper<ForecastResult> {

    @Select("<script>"
            + "SELECT f.*, p.product_name, p.product_code, s.store_name "
            + "FROM forecast_result f JOIN product p ON f.product_id = p.id JOIN store s ON f.store_id = s.id "
            + "<where>"
            + "<if test='storeId != null'> AND f.store_id = #{storeId}</if>"
            + "<if test='productId != null'> AND f.product_id = #{productId}</if>"
            + "</where> ORDER BY f.forecast_date, f.store_id"
            + "</script>")
    Page<ForecastVO> selectForecastPage(Page<ForecastVO> page,
                                        @Param("storeId") Long storeId,
                                        @Param("productId") Long productId);

    @Select("SELECT f.*, p.product_name, p.product_code, s.store_name FROM forecast_result f "
            + "JOIN product p ON f.product_id = p.id JOIN store s ON f.store_id = s.id "
            + "WHERE f.store_id = #{storeId} AND f.product_id = #{productId} ORDER BY f.forecast_date")
    List<ForecastVO> selectByStoreProduct(@Param("storeId") Long storeId, @Param("productId") Long productId);

    @Select("SELECT product_id AS productId, SUM(forecast_qty) AS totalQty, COUNT(*) AS days, "
            + "AVG(mape) AS mape FROM forecast_result WHERE store_id = #{storeId} GROUP BY product_id")
    List<Map<String, Object>> selectAvgByStore(@Param("storeId") Long storeId);

    @Select("SELECT f.forecast_date AS date, SUM(f.forecast_qty) AS qty FROM forecast_result f "
            + "WHERE f.store_id = #{storeId} GROUP BY f.forecast_date ORDER BY f.forecast_date")
    List<Map<String, Object>> sumForecastByStore(@Param("storeId") Long storeId);

    @Select("SELECT COUNT(DISTINCT product_id) FROM forecast_result WHERE store_id = #{storeId}")
    int countByStore(@Param("storeId") Long storeId);

    @Select("SELECT COUNT(DISTINCT product_id) FROM forecast_result WHERE store_id = #{storeId} AND mape <= 15")
    int countAccurate(@Param("storeId") Long storeId);

    @Select("SELECT IFNULL(AVG(mape), 0) FROM forecast_result WHERE store_id = #{storeId}")
    java.math.BigDecimal avgMape(@Param("storeId") Long storeId);

    @Select("SELECT IFNULL(AVG(wape), 0) FROM forecast_result WHERE store_id = #{storeId}")
    java.math.BigDecimal avgWape(@Param("storeId") Long storeId);

    @Delete("DELETE FROM forecast_result WHERE store_id = #{storeId} AND product_id = #{productId}")
    int deleteByStoreProduct(@Param("storeId") Long storeId, @Param("productId") Long productId);

    @Delete("DELETE FROM forecast_result WHERE store_id = #{storeId}")
    int deleteByStore(@Param("storeId") Long storeId);

    @Select("SELECT p.product_name AS name, AVG(f.mape) AS mape, AVG(f.forecast_qty) AS avgQty "
            + "FROM forecast_result f JOIN product p ON f.product_id = p.id "
            + "WHERE f.store_id = #{storeId} GROUP BY p.id, p.product_name ORDER BY mape ASC LIMIT #{limit}")
    List<Map<String, Object>> selectMapeRank(@Param("storeId") Long storeId, @Param("limit") int limit);
}
