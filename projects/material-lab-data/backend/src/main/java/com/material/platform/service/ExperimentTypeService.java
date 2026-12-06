package com.material.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.BusinessException;
import com.material.platform.entity.ExpDataFieldTemplate;
import com.material.platform.entity.ExpExperimentType;
import com.material.platform.mapper.ExpDataFieldTemplateMapper;
import com.material.platform.mapper.ExpExperimentTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExperimentTypeService {

    private final ExpExperimentTypeMapper typeMapper;
    private final ExpDataFieldTemplateMapper templateMapper;

    public Page<ExpExperimentType> page(int current, int size, String keyword) {
        LambdaQueryWrapper<ExpExperimentType> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(ExpExperimentType::getTypeName, keyword)
                    .or().like(ExpExperimentType::getTypeCode, keyword));
        }
        q.orderByDesc(ExpExperimentType::getCreateTime);
        return typeMapper.selectPage(new Page<>(current, size), q);
    }

    public List<ExpExperimentType> listEnabled() {
        return typeMapper.selectList(new LambdaQueryWrapper<ExpExperimentType>()
                .eq(ExpExperimentType::getStatus, 1)
                .orderByAsc(ExpExperimentType::getId));
    }

    public ExpExperimentType getById(Long id) {
        return typeMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(ExpExperimentType entity) {
        if (entity.getId() == null) {
            if (typeMapper.selectCount(new LambdaQueryWrapper<ExpExperimentType>()
                    .eq(ExpExperimentType::getTypeCode, entity.getTypeCode())) > 0) {
                throw new BusinessException("类型编码已存在");
            }
            entity.setStatus(entity.getStatus() != null ? entity.getStatus() : 1);
            typeMapper.insert(entity);
        } else {
            typeMapper.updateById(entity);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        templateMapper.delete(new LambdaQueryWrapper<ExpDataFieldTemplate>()
                .eq(ExpDataFieldTemplate::getExperimentTypeId, id));
        typeMapper.deleteById(id);
    }

    public List<ExpDataFieldTemplate> listTemplates(Long experimentTypeId) {
        return templateMapper.selectList(new LambdaQueryWrapper<ExpDataFieldTemplate>()
                .eq(ExpDataFieldTemplate::getExperimentTypeId, experimentTypeId)
                .orderByAsc(ExpDataFieldTemplate::getSortOrder));
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveTemplates(Long experimentTypeId, List<ExpDataFieldTemplate> list) {
        templateMapper.delete(new LambdaQueryWrapper<ExpDataFieldTemplate>()
                .eq(ExpDataFieldTemplate::getExperimentTypeId, experimentTypeId));
        if (list == null) {
            return;
        }
        int order = 0;
        for (ExpDataFieldTemplate t : list) {
            t.setId(null);
            t.setExperimentTypeId(experimentTypeId);
            if (t.getSortOrder() == null) {
                t.setSortOrder(order++);
            }
            templateMapper.insert(t);
        }
    }
}
