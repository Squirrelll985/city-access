package com.bs.service.impl;

import com.bs.dao.OperateLogDao;
import com.bs.dao.UserDao;
import com.bs.dao.impl.OperateLogDaoImpl;
import com.bs.dao.impl.UserDaoImpl;
import com.bs.entity.OperateLog;
import com.bs.entity.User;
import com.bs.service.ServiceException;
import com.bs.service.UserService;
import com.bs.util.DateUtil;
import com.bs.util.PageBean;
import com.bs.util.PasswordUtil;
import com.bs.util.WebUtil;

import java.sql.Timestamp;
import java.util.List;

/**
 * 用户业务实现：负责登录校验、注册、资料维护以及管理员对用户的管理。
 */
public class UserServiceImpl implements UserService {

    private final UserDao userDao = new UserDaoImpl();
    private final OperateLogDao operateLogDao = new OperateLogDaoImpl();

    @Override
    public User login(String username, String password) {
        if (WebUtil.isBlank(username) || WebUtil.isBlank(password)) {
            throw new ServiceException("请输入登录名和密码");
        }
        User user = userDao.findByUsername(username.trim());
        if (user == null) {
            throw new ServiceException("登录名或密码错误");
        }
        if (!user.isEnabled()) {
            throw new ServiceException("该账号已被禁用，请联系管理员");
        }
        if (!PasswordUtil.matches(password, user.getSalt(), user.getPassword())) {
            throw new ServiceException("登录名或密码错误");
        }
        return user;
    }

    @Override
    public void register(User user, String rawPassword) {
        validateProfile(user);
        if (!WebUtil.isValidPassword(rawPassword)) {
            throw new ServiceException("密码需为6-20位且不能包含空格");
        }
        String username = WebUtil.trim(user.getUsername());
        if (!WebUtil.isValidUsername(username)) {
            throw new ServiceException("登录名需为3-20位字母、数字或下划线");
        }
        if (userDao.existsUsername(username)) {
            throw new ServiceException("该登录名已被占用，请更换");
        }
        user.setUsername(username);
        String salt = PasswordUtil.newSalt();
        user.setSalt(salt);
        user.setPassword(PasswordUtil.encrypt(rawPassword, salt));
        user.setRole("USER");
        user.setStatus(1);
        Timestamp now = DateUtil.now();
        user.setRegDate(now);
        user.setLastModifyDate(now);
        userDao.insert(user);
    }

    @Override
    public User findById(int id) {
        return userDao.findById(id);
    }

    @Override
    public void updateInfo(User user) {
        User existing = userDao.findById(user.getId());
        if (existing == null) {
            throw new ServiceException("用户不存在");
        }
        validateProfile(user);
        existing.setRealName(WebUtil.trim(user.getRealName()));
        existing.setSex(user.getSex());
        existing.setBirthday(user.getBirthday());
        existing.setPhone(WebUtil.trim(user.getPhone()));
        existing.setEmail(WebUtil.trim(user.getEmail()));
        existing.setWechat(WebUtil.trim(user.getWechat()));
        existing.setDescription(WebUtil.trim(user.getDescription()));
        existing.setLastModifyDate(DateUtil.now());
        if (user.getAvatar() != null) {
            existing.setAvatar(user.getAvatar());
        }
        userDao.update(existing);
    }

    @Override
    public void changePassword(int userId, String oldPassword, String newPassword) {
        User user = userDao.findById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        if (!PasswordUtil.matches(oldPassword, user.getSalt(), user.getPassword())) {
            throw new ServiceException("原密码不正确");
        }
        if (!WebUtil.isValidPassword(newPassword)) {
            throw new ServiceException("新密码需为6-20位且不能包含空格");
        }
        if (oldPassword.equals(newPassword)) {
            throw new ServiceException("新密码不能与原密码相同");
        }
        String salt = PasswordUtil.newSalt();
        userDao.updatePassword(userId, PasswordUtil.encrypt(newPassword, salt), salt);
    }

    @Override
    public PageBean<User> listUsers(String keyword, String role, int pageNo, int pageSize) {
        int size = pageSize <= 0 ? PageBean.DEFAULT_PAGE_SIZE : pageSize;
        String kw = WebUtil.trim(keyword);
        String roleFilter = WebUtil.trim(role);
        int total = userDao.count(kw, roleFilter);
        int page = Math.max(pageNo, 1);
        PageBean<User> bean = new PageBean<User>(page, size, total, null);
        List<User> users = userDao.findPage(kw, roleFilter, bean.getStartIndex(), size);
        bean.setList(users);
        return bean;
    }

    @Override
    public List<User> searchUsers(String keyword) {
        return userDao.searchByKeyword(WebUtil.trim(keyword), 50);
    }

    @Override
    public void addUser(User user, String rawPassword, User operator) {
        validateProfile(user);
        if (!WebUtil.isValidPassword(rawPassword)) {
            throw new ServiceException("密码需为6-20位且不能包含空格");
        }
        String username = WebUtil.trim(user.getUsername());
        if (!WebUtil.isValidUsername(username)) {
            throw new ServiceException("登录名需为3-20位字母、数字或下划线");
        }
        if (userDao.existsUsername(username)) {
            throw new ServiceException("该登录名已被占用，请更换");
        }
        if (!"ADMIN".equals(user.getRole()) && !"USER".equals(user.getRole())) {
            throw new ServiceException("用户角色不合法");
        }
        user.setUsername(username);
        String salt = PasswordUtil.newSalt();
        user.setSalt(salt);
        user.setPassword(PasswordUtil.encrypt(rawPassword, salt));
        user.setStatus(1);
        Timestamp now = DateUtil.now();
        user.setRegDate(now);
        user.setLastModifyDate(now);
        userDao.insert(user);
        writeLog(operator, user, "新增用户", "管理员新增" + ("ADMIN".equals(user.getRole()) ? "管理员" : "普通用户") + "：" + username);
    }

    @Override
    public void updateUserByAdmin(User user, User operator) {
        User target = userDao.findById(user.getId());
        if (target == null) {
            throw new ServiceException("用户不存在");
        }
        validateProfile(user);
        target.setRealName(WebUtil.trim(user.getRealName()));
        target.setSex(user.getSex());
        target.setBirthday(user.getBirthday());
        target.setPhone(WebUtil.trim(user.getPhone()));
        target.setEmail(WebUtil.trim(user.getEmail()));
        target.setWechat(WebUtil.trim(user.getWechat()));
        target.setDescription(WebUtil.trim(user.getDescription()));
        target.setLastModifyDate(DateUtil.now());
        userDao.update(target);
        writeLog(operator, target, "修改用户", "管理员修改用户资料：" + target.getUsername());
    }

    @Override
    public void resetPassword(int targetUserId, String newPassword, User operator) {
        User target = userDao.findById(targetUserId);
        if (target == null) {
            throw new ServiceException("用户不存在");
        }
        if (!WebUtil.isValidPassword(newPassword)) {
            throw new ServiceException("新密码需为6-20位且不能包含空格");
        }
        String salt = PasswordUtil.newSalt();
        userDao.updatePassword(targetUserId, PasswordUtil.encrypt(newPassword, salt), salt);
        writeLog(operator, target, "重置密码", "管理员重置密码：" + target.getUsername());
    }

    @Override
    public void changeStatus(int targetUserId, int status, User operator) {
        User target = userDao.findById(targetUserId);
        if (target == null) {
            throw new ServiceException("用户不存在");
        }
        if (operator != null && operator.getId().equals(target.getId()) && status == 0) {
            throw new ServiceException("不能禁用当前登录的管理员账号");
        }
        if (status != 0 && status != 1) {
            throw new ServiceException("用户状态不合法");
        }
        userDao.updateStatus(targetUserId, status);
        writeLog(operator, target, status == 1 ? "启用用户" : "禁用用户",
                "管理员" + (status == 1 ? "启用" : "禁用") + "用户：" + target.getUsername());
    }

    @Override
    public int countUsers() {
        return userDao.countAll();
    }

    /** 校验用户资料字段，供注册与资料修改复用 */
    private void validateProfile(User user) {
        if (user == null) {
            throw new ServiceException("用户信息不能为空");
        }
        if (!WebUtil.isValidRealName(WebUtil.trim(user.getRealName()))) {
            throw new ServiceException("姓名需为2-20位中文或字母");
        }
        if (!"男".equals(user.getSex()) && !"女".equals(user.getSex())) {
            throw new ServiceException("请选择性别");
        }
        if (user.getBirthday() == null) {
            throw new ServiceException("请选择出生日期");
        }
        if (!WebUtil.isValidPhone(WebUtil.trim(user.getPhone()))) {
            throw new ServiceException("请输入正确的11位手机号码");
        }
        if (!WebUtil.isValidEmail(WebUtil.trim(user.getEmail()))) {
            throw new ServiceException("请输入正确的电子邮箱");
        }
        String wechat = WebUtil.trim(user.getWechat());
        if (!wechat.isEmpty() && !WebUtil.isValidWechat(wechat)) {
            throw new ServiceException("微信号需以字母开头，长度5-20位");
        }
        String description = WebUtil.trim(user.getDescription());
        if (description.isEmpty()) {
            throw new ServiceException("请填写个人描述");
        }
        if (description.length() > 200) {
            throw new ServiceException("个人描述不能超过200字");
        }
        user.setRealName(WebUtil.trim(user.getRealName()));
        user.setPhone(WebUtil.trim(user.getPhone()));
        user.setEmail(WebUtil.trim(user.getEmail()));
        user.setWechat(wechat);
        user.setDescription(description);
    }

    /** 写入管理员操作日志 */
    private void writeLog(User operator, User target, String type, String remark) {
        if (operator == null) {
            return;
        }
        OperateLog log = new OperateLog();
        log.setOperatorId(operator.getId());
        log.setTargetUserId(target == null ? null : target.getId());
        log.setOperateType(type);
        log.setOperateTime(DateUtil.now());
        log.setRemark(remark);
        operateLogDao.insert(log);
    }
}
