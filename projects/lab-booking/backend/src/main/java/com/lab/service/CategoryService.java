package com.lab.service;

import com.lab.dto.CategoryDTO;
import com.lab.entity.DeviceCategory;

import java.util.List;

/**
 * 设备分类服务
 */
public interface CategoryService {

    /** 全部分类，按 sort 升序 */
    List<DeviceCategory> list();

    /** 新增分类 */
    DeviceCategory create(CategoryDTO dto);

    /** 修改分类 */
    DeviceCategory update(Long id, CategoryDTO dto);

    /** 删除分类（分类下有设备时报错） */
    void delete(Long id);
}
