package com.example.cloudmall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.cloudmall.entity.CartItem;
import com.example.cloudmall.vo.CartItemVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CartItemMapper extends BaseMapper<CartItem> {

    @Select("select c.id, c.product_id, c.quantity, c.checked, " +
            "p.name as product_name, p.main_image as image, p.price, p.stock, p.status as product_status " +
            "from cart_item c join pms_product p on c.product_id = p.id " +
            "where c.user_id = #{userId} order by c.id desc")
    List<CartItemVO> listByUser(@Param("userId") Long userId);
}
