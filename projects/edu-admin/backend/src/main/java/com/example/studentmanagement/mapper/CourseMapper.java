package com.example.studentmanagement.mapper;

import com.example.studentmanagement.entity.Course;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CourseMapper {

    String COLUMNS = """
            c.id, c.course_no AS courseNo, c.course_name AS courseName, c.credit, c.hours,
            c.teacher, c.semester, c.course_type AS courseType, c.created_at AS createdAt,
            (SELECT COUNT(*) FROM scores sc WHERE sc.course_id = c.id) AS scoreCount
            """;

    @Select("""
            <script>
            SELECT\n
            """ + COLUMNS + """
            FROM courses c
            <where>
              <if test="keyword != null and keyword != ''">
                AND (c.course_name LIKE CONCAT('%', #{keyword}, '%')
                  OR c.course_no LIKE CONCAT('%', #{keyword}, '%')
                  OR c.teacher LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="semester != null and semester != ''">AND c.semester = #{semester}</if>
            </where>
            ORDER BY c.semester DESC, c.course_no ASC
            </script>
            """)
    List<Course> findAll(@Param("keyword") String keyword, @Param("semester") String semester);

    @Select("SELECT " + COLUMNS + " FROM courses c WHERE c.id = #{id}")
    Course findById(Long id);

    @Select("SELECT id, course_no AS courseNo, course_name AS courseName FROM courses WHERE course_no = #{courseNo}")
    Course findByCourseNo(String courseNo);

    @Select("SELECT DISTINCT semester FROM courses WHERE semester IS NOT NULL ORDER BY semester DESC")
    List<String> findSemesters();

    @Insert("""
            INSERT INTO courses(course_no, course_name, credit, hours, teacher, semester, course_type)
            VALUES(#{courseNo}, #{courseName}, #{credit}, #{hours}, #{teacher}, #{semester}, #{courseType})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Course course);

    @Update("""
            UPDATE courses SET course_no = #{courseNo}, course_name = #{courseName}, credit = #{credit},
              hours = #{hours}, teacher = #{teacher}, semester = #{semester}, course_type = #{courseType}
            WHERE id = #{id}
            """)
    int update(Course course);

    @Delete("DELETE FROM courses WHERE id = #{id}")
    int deleteById(Long id);

    @Select("SELECT COUNT(*) FROM courses")
    long countAll();
}
