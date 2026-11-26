package com.gaokao.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gaokao.common.BizException;
import com.gaokao.entity.AdmissionScore;
import com.gaokao.entity.CollegeMajor;
import com.gaokao.entity.University;
import com.gaokao.entity.UniversityDorm;
import com.gaokao.mapper.AdmissionScoreMapper;
import com.gaokao.mapper.CollegeMajorMapper;
import com.gaokao.mapper.UniversityDormMapper;
import com.gaokao.mapper.UniversityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 院校业务：查询 + 增删改（管理员）
 */
@Service
@RequiredArgsConstructor
public class UniversityService {

    private final UniversityMapper universityMapper;
    private final CollegeMajorMapper collegeMajorMapper;
    private final UniversityDormMapper dormMapper;
    private final AdmissionScoreMapper scoreMapper;

    public IPage<University> page(long current, long size, String keyword, String province, String level, String type) {
        var wrapper = Wrappers.<University>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(University::getName, keyword.trim());
        }
        if (StringUtils.hasText(province)) {
            wrapper.eq(University::getProvince, province);
        }
        if (StringUtils.hasText(level)) {
            wrapper.eq(University::getLevel, level);
        }
        if (StringUtils.hasText(type)) {
            wrapper.eq(University::getType, type);
        }
        wrapper.orderByAsc(University::getId);
        return universityMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public University getById(Long id) {
        University university = universityMapper.selectById(id);
        if (university == null) {
            throw BizException.notFound("院校不存在或已被删除");
        }
        return university;
    }

    public University create(University university) {
        Long exists = universityMapper.selectCount(
                Wrappers.<University>lambdaQuery().eq(University::getName, university.getName()));
        if (exists != null && exists > 0) {
            throw BizException.of("院校名称已存在：" + university.getName());
        }
        if (university.getStatus() == null) {
            university.setStatus(1);
        }
        if (university.getIsDoubleFirst() == null) {
            university.setIsDoubleFirst(0);
        }
        university.setId(null);
        universityMapper.insert(university);
        return university;
    }

    public University update(Long id, University body) {
        University exists = getById(id);
        Long sameName = universityMapper.selectCount(Wrappers.<University>lambdaQuery()
                .eq(University::getName, body.getName())
                .ne(University::getId, id));
        if (sameName != null && sameName > 0) {
            throw BizException.of("院校名称已存在：" + body.getName());
        }
        body.setId(exists.getId());
        universityMapper.updateById(body);
        return universityMapper.selectById(id);
    }

    public void delete(Long id) {
        getById(id);
        Long majorCount = collegeMajorMapper.selectCount(
                Wrappers.<CollegeMajor>lambdaQuery().eq(CollegeMajor::getCollegeId, id));
        if (majorCount != null && majorCount > 0) {
            throw BizException.of("该院校下还有 " + majorCount + " 个专业，请先删除专业数据");
        }
        Long dormCount = dormMapper.selectCount(
                Wrappers.<UniversityDorm>lambdaQuery().eq(UniversityDorm::getUniversityId, id));
        if (dormCount != null && dormCount > 0) {
            throw BizException.of("该院校下还有 " + dormCount + " 条宿舍数据，请先删除宿舍信息");
        }
        Long scoreCount = scoreMapper.selectCount(
                Wrappers.<AdmissionScore>lambdaQuery().eq(AdmissionScore::getUniversityId, id));
        if (scoreCount != null && scoreCount > 0) {
            throw BizException.of("该院校下还有 " + scoreCount + " 条分数线数据，请先删除分数线记录");
        }
        universityMapper.deleteById(id);
    }

    /** 下拉选项 */
    public List<Map<String, Object>> options() {
        return universityMapper.selectList(Wrappers.<University>lambdaQuery()
                        .select(University::getId, University::getName)
                        .orderByAsc(University::getId))
                .stream()
                .map(u -> Map.<String, Object>of("id", u.getId(), "name", u.getName()))
                .toList();
    }

    /** 筛选项：省份列表 */
    public List<String> provinces() {
        return universityMapper.selectList(Wrappers.<University>lambdaQuery()
                        .select(University::getProvince)
                        .isNotNull(University::getProvince))
                .stream()
                .map(University::getProvince)
                .filter(StringUtils::hasText)
                .distinct()
                .sorted()
                .toList();
    }
}
