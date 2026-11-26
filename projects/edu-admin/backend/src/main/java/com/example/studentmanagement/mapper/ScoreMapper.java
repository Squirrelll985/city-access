package com.example.studentmanagement.mapper;

import com.example.studentmanagement.dto.RankingRow;
import com.example.studentmanagement.dto.ScoreBucket;
import com.example.studentmanagement.dto.ScoreQuery;
import com.example.studentmanagement.dto.ScoreStats;
import com.example.studentmanagement.entity.Score;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ScoreMapper {

    String COLUMNS = """
            sc.id, sc.student_id AS studentId, st.student_no AS studentNo, st.name AS studentName,
            st.class_id AS classId, cl.class_name AS className, sc.course_id AS courseId,
            co.course_no AS courseNo, co.course_name AS courseName, co.credit, co.semester,
            sc.score, sc.exam_date AS examDate, sc.remark, sc.created_at AS createdAt
            """;

    String JOINS = """
            FROM scores sc
            JOIN students st ON sc.student_id = st.id
            JOIN courses co ON sc.course_id = co.id
            LEFT JOIN classes cl ON st.class_id = cl.id
            """;

    String WHERE = """
            <where>
              <if test="keyword != null and keyword != ''">
                AND (st.student_no LIKE CONCAT('%', #{keyword}, '%')
                  OR st.name LIKE CONCAT('%', #{keyword}, '%')
                  OR co.course_name LIKE CONCAT('%', #{keyword}, '%'))
              </if>
              <if test="courseId != null">AND sc.course_id = #{courseId}</if>
              <if test="classId != null">AND st.class_id = #{classId}</if>
              <if test="semester != null and semester != ''">AND co.semester = #{semester}</if>
              <if test="minScore != null">AND sc.score &gt;= #{minScore}</if>
              <if test="maxScore != null">AND sc.score &lt;= #{maxScore}</if>
            </where>
            """;

    @Select("""
            <script>
            SELECT\n
            """ + COLUMNS + JOINS + WHERE + """
            ORDER BY st.student_no ASC, co.course_no ASC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<Score> search(ScoreQuery query);

    @Select("<script>SELECT COUNT(*) " + JOINS + WHERE + "</script>")
    long count(ScoreQuery query);

    @Select("SELECT " + COLUMNS + JOINS + " WHERE sc.id = #{id}")
    Score findById(Long id);

    @Select("SELECT id, score FROM scores WHERE student_id = #{studentId} AND course_id = #{courseId}")
    Score findByStudentAndCourse(@Param("studentId") Long studentId, @Param("courseId") Long courseId);

    @Select("""
            SELECT\n
            """ + COLUMNS + JOINS + """
            WHERE sc.student_id = #{studentId}
            ORDER BY co.semester DESC, co.course_no ASC
            """)
    List<Score> findByStudentId(Long studentId);

    @Insert("""
            INSERT INTO scores(student_id, course_id, score, exam_date, remark)
            VALUES(#{studentId}, #{courseId}, #{score}, #{examDate}, #{remark})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Score score);

    @Update("UPDATE scores SET score = #{score}, exam_date = #{examDate}, remark = #{remark} WHERE id = #{id}")
    int update(Score score);

    @Delete("DELETE FROM scores WHERE id = #{id}")
    int deleteById(Long id);

    @Delete("""
            <script>
            DELETE FROM scores WHERE id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    int deleteByIds(@Param("ids") List<Long> ids);

    @Delete("""
            <script>
            DELETE FROM scores WHERE student_id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    int deleteByStudentIds(@Param("ids") List<Long> ids);

    @Delete("DELETE FROM scores WHERE course_id = #{courseId}")
    int deleteByCourseId(Long courseId);

    @Select("""
            SELECT COUNT(*) AS total, AVG(score) AS avgScore, MAX(score) AS maxScore,
                   MIN(score) AS minScore, SUM(CASE WHEN score >= 60 THEN 1 ELSE 0 END) AS passCount
            FROM scores WHERE course_id = #{courseId}
            """)
    ScoreStats statsByCourse(Long courseId);

    @Select("""
            SELECT CASE WHEN score >= 90 THEN '90-100'
                        WHEN score >= 80 THEN '80-89'
                        WHEN score >= 70 THEN '70-79'
                        WHEN score >= 60 THEN '60-69'
                        ELSE '0-59' END AS label,
                   COUNT(*) AS total
            FROM scores WHERE course_id = #{courseId}
            GROUP BY CASE WHEN score >= 90 THEN '90-100'
                          WHEN score >= 80 THEN '80-89'
                          WHEN score >= 70 THEN '70-79'
                          WHEN score >= 60 THEN '60-69'
                          ELSE '0-59' END
            ORDER BY label DESC
            """)
    List<ScoreBucket> distributionByCourse(Long courseId);

    @Select("""
            SELECT CASE WHEN score >= 90 THEN '90-100'
                        WHEN score >= 80 THEN '80-89'
                        WHEN score >= 70 THEN '70-79'
                        WHEN score >= 60 THEN '60-69'
                        ELSE '0-59' END AS label,
                   COUNT(*) AS total
            FROM scores
            GROUP BY CASE WHEN score >= 90 THEN '90-100'
                          WHEN score >= 80 THEN '80-89'
                          WHEN score >= 70 THEN '70-79'
                          WHEN score >= 60 THEN '60-69'
                          ELSE '0-59' END
            ORDER BY label DESC
            """)
    List<ScoreBucket> distributionAll();

    @Select("""
            <script>
            SELECT st.id AS studentId, st.student_no AS studentNo, st.name AS name,
                   cl.class_name AS className, COUNT(*) AS courseCount, SUM(sc.score) AS totalScore,
                   AVG(sc.score) AS avgScore,
                   ROUND(SUM(CASE WHEN sc.score >= 90 THEN 4.0 WHEN sc.score >= 85 THEN 3.7
                                  WHEN sc.score >= 82 THEN 3.3 WHEN sc.score >= 78 THEN 3.0
                                  WHEN sc.score >= 75 THEN 2.7 WHEN sc.score >= 72 THEN 2.3
                                  WHEN sc.score >= 68 THEN 2.0 WHEN sc.score >= 64 THEN 1.5
                                  WHEN sc.score >= 60 THEN 1.0 ELSE 0 END * co.credit)
                         / NULLIF(SUM(co.credit), 0), 2) AS gpa
            FROM scores sc
            JOIN students st ON sc.student_id = st.id
            JOIN courses co ON sc.course_id = co.id
            LEFT JOIN classes cl ON st.class_id = cl.id
            <where>
              <if test="classId != null">AND st.class_id = #{classId}</if>
            </where>
            GROUP BY st.id, st.student_no, st.name, cl.class_name
            ORDER BY AVG(sc.score) DESC
            LIMIT #{limit}
            </script>
            """)
    List<RankingRow> ranking(@Param("classId") Long classId, @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM scores")
    long countAll();

    @Select("SELECT AVG(score) FROM scores")
    Double avgAll();

    @Select("SELECT SUM(CASE WHEN score >= 60 THEN 1 ELSE 0 END) FROM scores")
    Long passCountAll();
}
