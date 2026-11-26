package com.example.sims.service;

import com.example.sims.common.BusinessException;
import com.example.sims.common.PageResult;
import com.example.sims.entity.Student;
import com.example.sims.entity.SysUser;
import com.example.sims.mapper.ClazzMapper;
import com.example.sims.mapper.ScoreMapper;
import com.example.sims.mapper.StudentMapper;
import com.example.sims.mapper.SysUserMapper;
import com.example.sims.util.PasswordUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 学生信息业务
 */
@Service
public class StudentService {

    private final StudentMapper studentMapper;
    private final ClazzMapper clazzMapper;
    private final ScoreMapper scoreMapper;
    private final SysUserMapper userMapper;

    public StudentService(StudentMapper studentMapper, ClazzMapper clazzMapper,
                          ScoreMapper scoreMapper, SysUserMapper userMapper) {
        this.studentMapper = studentMapper;
        this.clazzMapper = clazzMapper;
        this.scoreMapper = scoreMapper;
        this.userMapper = userMapper;
    }

    /** 条件分页查询 */
    public PageResult<Student> page(String keyword, Integer classId, String gender,
                                    Integer status, int page, int size) {
        int offset = (page - 1) * size;
        List<Student> list = studentMapper.search(keyword, classId, gender, status, offset, size);
        long total = studentMapper.countSearch(keyword, classId, gender, status);
        return new PageResult<>(total, list, page, size);
    }

    public Student getById(Integer id) {
        Student student = studentMapper.findById(id);
        if (student == null) {
            throw new BusinessException("学生信息不存在或已被删除");
        }
        return student;
    }

    public Student getByStudentNo(String studentNo) {
        return studentMapper.findByStudentNo(studentNo);
    }

    public List<Student> listByClass(Integer classId) {
        return studentMapper.findByClassId(classId);
    }

    /**
     * 新增学生
     * <p>
     * 业务规则：学号不能重复；班级必须存在；
     * 录入成功后自动为该学生创建一个登录账号（账号=学号，初始密码 123456），
     * 学生首次登录后可自行修改密码。
     */
    @Transactional
    public void create(Student student) {
        if (studentMapper.findByStudentNo(student.getStudentNo()) != null) {
            throw new BusinessException("学号 " + student.getStudentNo() + " 已存在，请检查后重新录入");
        }
        if (clazzMapper.findById(student.getClassId()) == null) {
            throw new BusinessException("所选班级不存在，请重新选择");
        }
        LocalDateTime now = LocalDateTime.now();
        student.setStatus(student.getStatus() == null ? 1 : student.getStatus());
        student.setCreateTime(now);
        student.setUpdateTime(now);
        studentMapper.insert(student);

        // 自动创建登录账号
        if (userMapper.findByUsername(student.getStudentNo()) == null) {
            String salt = PasswordUtil.createSalt();
            SysUser user = new SysUser();
            user.setUsername(student.getStudentNo());
            user.setSalt(salt);
            user.setPassword(PasswordUtil.encrypt(AuthService.DEFAULT_PASSWORD, salt));
            user.setRole("student");
            user.setRealName(student.getName());
            user.setStudentId(student.getId());
            user.setStatus(1);
            user.setCreateTime(now);
            userMapper.insert(user);
        }
    }

    /** 修改学生信息 */
    public void update(Student student) {
        getById(student.getId());
        Student sameNo = studentMapper.findByStudentNo(student.getStudentNo());
        if (sameNo != null && !sameNo.getId().equals(student.getId())) {
            throw new BusinessException("学号已被其他学生使用");
        }
        if (clazzMapper.findById(student.getClassId()) == null) {
            throw new BusinessException("所选班级不存在，请重新选择");
        }
        student.setUpdateTime(LocalDateTime.now());
        studentMapper.update(student);
    }

    /**
     * 删除学生
     * <p>
     * 由于学生与成绩、登录账号存在关联关系，这里先删除关联数据再删除学生，
     * 整个过程放在同一个事务中，避免出现"有成绩没学生"的脏数据。
     */
    @Transactional
    public void delete(Integer id) {
        getById(id);
        scoreMapper.deleteByStudentId(id);
        userMapper.deleteByStudentId(id);
        studentMapper.deleteById(id);
    }
}
