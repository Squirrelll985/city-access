package com.bs.servlet;

import com.bs.entity.User;
import com.bs.service.LogService;
import com.bs.service.ServiceException;
import com.bs.service.UserService;
import com.bs.service.impl.LogServiceImpl;
import com.bs.service.impl.UserServiceImpl;
import com.bs.util.CaptchaUtil;
import com.bs.util.SessionUtil;
import com.bs.util.WebUtil;

import javax.imageio.ImageIO;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * 登录控制器：负责验证码生成、登录校验、登录日志记录与退出登录。
 */
@WebServlet(name = "LoginServlet", urlPatterns = {"/login"})
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final UserService userService = new UserServiceImpl();
    private final LogService logService = new LogServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = WebUtil.trim(request.getParameter("action"));
        if ("captcha".equals(action)) {
            writeCaptcha(request, response);
            return;
        }
        if ("logout".equals(action)) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            response.sendRedirect(request.getContextPath() + "/index.jsp");
            return;
        }
        if ("current".equals(action)) {
            User current = SessionUtil.getLoginUser(request);
            if (current == null) {
                writeJson(response, 401, "尚未登录", null);
            } else {
                writeJson(response, 0, "ok", current);
            }
            return;
        }
        if (SessionUtil.isLogin(request)) {
            User user = SessionUtil.getLoginUser(request);
            response.sendRedirect(request.getContextPath()
                    + (user.isAdmin() ? "/adminUser" : "/article?action=home"));
            return;
        }
        request.getRequestDispatcher("/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = WebUtil.trim(request.getParameter("username"));
        String password = request.getParameter("password");
        String captcha = WebUtil.trim(request.getParameter("captcha"));
        boolean json = "json".equalsIgnoreCase(request.getParameter("format"));

        HttpSession session = request.getSession();
        Object expected = session.getAttribute("captchaCode");
        session.removeAttribute("captchaCode");

        if (expected == null || !expected.toString().equalsIgnoreCase(captcha)) {
            fail(request, response, username, "验证码错误或已过期", json);
            return;
        }

        try {
            User user = userService.login(username, password);
            request.changeSessionId();
            SessionUtil.setLoginUser(request, user);
            logService.recordLogin(username, user.getId(), WebUtil.getIp(request), true, "登录成功");

            if (json) {
                writeJson(response, 0, "登录成功", user);
                return;
            }
            String from = request.getParameter("from");
            String contextPath = request.getContextPath();
            if (from != null && from.startsWith(contextPath + "/") && from.indexOf("//") < 0) {
                response.sendRedirect(from);
            } else {
                response.sendRedirect(contextPath + (user.isAdmin() ? "/adminUser" : "/article?action=home"));
            }
        } catch (ServiceException e) {
            logService.recordLogin(username, null, WebUtil.getIp(request), false, e.getMessage());
            fail(request, response, username, e.getMessage(), json);
        }
    }

    /** 登录失败处理 */
    private void fail(HttpServletRequest request, HttpServletResponse response, String username,
                      String message, boolean json) throws ServletException, IOException {
        if (json) {
            writeJson(response, 1, message, null);
            return;
        }
        request.setAttribute("error", message);
        request.setAttribute("username", username);
        request.getRequestDispatcher("/login.jsp").forward(request, response);
    }

    /** 输出验证码图片 */
    private void writeCaptcha(HttpServletRequest request, HttpServletResponse response) throws IOException {
        CaptchaUtil.Captcha captcha = CaptchaUtil.generate(110, 40);
        request.getSession().setAttribute("captchaCode", captcha.getCode());
        response.setContentType("image/png");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setDateHeader("Expires", 0);
        ImageIO.write(captcha.getImage(), "png", response.getOutputStream());
    }

    /** 输出 JSON 响应，供前后端分离页面调用 */
    private void writeJson(HttpServletResponse response, int code, String message, User user)
            throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        StringBuilder json = new StringBuilder();
        json.append("{\"code\":").append(code).append(",\"msg\":\"").append(WebUtil.jsonEscape(message)).append("\"");
        if (user != null) {
            json.append(",\"data\":{")
                    .append("\"id\":").append(user.getId()).append(',')
                    .append("\"username\":\"").append(WebUtil.jsonEscape(user.getUsername())).append("\",")
                    .append("\"realName\":\"").append(WebUtil.jsonEscape(user.getRealName())).append("\",")
                    .append("\"role\":\"").append(WebUtil.jsonEscape(user.getRole())).append("\"");
            json.append("}");
        }
        json.append("}");
        PrintWriter writer = response.getWriter();
        writer.write(json.toString());
        writer.flush();
    }
}
