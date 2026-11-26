package com.example.studentmanagement.mapper;

import com.example.studentmanagement.entity.SchoolClass;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ClassMapper {

    String COLUMNS = """
            c.id, c.class_no AS classNo, c.class_name AS className, c.grade_year AS gradeYear,
            c.major, c.head_teacher AS headTeacher, c.remark, c.created_at AS createdAt,
            (SELECT COUNT(*) FROM students s WHERE s.class_id = c.id) AS studentCount
            """;

    @Select("""
            <script>
            SELECT\n
            """ + COLUMNS + """
            FROM classes c
            <where>
              <if test="keyword != null and keyword != ''">
                AND (c.class_name LIKE CONCAT('%', #{keyword}, '%')
                  OR c.class_no LIKE CONCAT('%', #{keyword}, '%')
                  OR c.major LIKE CONCAT('%', #{keyword}, '%'))
              </if>
            </where>
            ORDER BY c.grade_year DESC, c.class_no ASC
            </script>
            """)
    List<SchoolClass> findAll(@Param("keyword") String keyword);

    @Select("SELECT " + COLUMNS + " FROM classes c WHERE c.id = #{id}")
    SchoolClass findById(Long id);

    @Select("SELECT id, class_no AS classNo, class_name AS className FROM classes WHERE class_no = #{classNo}")
    SchoolClass findByClassNo(String classNo);

    @Insert("""
            INSERT INTO classes(class_no, class_name, grade_year, major, head_teacher, remark)
            VALUES(#{classNo}, #{className}, #{gradeYear}, #{major}, #{headTeacher}, #{remark})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SchoolClass schoolClass);

    @Update("""
            UPDATE classes SET class_no = #{classNo}, class_name = #{className}, grade_year = #{gradeYear},
              major = #{major}, head_teacher = #{headTeacher}, remark = #{remark}
            WHERE id = #{id}
            """)
    int update(SchoolClass schoolClass);

    @Delete("DELETE FROM classes WHERE id = #{id}")
    int deleteById(Long id);

    @Select("SELECT COUNT(*) FROM students WHERE class_id = #{classId}")
    long countStudents(@Param("classId") Long classId);

    @Select("SELECT COUNT(*) FROM classes")
    long countAll();
}
