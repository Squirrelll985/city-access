package com.example.studentmanagement.service;

import com.example.studentmanagement.dto.CourseRequest;
import com.example.studentmanagement.entity.Course;
import com.example.studentmanagement.mapper.CourseMapper;
import com.example.studentmanagement.mapper.ScoreMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseService {

    private final CourseMapper courseMapper;
    private final ScoreMapper scoreMapper;

    public CourseService(CourseMapper courseMapper, ScoreMapper scoreMapper) {
        this.courseMapper = courseMapper;
        this.scoreMapper = scoreMapper;
    }

    public List<Course> list(String keyword, String semester) {
        return courseMapper.findAll(keyword == null ? "" : keyword.trim(),
                semester == null ? "" : semester.trim());
    }

    public List<String> semesters() {
        return courseMapper.findSemesters();
    }

    public Course get(Long id) {
        Course course = courseMapper.findById(id);
        if (course == null) throw new IllegalArgumentException("课程不存在");
        return course;
    }

    @Transactional
    public Course create(CourseRequest request) {
        validate(request, null);
        Course course = convert(request);
        courseMapper.insert(course);
        return courseMapper.findById(course.getId());
    }

    @Transactional
    public Course update(Long id, CourseRequest request) {
        get(id);
        validate(request, id);
        Course course = convert(request);
        course.setId(id);
        courseMapper.update(course);
        return courseMapper.findById(id);
    }

    @Transactional
    public void delete(Long id) {
        get(id);
        scoreMapper.deleteByCourseId(id);
        courseMapper.deleteById(id);
    }

    private void validate(CourseRequest request, Long excludeId) {
        Course sameNo = courseMapper.findByCourseNo(request.getCourseNo().trim());
        if (sameNo != null && !sameNo.getId().equals(excludeId)) {
            throw new IllegalArgumentException("课程编号 " + request.getCourseNo() + " 已存在");
        }
    }

    private Course convert(CourseRequest request) {
        Course course = new Course();
        course.setCourseNo(request.getCourseNo().trim());
        course.setCourseName(request.getCourseName().trim());
        course.setCredit(request.getCredit());
        course.setHours(request.getHours());
        course.setTeacher(request.getTeacher());
        course.setSemester(request.getSemester().trim());
        course.setCourseType(request.getCourseType() == null ? "必修" : request.getCourseType());
        return course;
    }
}
