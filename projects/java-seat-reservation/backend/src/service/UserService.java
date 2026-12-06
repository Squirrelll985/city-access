package service;

import dao.UserDao;
import model.User;
import util.Md5Util;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户服务层
 * 处理注册、登录、个人信息管理
 */
public class UserService {

    private final UserDao userDao = new UserDao();

    /** 学生注册 */
    public Map<String, Object> register(String username, String password, String name, String phone) throws SQLException {
        if (username == null || username.isBlank()) throw new RuntimeException("学号不能为空");
        if (password == null || password.isBlank()) throw new RuntimeException("密码不能为空");
        if (name == null || name.isBlank()) throw new RuntimeException("姓名不能为空");

        if (userDao.findByUsername(username) != null) {
            throw new RuntimeException("该学号已被注册");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(Md5Util.md5(password));
        user.setName(name);
        user.setPhone(phone);
        user.setRole("STUDENT");

        if (!userDao.insert(user)) {
            throw new RuntimeException("注册失败");
        }
        return Map.of("message", "注册成功");
    }

    /** 用户登录 */
    public Map<String, Object> login(String username, String password, String role) throws SQLException {
        User user = userDao.findByUsername(username);
        if (user == null) {
            throw new RuntimeException("账号不存在");
        }
        if (!user.getPassword().equals(Md5Util.md5(password))) {
            throw new RuntimeException("密码错误");
        }
        if (!user.getRole().equals(role)) {
            throw new RuntimeException("角色不匹配，请选择正确的登录身份");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("name", user.getName());
        result.put("phone", user.getPhone());
        result.put("role", user.getRole());
        return result;
    }

    /** 获取个人信息 */
    public Map<String, Object> getProfile(int userId) throws SQLException {
        User user = userDao.findById(userId);
        if (user == null) throw new RuntimeException("用户不存在");

        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("name", user.getName());
        result.put("phone", user.getPhone());
        return result;
    }

    /** 更新个人信息 */
    public void updateProfile(int userId, String name, String phone) throws SQLException {
        if (name == null || name.isBlank()) throw new RuntimeException("姓名不能为空");
        if (!userDao.update(userId, name, phone)) {
            throw new RuntimeException("更新失败");
        }
    }
}
