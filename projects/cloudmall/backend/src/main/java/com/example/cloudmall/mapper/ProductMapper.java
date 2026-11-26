package com.example.cloudmall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.cloudmall.entity.Product;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ProductMapper extends BaseMapper<Product> {

    /** 扣减库存：库存不足时受影响行数为 0，从数据库层面防止超卖 */
    @Update("update pms_product set stock = stock - #{qty} where id = #{id} and stock >= #{qty}")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    @Update("update pms_product set stock = stock + #{qty} where id = #{id}")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);

    @Update("update pms_product set sales = sales + #{qty} where id = #{id}")
    int increaseSales(@Param("id") Long id, @Param("qty") int qty);

    @Update("update pms_product set sales = greatest(sales - #{qty}, 0) where id = #{id}")
    int decreaseSales(@Param("id") Long id, @Param("qty") int qty);
}
