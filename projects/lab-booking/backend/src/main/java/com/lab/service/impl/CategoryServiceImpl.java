package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.common.BizException;
import com.lab.dto.CategoryDTO;
import com.lab.entity.DeviceCategory;
import com.lab.mapper.DeviceCategoryMapper;
import com.lab.mapper.DeviceMapper;
import com.lab.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 设备分类实现
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final DeviceCategoryMapper categoryMapper;
    private final DeviceMapper deviceMapper;

    @Override
    public List<DeviceCategory> list() {
        return categoryMapper.selectList(new LambdaQueryWrapper<DeviceCategory>()
                .orderByAsc(DeviceCategory::getSort)
                .orderByAsc(DeviceCategory::getId));
    }

    @Override
    public DeviceCategory create(CategoryDTO dto) {
        checkNameUnique(dto.getName(), null);
        DeviceCategory category = new DeviceCategory();
        category.setName(dto.getName());
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        categoryMapper.insert(category);
        return categoryMapper.selectById(category.getId());
    }

    @Override
    public DeviceCategory update(Long id, CategoryDTO dto) {
        DeviceCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BizException("分类不存在");
        }
        checkNameUnique(dto.getName(), id);
        DeviceCategory update = new DeviceCategory();
        update.setId(id);
        update.setName(dto.getName());
        update.setSort(dto.getSort() == null ? category.getSort() : dto.getSort());
        categoryMapper.updateById(update);
        return categoryMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        DeviceCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BizException("分类不存在");
        }
        // 分类下还有设备时禁止删除（数据库也有外键约束，这里给出友好提示）
        long deviceCount = deviceMapper.countByCategoryId(id);
        if (deviceCount > 0) {
            throw new BizException("该分类下存在设备，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    /** 分类名称唯一校验 */
    private void checkNameUnique(String name, Long excludeId) {
        LambdaQueryWrapper<DeviceCategory> wrapper = new LambdaQueryWrapper<DeviceCategory>()
                .eq(DeviceCategory::getName, name);
        if (excludeId != null) {
            wrapper.ne(DeviceCategory::getId, excludeId);
        }
        Long count = categoryMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BizException("分类名称已存在");
        }
    }
}
