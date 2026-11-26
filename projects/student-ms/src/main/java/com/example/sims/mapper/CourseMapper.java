package com.example.sims.mapper;

import com.example.sims.entity.Course;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 课程信息 Mapper（对应 course 表）
 */
public interface CourseMapper {

    /** 分页查询课程 */
    List<Course> search(@Param("keyword") String keyword,
                        @Param("offset") int offset,
                        @Param("limit") int limit);

    /** 统计课程总数 */
    long countSearch(@Param("keyword") String keyword);

    /** 查询全部课程（下拉框使用） */
    List<Course> findAll();

    /** 按主键查询 */
    Course findById(@Param("id") Integer id);

    /** 按课程编号查询 */
    Course findByCourseNo(@Param("courseNo") String courseNo);

    /** 新增课程 */
    int insert(Course course);

    /** 修改课程 */
    int update(Course course);

    /** 删除课程 */
    int deleteById(@Param("id") Integer id);

    /** 课程总数 */
    long countAll();
}
