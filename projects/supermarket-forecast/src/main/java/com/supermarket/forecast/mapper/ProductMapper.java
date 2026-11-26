package com.supermarket.forecast.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.entity.Product;
import com.supermarket.forecast.vo.ProductVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    @Select("<script>"
            + "SELECT p.*, c.category_name FROM product p LEFT JOIN category c ON p.category_id = c.id "
            + "<where>"
            + "<if test='kw != null and kw != \"\"'> AND (p.product_name LIKE CONCAT('%', #{kw}, '%') "
            + "OR p.product_code LIKE CONCAT('%', #{kw}, '%') OR p.barcode LIKE CONCAT('%', #{kw}, '%'))</if>"
            + "<if test='categoryId != null'> AND p.category_id = #{categoryId}</if>"
            + "<if test='status != null'> AND p.status = #{status}</if>"
            + "</where> ORDER BY p.id DESC"
            + "</script>")
    Page<ProductVO> selectProductPage(Page<ProductVO> page,
                                      @Param("kw") String kw,
                                      @Param("categoryId") Long categoryId,
                                      @Param("status") Integer status);

    @Select("SELECT COUNT(*) FROM product WHERE category_id = #{categoryId}")
    int countByCategory(@Param("categoryId") Long categoryId);
}
