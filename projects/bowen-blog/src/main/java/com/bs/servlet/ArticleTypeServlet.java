package com.bs.servlet;

import com.bs.entity.ArticleType;
import com.bs.entity.User;
import com.bs.service.ArticleTypeService;
import com.bs.service.ServiceException;
import com.bs.service.impl.ArticleTypeServiceImpl;
import com.bs.util.SessionUtil;
import com.bs.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 文章类型控制器：个人类型的新增、修改、删除与列表。
 */
@WebServlet(name = "ArticleTypeServlet", urlPatterns = {"/type"})
public class ArticleTypeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ArticleTypeService articleTypeService = new ArticleTypeServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User loginUser = SessionUtil.getLoginUser(request);
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        String action = WebUtil.trim(request.getParameter("action"));
        if ("add".equals(action)) {
            request.getRequestDispatcher("/addType.jsp").forward(request, response);
            return;
        }
        if ("edit".equals(action)) {
            Integer id = WebUtil.toInteger(request.getParameter("id"));
            ArticleType type = id == null ? null : articleTypeService.findById(id);
            if (type == null || !type.getUserId().equals(loginUser.getId())) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            request.setAttribute("editType", type);
            request.getRequestDispatcher("/addType.jsp").forward(request, response);
            return;
        }
        showList(request, response, loginUser);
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
        if ("save".equals(action)) {
            addType(request, response, loginUser);
        } else if ("update".equals(action)) {
            updateType(request, response, loginUser);
        } else if ("delete".equals(action)) {
            deleteType(request, response, loginUser);
        } else {
            response.sendRedirect(request.getContextPath() + "/type");
        }
    }

    /** 类型列表页 */
    private void showList(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        List<ArticleType> types = articleTypeService.listByUser(loginUser.getId());
        request.setAttribute("types", types);
        request.getRequestDispatcher("/typeList.jsp").forward(request, response);
    }

    /** 新增类型 */
    private void addType(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        String name = WebUtil.trim(request.getParameter("name"));
        ArticleType type = new ArticleType();
        type.setName(name);
        try {
            articleTypeService.add(type, loginUser);
            WebUtil.flash(request.getSession(), "文章类型添加成功", false);
            response.sendRedirect(request.getContextPath() + "/type");
        } catch (ServiceException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("inputName", name);
            request.getRequestDispatcher("/addType.jsp").forward(request, response);
        }
    }

    /** 修改类型 */
    private void updateType(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        String name = WebUtil.trim(request.getParameter("name"));
        try {
            articleTypeService.update(id == null ? 0 : id, name, loginUser);
            WebUtil.flash(request.getSession(), "文章类型修改成功", false);
            response.sendRedirect(request.getContextPath() + "/type");
        } catch (ServiceException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("inputName", name);
            ArticleType editType = new ArticleType();
            editType.setId(id);
            editType.setName(name);
            request.setAttribute("editType", editType);
            request.getRequestDispatcher("/addType.jsp").forward(request, response);
        }
    }

    /** 删除类型，已被文章使用时服务层会拒绝 */
    private void deleteType(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        try {
            articleTypeService.delete(id == null ? 0 : id, loginUser);
            WebUtil.flash(request.getSession(), "文章类型已删除", false);
        } catch (ServiceException e) {
            WebUtil.flash(request.getSession(), e.getMessage(), true);
        }
        response.sendRedirect(request.getContextPath() + "/type");
    }
}
