package com.example.sims.mapper;

import com.example.sims.entity.Score;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 成绩信息 Mapper（对应 score 表）
 */
public interface ScoreMapper {

    /** 条件分页查询成绩（联表查询学生、班级、课程信息） */
    List<Score> search(@Param("keyword") String keyword,
                       @Param("classId") Integer classId,
                       @Param("courseId") Integer courseId,
                       @Param("term") String term,
                       @Param("offset") int offset,
                       @Param("limit") int limit);

    /** 条件统计成绩总数 */
    long countSearch(@Param("keyword") String keyword,
                     @Param("classId") Integer classId,
                     @Param("courseId") Integer courseId,
                     @Param("term") String term);

    /** 按主键查询 */
    Score findById(@Param("id") Integer id);

    /** 查询某学生某课程某学期是否已存在成绩（防止重复录入） */
    Score findByUnique(@Param("studentId") Integer studentId,
                       @Param("courseId") Integer courseId,
                       @Param("term") String term);

    /** 新增成绩 */
    int insert(Score score);

    /** 修改成绩 */
    int update(Score score);

    /** 删除成绩 */
    int deleteById(@Param("id") Integer id);

    /** 删除某学生的全部成绩（删除学生前调用） */
    int deleteByStudentId(@Param("studentId") Integer studentId);

    /** 统计成绩记录总数 */
    long countAll();

    /** 统计某课程的成绩记录数（删除课程前校验） */
    long countByCourse(@Param("courseId") Integer courseId);

    /** 查询某学生的全部成绩 */
    List<Score> findByStudentId(@Param("studentId") Integer studentId,
                                @Param("term") String term);

    /** 查询已录入的学期列表（下拉框使用） */
    List<String> listTerms();

    /** 各课程平均分（统计图表） */
    List<Map<String, Object>> avgByCourse();

    /** 成绩分数段分布（统计图表） */
    List<Map<String, Object>> scoreDistribution();

    /** 某学生不及格门数 */
    long countFailByStudent(@Param("studentId") Integer studentId);

    /** 某学生已获得学分（及格课程的学分之和） */
    BigDecimal sumPassedCredit(@Param("studentId") Integer studentId);

    /** 某学生平均分 */
    BigDecimal avgByStudent(@Param("studentId") Integer studentId);
}
