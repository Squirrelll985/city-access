package com.campus.canteen.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StatsMapper {

    @Select("""
            SELECT oi.dish_id AS dishId, oi.dish_name AS dishName, SUM(oi.quantity) AS totalQty
            FROM order_item oi
            INNER JOIN `order` o ON oi.order_id = o.id
            WHERE o.status IN ('PAID', 'COMPLETED')
            GROUP BY oi.dish_id, oi.dish_name
            ORDER BY totalQty DESC
            LIMIT 15
            """)
    List<Map<String, Object>> topDishes();

    @Select("""
            SELECT DATE(created_at) AS dayLabel, COUNT(*) AS orderCount
            FROM `order`
            WHERE status IN ('PAID', 'COMPLETED', 'PENDING_PAYMENT')
              AND created_at >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)
            GROUP BY DATE(created_at)
            ORDER BY dayLabel ASC
            """)
    List<Map<String, Object>> ordersLast7Days();
}
