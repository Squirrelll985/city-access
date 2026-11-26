package com.example.studentmanagement.service;

import com.example.studentmanagement.common.GradeUtils;
import com.example.studentmanagement.common.PageResult;
import com.example.studentmanagement.dto.RankingRow;
import com.example.studentmanagement.dto.ScoreBucket;
import com.example.studentmanagement.dto.ScoreQuery;
import com.example.studentmanagement.dto.ScoreRequest;
import com.example.studentmanagement.dto.ScoreStats;
import com.example.studentmanagement.entity.Course;
import com.example.studentmanagement.entity.Score;
import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.mapper.CourseMapper;
import com.example.studentmanagement.mapper.ScoreMapper;
import com.example.studentmanagement.mapper.StudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ScoreService {

    private static final List<String> BUCKET_LABELS = List.of("90-100", "80-89", "70-79", "60-69", "0-59");

    private final ScoreMapper scoreMapper;
    private final StudentMapper studentMapper;
    private final CourseMapper courseMapper;

    public ScoreService(ScoreMapper scoreMapper, StudentMapper studentMapper, CourseMapper courseMapper) {
        this.scoreMapper = scoreMapper;
        this.studentMapper = studentMapper;
        this.courseMapper = courseMapper;
    }

    public record SaveResult(Score score, boolean updated) {
    }

    public PageResult<Score> page(ScoreQuery query) {
        query.normalize();
        long total = scoreMapper.count(query);
        List<Score> records = total == 0 ? List.of() : scoreMapper.search(query);
        return PageResult.of(records, total, query.getPage(), query.getSize());
    }

    @Transactional
    public SaveResult save(ScoreRequest request) {
        Student student = studentMapper.findById(request.getStudentId());
        if (student == null) throw new IllegalArgumentException("学生不存在");
        Course course = courseMapper.findById(request.getCourseId());
        if (course == null) throw new IllegalArgumentException("课程不存在");

        Score existing = scoreMapper.findByStudentAndCourse(request.getStudentId(), request.getCourseId());
        Score score = new Score();
        score.setStudentId(request.getStudentId());
        score.setCourseId(request.getCourseId());
        score.setScore(request.getScore());
        score.setExamDate(request.getExamDate());
        score.setRemark(request.getRemark());

        if (existing != null) {
            score.setId(existing.getId());
            scoreMapper.update(score);
            return new SaveResult(scoreMapper.findById(existing.getId()), true);
        }
        scoreMapper.insert(score);
        return new SaveResult(scoreMapper.findById(score.getId()), false);
    }

    @Transactional
    public Score update(Long id, ScoreRequest request) {
        Score old = scoreMapper.findById(id);
        if (old == null) throw new IllegalArgumentException("成绩记录不存在");
        Score duplicate = scoreMapper.findByStudentAndCourse(request.getStudentId(), request.getCourseId());
        if (duplicate != null && !duplicate.getId().equals(id)) {
            throw new IllegalArgumentException("该学生已存在该课程的成绩，请直接修改原记录");
        }
        Score score = new Score();
        score.setId(id);
        score.setStudentId(request.getStudentId());
        score.setCourseId(request.getCourseId());
        score.setScore(request.getScore());
        score.setExamDate(request.getExamDate());
        score.setRemark(request.getRemark());
        scoreMapper.update(score);
        return scoreMapper.findById(id);
    }

    @Transactional
    public void delete(Long id) {
        if (scoreMapper.findById(id) == null) throw new IllegalArgumentException("成绩记录不存在");
        scoreMapper.deleteById(id);
    }

    @Transactional
    public int batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) throw new IllegalArgumentException("请先选择要删除的成绩");
        return scoreMapper.deleteByIds(ids);
    }

    public Map<String, Object> stats(Long courseId) {
        Course course = courseMapper.findById(courseId);
        if (course == null) throw new IllegalArgumentException("课程不存在");
        ScoreStats stats = scoreMapper.statsByCourse(courseId);
        if (stats == null || stats.getTotal() == null || stats.getTotal() == 0) {
            stats = new ScoreStats();
            stats.setTotal(0L);
            stats.setAvgScore(BigDecimal.ZERO);
            stats.setMaxScore(BigDecimal.ZERO);
            stats.setMinScore(BigDecimal.ZERO);
            stats.setPassCount(0L);
            stats.setPassRate(BigDecimal.ZERO);
        } else {
            BigDecimal rate = BigDecimal.valueOf(stats.getPassCount() * 100.0 / stats.getTotal())
                    .setScale(1, RoundingMode.HALF_UP);
            stats.setPassRate(rate);
        }
        stats.setCourseName(course.getCourseName());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stats", stats);
        result.put("distribution", fillBuckets(scoreMapper.distributionByCourse(courseId)));
        result.put("course", course);
        return result;
    }

    public List<RankingRow> ranking(Long classId, int limit) {
        return scoreMapper.ranking(classId, Math.min(Math.max(limit, 1), 100));
    }

    public List<Score> transcript(Long studentId) {
        return scoreMapper.findByStudentId(studentId);
    }

    public List<Score> export(ScoreQuery query) {
        query.setLimit(10000);
        query.setOffset(0);
        return scoreMapper.search(query);
    }

    /** 补齐 5 个分数段，保证图表横轴稳定。 */
    public static List<ScoreBucket> fillBuckets(List<ScoreBucket> source) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String label : BUCKET_LABELS) counts.put(label, 0L);
        if (source != null) {
            for (ScoreBucket bucket : source) {
                if (bucket.getLabel() != null && counts.containsKey(bucket.getLabel())) {
                    counts.put(bucket.getLabel(), bucket.getTotal());
                }
            }
        }
        List<ScoreBucket> result = new ArrayList<>();
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
            ScoreBucket bucket = new ScoreBucket();
            bucket.setLabel(entry.getKey());
            bucket.setTotal(entry.getValue());
            result.add(bucket);
        }
        return result;
    }

    /** 单条成绩的等级描述，供前端展示。 */
    public static String gradeOf(BigDecimal score) {
        return score == null ? "" : GradeUtils.grade(score.doubleValue());
    }
}
