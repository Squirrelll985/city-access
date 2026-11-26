package com.supermarket.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.entity.SaleOrder;
import com.supermarket.forecast.vo.SaleOrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SaleOrderMapper extends BaseMapper<SaleOrder> {

    @Select("<script>"
            + "SELECT o.*, s.store_name, "
            + "(SELECT COUNT(*) FROM sale_order_item oi WHERE oi.order_id = o.id) AS item_kinds "
            + "FROM sale_order o JOIN store s ON o.store_id = s.id "
            + "<where>"
            + "<if test='storeId != null'> AND o.store_id = #{storeId}</if>"
            + "<if test='kw != null and kw != \"\"'> AND o.order_no LIKE CONCAT('%', #{kw}, '%')</if>"
            + "<if test='startDate != null'> AND o.sale_date &gt;= #{startDate}</if>"
            + "<if test='endDate != null'> AND o.sale_date &lt;= #{endDate}</if>"
            + "</where> ORDER BY o.order_time DESC"
            + "</script>")
    Page<SaleOrderVO> selectOrderPage(Page<SaleOrderVO> page,
                                      @Param("storeId") Long storeId,
                                      @Param("kw") String kw,
                                      @Param("startDate") String startDate,
                                      @Param("endDate") String endDate);
}
