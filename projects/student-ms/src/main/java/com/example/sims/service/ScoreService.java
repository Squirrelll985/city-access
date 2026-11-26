package com.example.sims.service;

import com.example.sims.common.BusinessException;
import com.example.sims.common.PageResult;
import com.example.sims.dto.ScoreItemDTO;
import com.example.sims.entity.Score;
import com.example.sims.mapper.CourseMapper;
import com.example.sims.mapper.ScoreMapper;
import com.example.sims.mapper.StudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 成绩信息业务
 */
@Service
public class ScoreService {

    private final ScoreMapper scoreMapper;
    private final StudentMapper studentMapper;
    private final CourseMapper courseMapper;

    public ScoreService(ScoreMapper scoreMapper, StudentMapper studentMapper, CourseMapper courseMapper) {
        this.scoreMapper = scoreMapper;
        this.studentMapper = studentMapper;
        this.courseMapper = courseMapper;
    }

    public PageResult<Score> page(String keyword, Integer classId, Integer courseId,
                                  String term, int page, int size) {
        int offset = (page - 1) * size;
        List<Score> list = scoreMapper.search(keyword, classId, courseId, term, offset, size);
        long total = scoreMapper.countSearch(keyword, classId, courseId, term);
        return new PageResult<>(total, list, page, size);
    }

    public Score getById(Integer id) {
        Score score = scoreMapper.findById(id);
        if (score == null) {
            throw new BusinessException("成绩记录不存在或已被删除");
        }
        return score;
    }

    /** 新增单条成绩，同一学生、课程、学期只能有一条记录 */
    public void create(Score score) {
        if (studentMapper.findById(score.getStudentId()) == null) {
            throw new BusinessException("学生不存在");
        }
        if (courseMapper.findById(score.getCourseId()) == null) {
            throw new BusinessException("课程不存在");
        }
        Score exist = scoreMapper.findByUnique(score.getStudentId(), score.getCourseId(), score.getTerm());
        if (exist != null) {
            throw new BusinessException("该学生本学期此课程的成绩已存在，请直接修改");
        }
        score.setCreateTime(LocalDateTime.now());
        scoreMapper.insert(score);
    }

    /** 修改成绩，需要排除自身后判断是否重复 */
    public void update(Score score) {
        getById(score.getId());
        Score exist = scoreMapper.findByUnique(score.getStudentId(), score.getCourseId(), score.getTerm());
        if (exist != null && !exist.getId().equals(score.getId())) {
            throw new BusinessException("同一学生本学期此课程已存在成绩记录");
        }
        scoreMapper.update(score);
    }

    public void delete(Integer id) {
        getById(id);
        scoreMapper.deleteById(id);
    }

    /**
     * 批量录入成绩
     * <p>
     * 页面上一次提交某个班级某门课程的全部学生成绩，
     * 已存在的记录执行更新，不存在的记录执行新增，一次提交保证全部成功或全部失败。
     *
     * @return 本次新增与更新的记录条数
     */
    @Transactional
    public Map<String, Object> batchSave(List<ScoreItemDTO> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException("没有需要保存的成绩");
        }
        int insertCount = 0;
        int updateCount = 0;
        LocalDateTime now = LocalDateTime.now();
        for (ScoreItemDTO item : items) {
            Score exist = scoreMapper.findByUnique(item.getStudentId(), item.getCourseId(), item.getTerm());
            if (exist == null) {
                Score score = new Score();
                score.setStudentId(item.getStudentId());
                score.setCourseId(item.getCourseId());
                score.setTerm(item.getTerm());
                score.setScore(item.getScore());
                score.setExamTime(now.toLocalDate());
                score.setCreateTime(now);
                scoreMapper.insert(score);
                insertCount++;
            } else {
                exist.setScore(item.getScore());
                scoreMapper.update(exist);
                updateCount++;
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("insertCount", insertCount);
        result.put("updateCount", updateCount);
        return result;
    }

    /** 学生查看自己的成绩 */
    public List<Score> myScores(Integer studentId, String term) {
        return scoreMapper.findByStudentId(studentId, term);
    }

    /** 学生成绩汇总：课程数、平均分、已获学分、不及格门数 */
    public Map<String, Object> mySummary(Integer studentId) {
        Map<String, Object> map = new HashMap<>();
        List<Score> scores = scoreMapper.findByStudentId(studentId, null);
        BigDecimal avg = scoreMapper.avgByStudent(studentId);
        BigDecimal passedCredit = scoreMapper.sumPassedCredit(studentId);
        long failCount = scoreMapper.countFailByStudent(studentId);
        map.put("courseCount", scores.size());
        map.put("avgScore", avg == null ? BigDecimal.ZERO : avg);
        map.put("passedCredit", passedCredit == null ? BigDecimal.ZERO : passedCredit);
        map.put("failCount", failCount);
        return map;
    }

    public List<String> listTerms() {
        return scoreMapper.listTerms();
    }

    public List<Map<String, Object>> avgByCourse() {
        return scoreMapper.avgByCourse();
    }

    public Map<String, Object> distribution() {
        List<Map<String, Object>> list = scoreMapper.scoreDistribution();
        return (list == null || list.isEmpty()) ? new HashMap<>() : list.get(0);
    }
}
