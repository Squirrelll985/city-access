package com.bs.servlet;

import com.bs.entity.Article;
import com.bs.entity.ArticleType;
import com.bs.entity.User;
import com.bs.service.ArticleService;
import com.bs.service.ArticleTypeService;
import com.bs.service.CommentService;
import com.bs.service.ServiceException;
import com.bs.service.impl.ArticleServiceImpl;
import com.bs.service.impl.ArticleTypeServiceImpl;
import com.bs.service.impl.CommentServiceImpl;
import com.bs.util.PageBean;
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
 * 文章控制器：文章详情、个人主页、发表、修改与删除。
 */
@WebServlet(name = "ArticleServlet", urlPatterns = {"/article"})
public class ArticleServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ArticleService articleService = new ArticleServiceImpl();
    private final ArticleTypeService articleTypeService = new ArticleTypeServiceImpl();
    private final CommentService commentService = new CommentServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = WebUtil.trim(request.getParameter("action"));
        User loginUser = SessionUtil.getLoginUser(request);

        if ("home".equals(action)) {
            showHome(request, response, loginUser);
        } else if ("add".equals(action)) {
            showAddPage(request, response, loginUser);
        } else if ("edit".equals(action)) {
            showEditPage(request, response, loginUser);
        } else {
            showDetail(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = WebUtil.trim(request.getParameter("action"));
        User loginUser = SessionUtil.getLoginUser(request);
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        if ("save".equals(action)) {
            saveArticle(request, response, loginUser);
        } else if ("update".equals(action)) {
            updateArticle(request, response, loginUser);
        } else if ("delete".equals(action)) {
            deleteArticle(request, response, loginUser);
        } else {
            response.sendRedirect(request.getContextPath() + "/article?action=home");
        }
    }

    /** 文章详情页，访客可访问 */
    private void showDetail(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        if (id == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Article article = articleService.findById(id);
        if (article == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        boolean isAdmin = SessionUtil.isAdmin(request);
        List<ArticleType> authorTypes = articleTypeService.listByUser(article.getUserId());
        request.setAttribute("article", article);
        request.setAttribute("comments", commentService.listByArticle(id, isAdmin));
        request.setAttribute("authorTypes", authorTypes);
        request.setAttribute("commentCount", commentService.countByArticle(id));
        request.getRequestDispatcher("/articleDetail.jsp").forward(request, response);
    }

    /** 普通用户登录后的个人主页，默认显示最近 10 篇文章 */
    private void showHome(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        PageBean<Article> page = articleService.findPage(loginUser.getId(), null, null, null, 1, 10);
        List<ArticleType> types = articleTypeService.listByUser(loginUser.getId());
        request.setAttribute("myArticlePage", page);
        request.setAttribute("myTypes", types);
        request.getRequestDispatcher("/home.jsp").forward(request, response);
    }

    /** 打开发表文章页面 */
    private void showAddPage(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        List<ArticleType> types = articleTypeService.listByUser(loginUser.getId());
        if (types.isEmpty()) {
            WebUtil.flash(request.getSession(), "请先创建至少一个文章类型，再发表文章", true);
            response.sendRedirect(request.getContextPath() + "/type?action=add");
            return;
        }
        request.setAttribute("types", types);
        request.getRequestDispatcher("/addArticle.jsp").forward(request, response);
    }

    /** 打开修改文章页面 */
    private void showEditPage(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        if (loginUser == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        Article article = id == null ? null : articleService.findById(id);
        if (article == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (!article.getUserId().equals(loginUser.getId())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        request.setAttribute("article", article);
        request.setAttribute("types", articleTypeService.listByUser(loginUser.getId()));
        request.getRequestDispatcher("/editArticle.jsp").forward(request, response);
    }

    /** 保存新文章 */
    private void saveArticle(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        Article article = new Article();
        article.setTitle(WebUtil.trim(request.getParameter("title")));
        article.setTypeId(WebUtil.toInteger(request.getParameter("typeId")));
        article.setContent(request.getParameter("content"));
        try {
            articleService.publish(article, loginUser);
            WebUtil.flash(request.getSession(), "文章发表成功", false);
            response.sendRedirect(request.getContextPath() + "/article?action=detail&id=" + article.getId());
        } catch (ServiceException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("types", articleTypeService.listByUser(loginUser.getId()));
            request.getRequestDispatcher("/addArticle.jsp").forward(request, response);
        }
    }

    /** 修改文章 */
    private void updateArticle(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        Article article = new Article();
        article.setId(id);
        article.setTitle(WebUtil.trim(request.getParameter("title")));
        article.setTypeId(WebUtil.toInteger(request.getParameter("typeId")));
        article.setContent(request.getParameter("content"));
        try {
            articleService.update(article, loginUser);
            WebUtil.flash(request.getSession(), "文章修改成功", false);
            response.sendRedirect(request.getContextPath() + "/article?action=detail&id=" + id);
        } catch (ServiceException e) {
            request.setAttribute("error", e.getMessage());
            request.setAttribute("article", articleService.findById(id));
            request.setAttribute("types", articleTypeService.listByUser(loginUser.getId()));
            request.getRequestDispatcher("/editArticle.jsp").forward(request, response);
        }
    }

    /** 删除文章 */
    private void deleteArticle(HttpServletRequest request, HttpServletResponse response, User loginUser)
            throws ServletException, IOException {
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        try {
            if (id != null) {
                articleService.delete(id, loginUser);
                WebUtil.flash(request.getSession(), "文章已删除", false);
            }
        } catch (ServiceException e) {
            WebUtil.flash(request.getSession(), e.getMessage(), true);
        }
        response.sendRedirect(request.getContextPath() + "/article?action=home");
    }
}
