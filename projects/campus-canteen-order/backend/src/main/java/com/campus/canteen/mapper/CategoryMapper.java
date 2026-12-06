package com.campus.canteen.mapper;

import com.campus.canteen.domain.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CategoryMapper {

    @Select("SELECT * FROM category ORDER BY sort_order ASC, id ASC")
    List<Category> findAll();
}
