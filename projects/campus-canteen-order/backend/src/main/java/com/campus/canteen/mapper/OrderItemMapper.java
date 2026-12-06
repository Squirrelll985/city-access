package com.campus.canteen.mapper;

import com.campus.canteen.domain.OrderItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrderItemMapper {

    @Insert("""
            INSERT INTO order_item (order_id, dish_id, dish_name, unit_price, quantity)
            VALUES (#{orderId}, #{dishId}, #{dishName}, #{unitPrice}, #{quantity})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OrderItem item);

    @Select("SELECT * FROM order_item WHERE order_id = #{orderId}")
    List<OrderItem> findByOrderId(Long orderId);
}
