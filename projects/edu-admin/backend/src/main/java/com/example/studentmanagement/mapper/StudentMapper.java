package com.example.studentmanagement.mapper;

import com.example.studentmanagement.dto.StudentQuery;
import com.example.studentmanagement.entity.Student;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface StudentMapper {

    String COLUMNS = """
            s.id, s.student_no AS studentNo, s.name, s.gender, s.age, s.major,
            s.class_id AS classId, c.class_name AS className, s.phone, s.email,
            s.admission_date AS admissionDate, s.birthday, s.status, s.address, s.remark,
            s.created_at AS createdAt, s.updated_at AS updatedAt
            """;

    String WHERE = """
            <where>
              <if test="keyword != null and keyword != ''">
                AND (s.student_no LIKE CONCAT('%', #{keyword}, '%')
                  OR s.name LIKE CONCAT('%', #{keyword}, '%')
                  OR s.major LIKE CONCAT('%', #{keyword}, '%')
                  OR s.phone LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="gender != null and gender != ''">AND s.gender = #{gender}</if>
              <if test="major != null and major != ''">AND s.major = #{major}</if>
              <if test="classId != null">AND s.class_id = #{classId}</if>
              <if test="status != null and status != ''">AND s.status = #{status}</if>
              <if test="admissionFrom != null">AND s.admission_date &gt;= #{admissionFrom}</if>
              <if test="admissionTo != null">AND s.admission_date &lt;= #{admissionTo}</if>
            </where>
            """;

    @Select("""
            <script>
            SELECT\n
            """ + COLUMNS + """
            FROM students s LEFT JOIN classes c ON s.class_id = c.id
            """ + WHERE + """
            ORDER BY ${orderBy}
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<Student> search(StudentQuery query);

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM students s LEFT JOIN classes c ON s.class_id = c.id
            """ + WHERE + """
            </script>
            """)
    long count(StudentQuery query);

    @Select("""
            SELECT\n
            """ + COLUMNS + """
            FROM students s LEFT JOIN classes c ON s.class_id = c.id
            WHERE s.id = #{id}
            """)
    Student findById(Long id);

    @Select("SELECT id, student_no AS studentNo, name FROM students WHERE student_no = #{studentNo}")
    Student findByStudentNo(@Param("studentNo") String studentNo);

    @Select("SELECT DISTINCT major FROM students WHERE major IS NOT NULL AND major <> '' ORDER BY major")
    List<String> findMajors();

    @Insert("""
            INSERT INTO students(student_no, name, gender, age, major, class_id, phone, email,
              admission_date, birthday, status, address, remark, created_at, updated_at)
            VALUES(#{studentNo}, #{name}, #{gender}, #{age}, #{major}, #{classId}, #{phone}, #{email},
              #{admissionDate}, #{birthday}, #{status}, #{address}, #{remark},
              CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Student student);

    @Update("""
            UPDATE students SET student_no = #{studentNo}, name = #{name}, gender = #{gender},
              age = #{age}, major = #{major}, class_id = #{classId}, phone = #{phone}, email = #{email},
              admission_date = #{admissionDate}, birthday = #{birthday}, status = #{status},
              address = #{address}, remark = #{remark}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    int update(Student student);

    @Delete("DELETE FROM students WHERE id = #{id}")
    int deleteById(Long id);

    @Delete("""
            <script>
            DELETE FROM students WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    int deleteByIds(@Param("ids") List<Long> ids);

    @Select("SELECT id, student_no AS studentNo, name FROM students ORDER BY id")
    List<Student> findAllBasic();

    @Update("UPDATE students SET class_id = #{classId} WHERE class_id IS NULL")
    int assignMissingClass(@Param("classId") Long classId);

    /** 修正历史演示数据中明显不合理的年龄（小于 10 岁）。 */
    @Update("""
            UPDATE students SET age = YEAR(CURRENT_DATE) - YEAR(admission_date) + 18
            WHERE admission_date IS NOT NULL AND (age IS NULL OR age < 10)
            """)
    int repairInvalidAges();

    @Select("SELECT COUNT(*) FROM students")
    long countAll();
}
