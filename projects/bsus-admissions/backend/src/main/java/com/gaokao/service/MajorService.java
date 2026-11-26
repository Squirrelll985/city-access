package com.gaokao.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gaokao.common.BizException;
import com.gaokao.entity.CollegeMajor;
import com.gaokao.entity.Major;
import com.gaokao.mapper.CollegeMajorMapper;
import com.gaokao.mapper.MajorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 专业业务：专业库 + 院校开设关系
 */
@Service
@RequiredArgsConstructor
public class MajorService {

    private final MajorMapper majorMapper;
    private final CollegeMajorMapper collegeMajorMapper;

    /**
     * 专业列表。传 collegeId 时返回该院校开设的专业（带学费/计划/标记），
     * 否则返回专业库。
     */
    public IPage<CollegeMajor> page(long current, long size, Long collegeId, String keyword,
                                    String category, Integer isNew, Integer isStopped) {
        if (collegeId != null) {
            List<CollegeMajor> cmList = collegeMajorMapper.selectList(Wrappers.<CollegeMajor>lambdaQuery()
                    .eq(CollegeMajor::getCollegeId, collegeId));
            Map<Long, Major> majorMap = cmList.isEmpty() ? Map.of()
                    : majorMapper.selectBatchIds(cmList.stream().map(CollegeMajor::getMajorId).distinct().toList())
                    .stream().collect(Collectors.toMap(Major::getId, m -> m, (a, b) -> a));
            List<CollegeMajor> filtered = cmList.stream()
                    .map(cm -> {
                        Major m = majorMap.get(cm.getMajorId());
                        if (m != null) {
                            cm.setMajorName(m.getName());
                            cm.setCategory(m.getCategory());
                            cm.setSubjectRequire(m.getSubjectRequire());
                            cm.setDegree(m.getDegree());
                        }
                        return cm;
                    })
                    .filter(cm -> cm.getMajorName() != null)
                    .filter(cm -> !StringUtils.hasText(keyword) || cm.getMajorName().contains(keyword.trim()))
                    .filter(cm -> !StringUtils.hasText(category) || category.equals(cm.getCategory()))
                    .filter(cm -> isNew == null || isNew.equals(cm.getIsNew()))
                    .filter(cm -> isStopped == null || isStopped.equals(cm.getIsStopped()))
                    .toList();
            Page<CollegeMajor> page = new Page<>(current, size);
            page.setRecords(filtered.stream().skip((current - 1) * size).limit(size).toList());
            page.setTotal(filtered.size());
            return page;
        }
        // 专业库
        var wrapper = Wrappers.<Major>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Major::getName, keyword.trim());
        }
        if (StringUtils.hasText(category)) {
            wrapper.eq(Major::getCategory, category);
        }
        wrapper.orderByAsc(Major::getId);
        IPage<Major> majorPage = majorMapper.selectPage(new Page<>(current, size), wrapper);
        Page<CollegeMajor> page = new Page<>(current, size);
        page.setTotal(majorPage.getTotal());
        page.setRecords(majorPage.getRecords().stream().map(m -> {
            CollegeMajor cm = new CollegeMajor();
            cm.setMajorId(m.getId());
            cm.setMajorName(m.getName());
            cm.setCategory(m.getCategory());
            cm.setSubjectRequire(m.getSubjectRequire());
            cm.setDegree(m.getDegree());
            return cm;
        }).toList());
        return page;
    }

    public CollegeMajor getById(Long id) {
        CollegeMajor cm = collegeMajorMapper.selectById(id);
        if (cm == null) {
            throw BizException.notFound("专业记录不存在");
        }
        Major m = majorMapper.selectById(cm.getMajorId());
        if (m != null) {
            cm.setMajorName(m.getName());
            cm.setCategory(m.getCategory());
            cm.setSubjectRequire(m.getSubjectRequire());
            cm.setDegree(m.getDegree());
        }
        return cm;
    }

    public CollegeMajor create(CollegeMajor body) {
        if (body.getMajorId() == null && StringUtils.hasText(body.getMajorName())) {
            Major m = new Major();
            m.setName(body.getMajorName());
            m.setCategory(body.getCategory());
            m.setSubjectRequire(body.getSubjectRequire());
            m.setDegree(body.getDegree());
            majorMapper.insert(m);
            body.setMajorId(m.getId());
        }
        body.setId(null);
        if (body.getYear() == null) {
            body.setYear(2025);
        }
        collegeMajorMapper.insert(body);
        return getById(body.getId());
    }

    public CollegeMajor update(Long id, CollegeMajor body) {
        CollegeMajor exists = getById(id);
        if (body.getMajorName() != null && exists.getMajorId() != null) {
            Major m = majorMapper.selectById(exists.getMajorId());
            if (m != null) {
                m.setName(body.getMajorName());
                m.setCategory(body.getCategory());
                m.setSubjectRequire(body.getSubjectRequire());
                m.setDegree(body.getDegree());
                majorMapper.updateById(m);
            }
        }
        body.setId(id);
        body.setMajorId(exists.getMajorId());
        body.setCollegeId(exists.getCollegeId());
        collegeMajorMapper.updateById(body);
        return getById(id);
    }

    public void delete(Long id) {
        getById(id);
        collegeMajorMapper.deleteById(id);
    }
}
