package com.example.sims.service;

import com.example.sims.mapper.ClazzMapper;
import com.example.sims.mapper.CourseMapper;
import com.example.sims.mapper.NoticeMapper;
import com.example.sims.mapper.ScoreMapper;
import com.example.sims.mapper.StudentMapper;
import com.example.sims.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 首页数据统计业务
 * <p>
 * 管理端首页需要展示各类数量、班级人数分布、成绩分布、课程平均分等，
 * 这些数据分别由不同的 Mapper 查询后组装成一个 Map 返回给前端。
 */
@Service
public class StatService {

    private final StudentMapper studentMapper;
    private final ClazzMapper clazzMapper;
    private final CourseMapper courseMapper;
    private final ScoreMapper scoreMapper;
    private final NoticeMapper noticeMapper;
    private final SysUserMapper userMapper;

    public StatService(StudentMapper studentMapper, ClazzMapper clazzMapper, CourseMapper courseMapper,
                       ScoreMapper scoreMapper, NoticeMapper noticeMapper, SysUserMapper userMapper) {
        this.studentMapper = studentMapper;
        this.clazzMapper = clazzMapper;
        this.courseMapper = courseMapper;
        this.scoreMapper = scoreMapper;
        this.noticeMapper = noticeMapper;
        this.userMapper = userMapper;
    }

    /** 管理端首页总览数据 */
    public Map<String, Object> overview() {
        Map<String, Object> data = new HashMap<>();
        data.put("studentCount", studentMapper.countAll());
        data.put("classCount", clazzMapper.countAll());
        data.put("courseCount", courseMapper.countAll());
        data.put("scoreCount", scoreMapper.countAll());
        data.put("noticeCount", noticeMapper.countAll());
        data.put("userCount", userMapper.countAll());
        data.put("classDist", studentMapper.countByClass());
        data.put("genderDist", studentMapper.countByGender());
        data.put("scoreDist", scoreMapper.scoreDistribution().isEmpty()
                ? new HashMap<>() : scoreMapper.scoreDistribution().get(0));
        data.put("courseAvg", scoreMapper.avgByCourse());
        data.put("latestNotices", noticeMapper.findLatest(5));
        return data;
    }
}
