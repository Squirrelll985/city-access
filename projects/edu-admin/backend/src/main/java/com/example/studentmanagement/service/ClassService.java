package com.example.studentmanagement.service;

import com.example.studentmanagement.dto.ClassRequest;
import com.example.studentmanagement.entity.SchoolClass;
import com.example.studentmanagement.mapper.ClassMapper;
import com.example.studentmanagement.mapper.StudentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClassService {

    private final ClassMapper classMapper;
    private final StudentMapper studentMapper;

    public ClassService(ClassMapper classMapper, StudentMapper studentMapper) {
        this.classMapper = classMapper;
        this.studentMapper = studentMapper;
    }

    public List<SchoolClass> list(String keyword) {
        return classMapper.findAll(keyword == null ? "" : keyword.trim());
    }

    public SchoolClass get(Long id) {
        SchoolClass schoolClass = classMapper.findById(id);
        if (schoolClass == null) throw new IllegalArgumentException("班级不存在");
        return schoolClass;
    }

    @Transactional
    public SchoolClass create(ClassRequest request) {
        validate(request, null);
        SchoolClass schoolClass = convert(request);
        classMapper.insert(schoolClass);
        return classMapper.findById(schoolClass.getId());
    }

    @Transactional
    public SchoolClass update(Long id, ClassRequest request) {
        get(id);
        validate(request, id);
        SchoolClass schoolClass = convert(request);
        schoolClass.setId(id);
        classMapper.update(schoolClass);
        return classMapper.findById(id);
    }

    @Transactional
    public void delete(Long id) {
        get(id);
        long count = classMapper.countStudents(id);
        if (count > 0) {
            throw new IllegalArgumentException("该班级下还有 " + count + " 名学生，请先调整学生班级");
        }
        classMapper.deleteById(id);
    }

    private void validate(ClassRequest request, Long excludeId) {
        SchoolClass sameNo = classMapper.findByClassNo(request.getClassNo().trim());
        if (sameNo != null && !sameNo.getId().equals(excludeId)) {
            throw new IllegalArgumentException("班级编号 " + request.getClassNo() + " 已存在");
        }
    }

    private SchoolClass convert(ClassRequest request) {
        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setClassNo(request.getClassNo().trim());
        schoolClass.setClassName(request.getClassName().trim());
        schoolClass.setGradeYear(request.getGradeYear());
        schoolClass.setMajor(request.getMajor().trim());
        schoolClass.setHeadTeacher(request.getHeadTeacher());
        schoolClass.setRemark(request.getRemark());
        return schoolClass;
    }
}
