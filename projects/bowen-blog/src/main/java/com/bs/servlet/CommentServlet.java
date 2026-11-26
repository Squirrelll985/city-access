package com.bs.servlet;

import com.bs.entity.Comment;
import com.bs.entity.User;
import com.bs.service.CommentService;
import com.bs.service.ServiceException;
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

/**
 * 评论控制器：发表评论、回复评论，以及管理员对评论的禁用与解禁。
 */
@WebServlet(name = "CommentServlet", urlPatterns = {"/comment"})
public class CommentServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final CommentService commentService = new CommentServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = WebUtil.trim(request.getParameter("action"));
        if ("adminList".equals(action)) {
            if (!SessionUtil.isAdmin(request)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            showAdminList(request, response);
            return;
        }
        response.sendRedirect(request.getContextPath() + "/index.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = WebUtil.trim(request.getParameter("action"));
        if ("status".equals(action)) {
            changeStatus(request, response);
        } else {
            addComment(request, response);
        }
    }

    /** 管理员评论列表 */
    private void showAdminList(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String statusText = WebUtil.trim(request.getParameter("status"));
        Integer status = statusText.isEmpty() ? null : WebUtil.toInteger(statusText);
        int pageNo = WebUtil.toInt(request.getParameter("pageNo"), 1);
        PageBean<Comment> page = commentService.adminPage(status, pageNo, 10);
        request.setAttribute("commentPage", page);
        request.setAttribute("statusFilter", statusText);
        request.getRequestDispatcher("/adminComment.jsp").forward(request, response);
    }

    /** 发表评论或回复评论 */
    private void addComment(HttpServletRequest request, HttpServletResponse response) throws IOException {
        User loginUser = SessionUtil.getLoginUser(request);
        Integer articleId = WebUtil.toInteger(request.getParameter("articleId"));
        Integer parentId = WebUtil.toInteger(request.getParameter("parentId"));

        Comment comment = new Comment();
        comment.setArticleId(articleId);
        comment.setParentId(parentId == null ? 0 : parentId);
        comment.setContent(request.getParameter("content"));

        try {
            commentService.add(comment, loginUser);
            WebUtil.flash(request.getSession(), "评论发表成功", false);
        } catch (ServiceException e) {
            WebUtil.flash(request.getSession(), e.getMessage(), true);
        } catch (RuntimeException e) {
            WebUtil.flash(request.getSession(), "评论发表失败，请稍后重试", true);
        }
        String target = articleId == null
                ? request.getContextPath() + "/index.jsp"
                : request.getContextPath() + "/article?action=detail&id=" + articleId + "#comments";
        response.sendRedirect(target);
    }

    /** 管理员禁用或启用评论 */
    private void changeStatus(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!SessionUtil.isAdmin(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        Integer id = WebUtil.toInteger(request.getParameter("id"));
        Integer status = WebUtil.toInteger(request.getParameter("status"));
        try {
            commentService.changeStatus(id == null ? 0 : id, status == null ? 1 : status);
            WebUtil.flash(request.getSession(), status != null && status == 0 ? "评论已禁用" : "评论已启用", false);
        } catch (ServiceException e) {
            WebUtil.flash(request.getSession(), e.getMessage(), true);
        }
        if ("detail".equals(request.getParameter("from"))) {
            Integer articleId = WebUtil.toInteger(request.getParameter("articleId"));
            response.sendRedirect(request.getContextPath() + "/article?action=detail&id=" + articleId + "#comments");
        } else {
            response.sendRedirect(request.getContextPath() + "/comment?action=adminList");
        }
    }
}
