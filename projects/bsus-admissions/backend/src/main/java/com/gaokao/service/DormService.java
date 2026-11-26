package com.gaokao.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.BizException;
import com.gaokao.entity.University;
import com.gaokao.entity.UniversityDorm;
import com.gaokao.mapper.UniversityDormMapper;
import com.gaokao.mapper.UniversityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 院校宿舍房型业务
 */
@Service
@RequiredArgsConstructor
public class DormService {

    private final UniversityDormMapper dormMapper;
    private final UniversityMapper universityMapper;

    public List<UniversityDorm> listByUniversity(Long universityId) {
        List<UniversityDorm> list = dormMapper.selectList(Wrappers.<UniversityDorm>lambdaQuery()
                .eq(UniversityDorm::getUniversityId, universityId)
                .orderByAsc(UniversityDorm::getSortOrder)
                .orderByAsc(UniversityDorm::getId));
        fillNames(list);
        return list;
    }

    public List<UniversityDorm> page(Long universityId) {
        return listByUniversity(universityId);
    }

    public void fillNames(List<UniversityDorm> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        List<Long> ids = list.stream().map(UniversityDorm::getUniversityId).distinct().toList();
        Map<Long, String> names = universityMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(University::getId, University::getName, (a, b) -> a));
        list.forEach(d -> d.setUniversityName(names.get(d.getUniversityId())));
    }

    public UniversityDorm getById(Long id) {
        UniversityDorm dorm = dormMapper.selectById(id);
        if (dorm == null) {
            throw BizException.notFound("宿舍房型不存在");
        }
        return dorm;
    }

    public UniversityDorm create(UniversityDorm dorm) {
        checkUniversity(dorm.getUniversityId());
        dorm.setId(null);
        if (dorm.getStatus() == null) {
            dorm.setStatus(1);
        }
        if (dorm.getSortOrder() == null) {
            dorm.setSortOrder(0);
        }
        dormMapper.insert(dorm);
        return dorm;
    }

    public UniversityDorm update(Long id, UniversityDorm body) {
        getById(id);
        checkUniversity(body.getUniversityId());
        body.setId(id);
        dormMapper.updateById(body);
        return dormMapper.selectById(id);
    }

    public void delete(Long id) {
        getById(id);
        dormMapper.deleteById(id);
    }

    /** 某院校宿舍数量（删除院校时校验） */
    public long countByUniversity(Long universityId) {
        Long c = dormMapper.selectCount(
                Wrappers.<UniversityDorm>lambdaQuery().eq(UniversityDorm::getUniversityId, universityId));
        return c == null ? 0 : c;
    }

    private void checkUniversity(Long universityId) {
        if (universityId == null) {
            throw BizException.of("请选择院校");
        }
        if (universityMapper.selectById(universityId) == null) {
            throw BizException.of("院校不存在，请刷新后重试");
        }
    }

    /** 设施字符串规范化 */
    public static String normalize(String s) {
        if (!StringUtils.hasText(s)) {
            return null;
        }
        return String.join(",", s.split("[,，\\s]+")).trim();
    }
}
