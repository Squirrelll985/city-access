package com.miaoqu.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 后台统计用到的自定义查询
 */
@Mapper
public interface StatMapper {

    /**
     * 近七日订单量与成交金额
     */
    @Select("select date(create_time) as d, count(*) as c, ifnull(sum(pay_amount),0) as a "
            + "from orders where create_time >= #{start} group by date(create_time) order by d")
    List<Map<String, Object>> orderTrend(@Param("start") LocalDateTime start);

    /**
     * 各分类商品销量
     */
    @Select("select c.name as name, ifnull(sum(oi.quantity),0) as value "
            + "from order_item oi join product p on oi.product_id = p.id "
            + "join product_category c on p.category_id = c.id "
            + "group by c.id, c.name order by value desc")
    List<Map<String, Object>> categorySales();

    /**
     * 猫咪领养状态分布
     */
    @Select("select status as name, count(*) as value from cat_info group by status order by status")
    List<Map<String, Object>> catStatus();

    /**
     * 销量前五的商品
     */
    @Select("select name, sales as value from product order by sales desc limit 5")
    List<Map<String, Object>> topProducts();

    /**
     * 近七日新增用户
     */
    @Select("select date(create_time) as d, count(*) as c from sys_user "
            + "where create_time >= #{start} group by date(create_time) order by d")
    List<Map<String, Object>> userTrend(@Param("start") LocalDateTime start);
}
