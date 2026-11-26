package com.example.sims.mapper;

import com.example.sims.entity.Clazz;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 班级信息 Mapper（对应 class_info 表）
 */
public interface ClazzMapper {

    /** 分页查询班级，同时统计每个班级的学生人数 */
    List<Clazz> search(@Param("keyword") String keyword,
                       @Param("offset") int offset,
                       @Param("limit") int limit);

    /** 统计班级总数 */
    long countSearch(@Param("keyword") String keyword);

    /** 查询全部班级（下拉框使用） */
    List<Clazz> findAll();

    /** 按主键查询 */
    Clazz findById(@Param("id") Integer id);

    /** 按班级编号查询 */
    Clazz findByClassNo(@Param("classNo") String classNo);

    /** 新增班级 */
    int insert(Clazz clazz);

    /** 修改班级 */
    int update(Clazz clazz);

    /** 删除班级 */
    int deleteById(@Param("id") Integer id);

    /** 班级总数 */
    long countAll();
}
