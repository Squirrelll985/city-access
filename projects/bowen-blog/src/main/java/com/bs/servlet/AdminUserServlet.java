package com.bs.servlet;

import com.bs.entity.User;
import com.bs.service.ArticleService;
import com.bs.service.CommentService;
import com.bs.service.ServiceException;
import com.bs.service.UserService;
import com.bs.service.impl.ArticleServiceImpl;
import com.bs.service.impl.CommentServiceImpl;
import com.bs.service.impl.UserServiceImpl;
import com.bs.util.DateUtil;
import com.bs.util.PageBean;
import com.bs.util.SessionUtil;
import com.bs.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Date;
import java.util.List;

/**
 * 管理员用户管理控制器：检索、查看、添加、修改、重置密码、启用与禁用用户。
 */
@WebServlet(name = "AdminUserServlet", urlPatterns = {"/adminUser"})
public class AdminUserServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final UserService userService = new UserServiceImpl();
    private final ArticleService articleService = new ArticleServiceImpl();
    private final CommentService commentService = new CommentServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User loginUser = SessionUtil.getLoginUser(request);
        if (loginUser == null || !loginUser.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String action = WebUtil.trim(request.getParameter("action"));
        if (expectsJson(request)) {
            if ("add".equals(action)) {
                writeJson(response, 1, "请使用 POST 提交新增请求");
            } else {
                writeUserListJson(request, response);
            }
            return;
        }
        if ("edit".equals(action)) {
            Integer id = WebUtil.toInteger(request.getParameter("id"));
            request.setAttribute("editUser", id == null ? null : userService.findById(id));
        } else if ("add".equals(action)) {
            request.setAttribute("addMode", true);
        }
        loadList(request);
        request.getRequestDispatcher("/adminUser.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User loginUser = SessionUtil.getLoginUser(request);
        if (loginUser == null || !loginUser.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String action = WebUtil.trim(request.getParameter("action"));
        boolean json = expectsJson(request);

        if ("add".equals(action)) {
            handleAdd(request, response, loginUser, json);
        } else if ("update".equals(action)) {
            handleUpdate(request, response, loginUser, json);
        } else if ("resetPwd".equals(action)) {
            handleResetPassword(request, response, loginUser, json);
        } else if ("status".equals(action)) {
            handleStatus(request, response, loginUser, json);
        } else {
            response.sendRedirect(request.getContextPath() + "/adminUser");
        }
    }

    /** 加载用户列表与统计信息 */
    private void loadList(HttpServletRequest request) {
        String keyword = WebUtil.trim(request.getParameter("keyword"));
        String role = WebUtil.trim(request.getParameter("role"));
        int pageNo = WebUtil.toInt(request.getParameter("pageNo"), 1);
        PageBean<User> page = userService.listUsers(keyword, role, pageNo, 10);
        request.setAttribute("userPage", page);
        request.setAttribute("keyword", keyword);
        request.setAttribute("role", role);
        request.setAttribute("totalUsers", userService.countUsers());
        request.setAttribute("totalArticles", articleService.countAll());
        request.setAttribute("totalComments", commentService.adminPage(null, 1, 1).getTotal());
    }

    /** 新增用户 */
    private void handleAdd(HttpServletRequest request, HttpServletResponse response, User operator, boolean json)
            throws IOException {
        User user = buildUser(request);
        String password = request.getParameter("password");
        try {
            userService.addUser(user, password, operator);
            if (json) {
                writeJson(response, 0, "用户添加成功");
            } else {
                WebUtil.flash(request.getSession(), "用户添加成功", false);
                response.sendRedirect(request.getContextPath() + "/adminUser");
            }
        } catch (ServiceException e) {
            if (json) {
                writeJson(response, 1, e.getMessage());
            } else {
                WebUtil.flash(request.getSession(), e.getMessage(), true);
                response.sendRedirect(request.getContextPath() + "/adminUser?action=add");
            }
        }
    }

    /** 修改用户资料 */
    private void handleUpdate(HttpServletRequest request, HttpServletResponse response, User operator, boolean json)
            throws IOException {
        User user = buildUser(request);
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        user.setId(id);
        try {
            userService.updateUserByAdmin(user, operator);
            if (json) {
                writeJson(response, 0, "用户资料修改成功");
            } else {
                WebUtil.flash(request.getSession(), "用户资料修改成功", false);
                response.sendRedirect(request.getContextPath() + "/adminUser");
            }
        } catch (ServiceException e) {
            if (json) {
                writeJson(response, 1, e.getMessage());
            } else {
                WebUtil.flash(request.getSession(), e.getMessage(), true);
                response.sendRedirect(request.getContextPath() + "/adminUser?action=edit&id=" + id);
            }
        }
    }

    /** 重置用户密码 */
    private void handleResetPassword(HttpServletRequest request, HttpServletResponse response, User operator,
                                     boolean json) throws IOException {
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        String newPassword = request.getParameter("newPassword");
        try {
            userService.resetPassword(id == null ? 0 : id, newPassword, operator);
            if (json) {
                writeJson(response, 0, "密码重置成功");
            } else {
                WebUtil.flash(request.getSession(), "密码重置成功", false);
                response.sendRedirect(request.getContextPath() + "/adminUser");
            }
        } catch (ServiceException e) {
            if (json) {
                writeJson(response, 1, e.getMessage());
            } else {
                WebUtil.flash(request.getSession(), e.getMessage(), true);
                response.sendRedirect(request.getContextPath() + "/adminUser");
            }
        }
    }

    /** 启用或禁用用户 */
    private void handleStatus(HttpServletRequest request, HttpServletResponse response, User operator, boolean json)
            throws IOException {
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        Integer status = WebUtil.toInteger(request.getParameter("status"));
        try {
            userService.changeStatus(id == null ? 0 : id, status == null ? 1 : status, operator);
            if (json) {
                writeJson(response, 0, status != null && status == 0 ? "用户已禁用" : "用户已启用");
            } else {
                WebUtil.flash(request.getSession(), status != null && status == 0 ? "用户已禁用" : "用户已启用", false);
                response.sendRedirect(request.getContextPath() + "/adminUser");
            }
        } catch (ServiceException e) {
            if (json) {
                writeJson(response, 1, e.getMessage());
            } else {
                WebUtil.flash(request.getSession(), e.getMessage(), true);
                response.sendRedirect(request.getContextPath() + "/adminUser");
            }
        }
    }

    /** 从表单构造用户对象 */
    private User buildUser(HttpServletRequest request) {
        User user = new User();
        user.setUsername(WebUtil.trim(request.getParameter("username")));
        user.setRealName(WebUtil.trim(request.getParameter("realName")));
        user.setSex(WebUtil.trim(request.getParameter("sex")));
        Date birthday = DateUtil.parseDate(WebUtil.trim(request.getParameter("birthday")));
        user.setBirthday(birthday);
        user.setPhone(WebUtil.trim(request.getParameter("phone")));
        user.setEmail(WebUtil.trim(request.getParameter("email")));
        user.setWechat(WebUtil.trim(request.getParameter("wechat")));
        user.setDescription(WebUtil.trim(request.getParameter("description")));
        String role = WebUtil.trim(request.getParameter("role"));
        user.setRole(role.isEmpty() ? "USER" : role);
        return user;
    }

    /** 输出用户列表 JSON，供 Vue 前端调用 */
    private void writeUserListJson(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String keyword = WebUtil.trim(request.getParameter("keyword"));
        String role = WebUtil.trim(request.getParameter("role"));
        int pageNo = WebUtil.toInt(request.getParameter("pageNo"), 1);
        PageBean<User> page = userService.listUsers(keyword, role, pageNo, 10);

        StringBuilder json = new StringBuilder();
        json.append("{\"code\":0,\"msg\":\"ok\",\"data\":{")
                .append("\"total\":").append(page.getTotal()).append(',')
                .append("\"pageNo\":").append(page.getPageNo()).append(',')
                .append("\"pageSize\":").append(page.getPageSize()).append(',')
                .append("\"list\":[");
        List<User> users = page.getList();
        for (int i = 0; i < users.size(); i++) {
            User u = users.get(i);
            if (i > 0) {
                json.append(',');
            }
            json.append('{')
                    .append("\"id\":").append(u.getId()).append(',')
                    .append("\"username\":\"").append(WebUtil.jsonEscape(u.getUsername())).append("\",")
                    .append("\"realName\":\"").append(WebUtil.jsonEscape(u.getRealName())).append("\",")
                    .append("\"role\":\"").append(WebUtil.jsonEscape(u.getRole())).append("\",")
                    .append("\"status\":").append(u.getStatus()).append(',')
                    .append("\"phone\":\"").append(WebUtil.jsonEscape(u.getPhone())).append("\",")
                    .append("\"email\":\"").append(WebUtil.jsonEscape(u.getEmail())).append("\",")
                    .append("\"regDate\":\"").append(DateUtil.formatDate(u.getRegDate())).append("\"")
                    .append('}');
        }
        json.append("]}}");
        writeJson(response, json.toString());
    }

    private boolean expectsJson(HttpServletRequest request) {
        return "json".equalsIgnoreCase(request.getParameter("format"));
    }

    private void writeJson(HttpServletResponse response, int code, String message) throws IOException {
        writeJson(response, "{\"code\":" + code + ",\"msg\":\"" + WebUtil.jsonEscape(message) + "\"}");
    }

    private void writeJson(HttpServletResponse response, String json) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter writer = response.getWriter();
        writer.write(json);
        writer.flush();
    }
}
