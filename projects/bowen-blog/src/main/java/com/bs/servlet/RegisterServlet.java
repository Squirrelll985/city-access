package com.bs.servlet;

import com.bs.entity.User;
import com.bs.service.ServiceException;
import com.bs.service.UserService;
import com.bs.service.impl.UserServiceImpl;
import com.bs.util.DateUtil;
import com.bs.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Date;

/**
 * 注册控制器：仅普通用户可自行注册，管理员账号只能由管理员添加。
 */
@WebServlet(name = "RegisterServlet", urlPatterns = {"/register"})
public class RegisterServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = WebUtil.trim(request.getParameter("username"));
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");
        String realName = WebUtil.trim(request.getParameter("realName"));
        String sex = WebUtil.trim(request.getParameter("sex"));
        String birthdayText = WebUtil.trim(request.getParameter("birthday"));
        String phone = WebUtil.trim(request.getParameter("phone"));
        String email = WebUtil.trim(request.getParameter("email"));
        String wechat = WebUtil.trim(request.getParameter("wechat"));
        String description = WebUtil.trim(request.getParameter("description"));

        User user = new User();
        user.setUsername(username);
        user.setRealName(realName);
        user.setSex(sex);
        user.setPhone(phone);
        user.setEmail(email);
        user.setWechat(wechat);
        user.setDescription(description);

        Date birthday = DateUtil.parseDate(birthdayText);
        user.setBirthday(birthday);

        if (!WebUtil.isValidUsername(username)) {
            forwardError(request, response, user, "登录名需为3-20位字母、数字或下划线");
            return;
        }
        if (!WebUtil.isValidPassword(password)) {
            forwardError(request, response, user, "密码需为6-20位且不能包含空格");
            return;
        }
        if (password == null || !password.equals(confirmPassword)) {
            forwardError(request, response, user, "两次输入的密码不一致");
            return;
        }
        if (birthday == null) {
            forwardError(request, response, user, "请选择出生日期");
            return;
        }
        if (!WebUtil.isValidPhone(phone)) {
            forwardError(request, response, user, "请输入正确的11位手机号码");
            return;
        }
        if (!WebUtil.isValidEmail(email)) {
            forwardError(request, response, user, "请输入正确的电子邮箱");
            return;
        }

        try {
            userService.register(user, password);
            WebUtil.flash(request.getSession(), "注册成功，请使用新账号登录", false);
            response.sendRedirect(request.getContextPath() + "/login.jsp");
        } catch (ServiceException e) {
            forwardError(request, response, user, e.getMessage());
        } catch (RuntimeException e) {
            forwardError(request, response, user, "注册失败，请稍后重试");
        }
    }

    /** 校验失败时回到注册页并保留已填写内容 */
    private void forwardError(HttpServletRequest request, HttpServletResponse response, User user, String message)
            throws ServletException, IOException {
        request.setAttribute("error", message);
        request.setAttribute("formUser", user);
        request.getRequestDispatcher("/register.jsp").forward(request, response);
    }
}
