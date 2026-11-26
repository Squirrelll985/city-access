package com.example.sims.service;

import com.example.sims.common.BusinessException;
import com.example.sims.dto.LoginDTO;
import com.example.sims.dto.PasswordDTO;
import com.example.sims.dto.RegisterDTO;
import com.example.sims.entity.Student;
import com.example.sims.entity.SysUser;
import com.example.sims.mapper.StudentMapper;
import com.example.sims.mapper.SysUserMapper;
import com.example.sims.util.PasswordUtil;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 登录、注册、密码修改等账号相关业务
 */
@Service
public class AuthService {

    /** 学生账号默认密码（管理员新增学生时自动创建账号使用） */
    public static final String DEFAULT_PASSWORD = "123456";

    private final SysUserMapper userMapper;
    private final StudentMapper studentMapper;

    public AuthService(SysUserMapper userMapper, StudentMapper studentMapper) {
        this.userMapper = userMapper;
        this.studentMapper = studentMapper;
    }

    /**
     * 登录校验
     * <p>
     * 校验顺序：账号是否存在 -> 账号是否被禁用 -> 密码是否正确。
     * 提示信息统一为"账号或密码错误"，避免暴露账号是否存在。
     */
    public SysUser login(LoginDTO dto, HttpSession session) {
        SysUser user = userMapper.findByUsername(dto.getUsername().trim());
        if (user == null) {
            throw new BusinessException("账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }
        if (!PasswordUtil.matches(dto.getPassword(), user.getSalt(), user.getPassword())) {
            throw new BusinessException("账号或密码错误");
        }
        LocalDateTime now = LocalDateTime.now();
        userMapper.updateLastLogin(user.getId(), now);

        // 放入 Session 前清除密码信息，避免泄露
        user.setPassword(null);
        user.setSalt(null);
        user.setLastLoginTime(now);
        session.setAttribute("loginUser", user);
        return user;
    }

    /**
     * 学生自助注册：校验学号与姓名是否匹配管理员录入的学生档案，通过后绑定账号
     */
    @Transactional
    public void register(RegisterDTO dto) {
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("两次输入的密码不一致");
        }
        Student student = studentMapper.findByStudentNo(dto.getStudentNo().trim());
        if (student == null) {
            throw new BusinessException("学号不存在，请先联系管理员录入学生信息");
        }
        if (!student.getName().equals(dto.getName().trim())) {
            throw new BusinessException("学号与姓名不匹配，请核对后重新输入");
        }
        if (userMapper.findByUsername(student.getStudentNo()) != null) {
            throw new BusinessException("该学号已注册过账号，请直接登录");
        }

        String salt = PasswordUtil.createSalt();
        SysUser user = new SysUser();
        user.setUsername(student.getStudentNo());
        user.setSalt(salt);
        user.setPassword(PasswordUtil.encrypt(dto.getPassword(), salt));
        user.setRole("student");
        user.setRealName(student.getName());
        user.setStudentId(student.getId());
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);
    }

    /** 退出登录，销毁会话 */
    public void logout(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
    }

    /** 修改当前登录用户的密码 */
    public void changePassword(Integer userId, PasswordDTO dto) {
        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("两次输入的新密码不一致");
        }
        if (dto.getOldPassword().equals(dto.getNewPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        SysUser user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if (!PasswordUtil.matches(dto.getOldPassword(), user.getSalt(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        String salt = PasswordUtil.createSalt();
        userMapper.updatePassword(userId, PasswordUtil.encrypt(dto.getNewPassword(), salt), salt);
    }
}
