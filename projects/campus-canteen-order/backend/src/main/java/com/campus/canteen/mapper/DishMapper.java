package com.campus.canteen.mapper;

import com.campus.canteen.domain.Dish;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface DishMapper {

    @Select("""
            <script>
            SELECT * FROM dish
            WHERE 1=1
            <if test="categoryId != null">AND category_id = #{categoryId}</if>
            ORDER BY id ASC
            </script>
            """)
    List<Dish> findList(@Param("categoryId") Long categoryId);

    @Select("SELECT * FROM dish WHERE id = #{id}")
    Dish findById(Long id);

    @Update("UPDATE dish SET stock = stock - #{qty} WHERE id = #{id} AND stock >= #{qty}")
    int decreaseStock(@Param("id") Long id, @Param("qty") int qty);

    @Update("UPDATE dish SET status = #{status} WHERE id = #{id}")
    int updateStatus(@Param("id") Long id, @Param("status") String status);

    @Update("""
            UPDATE dish SET name = #{name}, description = #{description}, price = #{price},
            stock = #{stock}, status = #{status}, nutrition_tags = #{nutritionTags}, image_url = #{imageUrl}
            WHERE id = #{id}
            """)
    int update(Dish dish);

    @Insert("""
            INSERT INTO dish (category_id, name, description, price, image_url, stock, status, nutrition_tags)
            VALUES (#{categoryId}, #{name}, #{description}, #{price}, #{imageUrl}, #{stock}, #{status}, #{nutritionTags})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Dish dish);
}
