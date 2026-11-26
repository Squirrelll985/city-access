package com.example.sims.service;

import com.example.sims.common.BusinessException;
import com.example.sims.common.PageResult;
import com.example.sims.entity.Clazz;
import com.example.sims.mapper.ClazzMapper;
import com.example.sims.mapper.StudentMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 班级信息业务
 */
@Service
public class ClazzService {

    private final ClazzMapper clazzMapper;
    private final StudentMapper studentMapper;

    public ClazzService(ClazzMapper clazzMapper, StudentMapper studentMapper) {
        this.clazzMapper = clazzMapper;
        this.studentMapper = studentMapper;
    }

    public PageResult<Clazz> page(String keyword, int page, int size) {
        int offset = (page - 1) * size;
        List<Clazz> list = clazzMapper.search(keyword, offset, size);
        long total = clazzMapper.countSearch(keyword);
        return new PageResult<>(total, list, page, size);
    }

    public List<Clazz> listAll() {
        return clazzMapper.findAll();
    }

    public Clazz getById(Integer id) {
        Clazz clazz = clazzMapper.findById(id);
        if (clazz == null) {
            throw new BusinessException("班级不存在或已被删除");
        }
        return clazz;
    }

    /** 新增班级，编号不能重复 */
    public void create(Clazz clazz) {
        if (clazzMapper.findByClassNo(clazz.getClassNo()) != null) {
            throw new BusinessException("班级编号已存在，请更换");
        }
        clazz.setCreateTime(LocalDateTime.now());
        clazzMapper.insert(clazz);
    }

    /** 修改班级信息 */
    public void update(Clazz clazz) {
        Clazz exist = getById(clazz.getId());
        Clazz sameNo = clazzMapper.findByClassNo(clazz.getClassNo());
        if (sameNo != null && !sameNo.getId().equals(clazz.getId())) {
            throw new BusinessException("班级编号已被其他班级使用");
        }
        if (exist.getClassNo() == null) {
            throw new BusinessException("班级信息有误");
        }
        clazzMapper.update(clazz);
    }

    /** 删除班级：如果班级下还有学生则不允许删除，保证数据完整性 */
    public void delete(Integer id) {
        getById(id);
        long count = studentMapper.countSearch(null, id, null, null);
        if (count > 0) {
            throw new BusinessException("该班级下还有 " + count + " 名学生，请先转移或删除学生后再删除班级");
        }
        clazzMapper.deleteById(id);
    }
}
