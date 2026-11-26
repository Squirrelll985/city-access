package com.example.sims.mapper;

import com.example.sims.entity.Student;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 学生信息 Mapper（对应 student 表）
 */
public interface StudentMapper {

    /** 条件分页查询学生列表 */
    List<Student> search(@Param("keyword") String keyword,
                         @Param("classId") Integer classId,
                         @Param("gender") String gender,
                         @Param("status") Integer status,
                         @Param("offset") int offset,
                         @Param("limit") int limit);

    /** 条件统计学生总数 */
    long countSearch(@Param("keyword") String keyword,
                     @Param("classId") Integer classId,
                     @Param("gender") String gender,
                     @Param("status") Integer status);

    /** 按主键查询 */
    Student findById(@Param("id") Integer id);

    /** 按学号查询 */
    Student findByStudentNo(@Param("studentNo") String studentNo);

    /** 查询某个班级的全部学生（成绩批量录入时使用） */
    List<Student> findByClassId(@Param("classId") Integer classId);

    /** 新增学生 */
    int insert(Student student);

    /** 修改学生信息 */
    int update(Student student);

    /** 删除学生 */
    int deleteById(@Param("id") Integer id);

    /** 学生总数 */
    long countAll();

    /** 按班级统计人数（用于统计图表） */
    List<Map<String, Object>> countByClass();

    /** 按性别统计人数 */
    List<Map<String, Object>> countByGender();
}
