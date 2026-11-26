package com.bs.servlet;

import com.bs.entity.LoginLog;
import com.bs.entity.OperateLog;
import com.bs.entity.User;
import com.bs.service.LogService;
import com.bs.service.impl.LogServiceImpl;
import com.bs.util.PageBean;
import com.bs.util.SessionUtil;
import com.bs.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 日志控制器：管理员查询登录日志与操作日志。
 */
@WebServlet(name = "LogServlet", urlPatterns = {"/log"})
public class LogServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final LogService logService = new LogServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User loginUser = SessionUtil.getLoginUser(request);
        if (loginUser == null || !loginUser.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String tab = WebUtil.trim(request.getParameter("action"));
        if (!"operate".equals(tab)) {
            tab = "login";
        }
        String keyword = WebUtil.trim(request.getParameter("keyword"));
        int pageNo = WebUtil.toInt(request.getParameter("pageNo"), 1);

        PageBean<LoginLog> loginPage = logService.loginLogPage(keyword, pageNo, 10);
        PageBean<OperateLog> operatePage = null;
        if ("operate".equals(tab)) {
            operatePage = logService.operateLogPage(keyword, pageNo, 10);
        }

        request.setAttribute("tab", tab);
        request.setAttribute("keyword", keyword);
        request.setAttribute("loginPage", loginPage);
        request.setAttribute("operatePage", operatePage);
        request.getRequestDispatcher("/adminLog.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        doGet(request, response);
    }
}
