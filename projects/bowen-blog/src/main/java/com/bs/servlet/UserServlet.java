package com.bs.servlet;

import com.bs.entity.User;
import com.bs.service.ServiceException;
import com.bs.service.UserService;
import com.bs.service.impl.UserServiceImpl;
import com.bs.util.DateUtil;
import com.bs.util.SessionUtil;
import com.bs.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.File;
import java.io.IOException;
import java.sql.Date;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 个人中心控制器：查看与修改个人资料、修改密码、上传头像。
 */
@WebServlet(name = "UserServlet", urlPatterns = {"/user"})
@MultipartConfig(maxFileSize = 2 * 1024 * 1024, maxRequestSize = 3 * 1024 * 1024)
public class UserServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** 允许上传的头像扩展名 */
    private static final Set<String> IMAGE_EXTENSIONS =
            new HashSet<String>(Arrays.asList(".jpg", ".jpeg", ".png", ".gif"));

    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User loginUser = SessionUtil.getLoginUser(request);
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        String action = WebUtil.trim(request.getParameter("action"));
        if ("password".equals(action)) {
            request.getRequestDispatcher("/updatePwd.jsp").forward(request, response);
            return;
        }
        User fresh = userService.findById(loginUser.getId());
        SessionUtil.refreshLoginUser(request, fresh);
        request.setAttribute("profileUser", fresh);
        request.getRequestDispatcher("/userInfo.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User loginUser = SessionUtil.getLoginUser(request);
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        String action = WebUtil.trim(request.getParameter("action"));
        if ("password".equals(action)) {
            updatePassword(request, response, loginUser);
        } else if ("avatar".equals(action)) {
            uploadAvatar(request, response, loginUser);
        } else {
            updateInfo(request, response, loginUser);
        }
    }

    /** 修改个人资料 */
    private void updateInfo(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        String realName = WebUtil.trim(request.getParameter("realName"));
        String sex = WebUtil.trim(request.getParameter("sex"));
        String birthdayText = WebUtil.trim(request.getParameter("birthday"));
        String phone = WebUtil.trim(request.getParameter("phone"));
        String email = WebUtil.trim(request.getParameter("email"));
        String wechat = WebUtil.trim(request.getParameter("wechat"));
        String description = WebUtil.trim(request.getParameter("description"));

        Date birthday = DateUtil.parseDate(birthdayText);
        User form = new User();
        form.setId(loginUser.getId());
        form.setUsername(loginUser.getUsername());
        form.setRealName(realName);
        form.setSex(sex);
        form.setBirthday(birthday);
        form.setPhone(phone);
        form.setEmail(email);
        form.setWechat(wechat);
        form.setDescription(description);
        form.setAvatar(loginUser.getAvatar());
        form.setRole(loginUser.getRole());
        form.setStatus(loginUser.getStatus());
        form.setRegDate(loginUser.getRegDate());

        if (birthday == null) {
            request.setAttribute("error", "请选择出生日期");
            request.setAttribute("profileUser", form);
            request.getRequestDispatcher("/userInfo.jsp").forward(request, response);
            return;
        }
        try {
            userService.updateInfo(form);
            User fresh = userService.findById(loginUser.getId());
            SessionUtil.refreshLoginUser(request, fresh);
            WebUtil.flash(request.getSession(), "个人资料已保存", false);
            response.sendRedirect(request.getContextPath() + "/user?action=info");
        } catch (ServiceException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("profileUser", form);
            request.getRequestDispatcher("/userInfo.jsp").forward(request, response);
        }
    }

    /** 修改密码 */
    private void updatePassword(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        String oldPassword = request.getParameter("oldPassword");
        String newPassword = request.getParameter("newPassword");
        String confirmPassword = request.getParameter("confirmPassword");

        if (!WebUtil.isValidPassword(newPassword)) {
            request.setAttribute("error", "新密码需为6-20位且不能包含空格");
            request.getRequestDispatcher("/updatePwd.jsp").forward(request, response);
            return;
        }
        if (newPassword == null || !newPassword.equals(confirmPassword)) {
            request.setAttribute("error", "两次输入的新密码不一致");
            request.getRequestDispatcher("/updatePwd.jsp").forward(request, response);
            return;
        }
        try {
            userService.changePassword(loginUser.getId(), oldPassword, newPassword);
            request.getSession().invalidate();
            WebUtil.flash(request.getSession(true), "密码修改成功，请使用新密码重新登录", false);
            response.sendRedirect(request.getContextPath() + "/login.jsp");
        } catch (ServiceException e) {
            request.setAttribute("error", e.getMessage());
            request.getRequestDispatcher("/updatePwd.jsp").forward(request, response);
        }
    }

    /** 上传头像 */
    private void uploadAvatar(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        try {
            Part part = request.getPart("avatarFile");
            if (part == null || part.getSize() == 0) {
                WebUtil.flash(request.getSession(), "请选择要上传的头像图片", true);
                response.sendRedirect(request.getContextPath() + "/user?action=info");
                return;
            }
            if (part.getSize() > 2 * 1024 * 1024) {
                WebUtil.flash(request.getSession(), "头像图片不能超过 2MB", true);
                response.sendRedirect(request.getContextPath() + "/user?action=info");
                return;
            }
            String submitted = part.getSubmittedFileName();
            String extension = "";
            if (submitted != null && submitted.lastIndexOf('.') >= 0) {
                extension = submitted.substring(submitted.lastIndexOf('.')).toLowerCase();
            }
            if (!IMAGE_EXTENSIONS.contains(extension)) {
                WebUtil.flash(request.getSession(), "头像仅支持 jpg、jpeg、png、gif 格式", true);
                response.sendRedirect(request.getContextPath() + "/user?action=info");
                return;
            }
            String relativeDir = "uploads/avatars";
            String realDir = getServletContext().getRealPath("/" + relativeDir);
            File directory = new File(realDir);
            if (!directory.exists() && !directory.mkdirs()) {
                throw new IOException("无法创建头像目录");
            }
            String fileName = "u" + loginUser.getId() + "_" + System.currentTimeMillis() + extension;
            part.write(new File(directory, fileName).getAbsolutePath());

            User updated = new User();
            updated.setId(loginUser.getId());
            updated.setAvatar(relativeDir + "/" + fileName);
            userService.updateInfo(mergeProfile(loginUser, updated));

            User fresh = userService.findById(loginUser.getId());
            SessionUtil.refreshLoginUser(request, fresh);
            WebUtil.flash(request.getSession(), "头像上传成功", false);
        } catch (IllegalStateException e) {
            WebUtil.flash(request.getSession(), "上传的图片过大，请选择 2MB 以内的图片", true);
        } catch (IOException e) {
            WebUtil.flash(request.getSession(), "头像上传失败，请稍后重试", true);
        }
        response.sendRedirect(request.getContextPath() + "/user?action=info");
    }

    /** 用现有资料补齐表单对象，避免只修改头像时覆盖其他字段 */
    private User mergeProfile(User source, User changed) {
        changed.setRealName(source.getRealName());
        changed.setSex(source.getSex());
        changed.setBirthday(source.getBirthday());
        changed.setPhone(source.getPhone());
        changed.setEmail(source.getEmail());
        changed.setWechat(source.getWechat());
        changed.setDescription(source.getDescription());
        return changed;
    }
}
