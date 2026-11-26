package com.example.sims.service;

import com.example.sims.common.BusinessException;
import com.example.sims.common.PageResult;
import com.example.sims.entity.Course;
import com.example.sims.mapper.CourseMapper;
import com.example.sims.mapper.ScoreMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程信息业务
 */
@Service
public class CourseService {

    private final CourseMapper courseMapper;
    private final ScoreMapper scoreMapper;

    public CourseService(CourseMapper courseMapper, ScoreMapper scoreMapper) {
        this.courseMapper = courseMapper;
        this.scoreMapper = scoreMapper;
    }

    public PageResult<Course> page(String keyword, int page, int size) {
        int offset = (page - 1) * size;
        List<Course> list = courseMapper.search(keyword, offset, size);
        long total = courseMapper.countSearch(keyword);
        return new PageResult<>(total, list, page, size);
    }

    public List<Course> listAll() {
        return courseMapper.findAll();
    }

    public Course getById(Integer id) {
        Course course = courseMapper.findById(id);
        if (course == null) {
            throw new BusinessException("课程不存在或已被删除");
        }
        return course;
    }

    public void create(Course course) {
        if (courseMapper.findByCourseNo(course.getCourseNo()) != null) {
            throw new BusinessException("课程编号已存在，请更换");
        }
        if (course.getExamType() == null || course.getExamType().isEmpty()) {
            course.setExamType("考试");
        }
        course.setCreateTime(LocalDateTime.now());
        courseMapper.insert(course);
    }

    public void update(Course course) {
        getById(course.getId());
        Course sameNo = courseMapper.findByCourseNo(course.getCourseNo());
        if (sameNo != null && !sameNo.getId().equals(course.getId())) {
            throw new BusinessException("课程编号已被其他课程使用");
        }
        courseMapper.update(course);
    }

    public void delete(Integer id) {
        getById(id);
        long scoreCount = scoreMapper.countByCourse(id);
        if (scoreCount > 0) {
            throw new BusinessException("该课程已录入 " + scoreCount + " 条成绩，不能删除");
        }
        courseMapper.deleteById(id);
    }
}
