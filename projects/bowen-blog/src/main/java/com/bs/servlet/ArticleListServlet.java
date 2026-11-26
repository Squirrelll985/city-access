package com.bs.servlet;

import com.bs.entity.Article;
import com.bs.entity.ArticleType;
import com.bs.entity.User;
import com.bs.service.ArticleService;
import com.bs.service.ArticleTypeService;
import com.bs.service.UserService;
import com.bs.service.impl.ArticleServiceImpl;
import com.bs.service.impl.ArticleTypeServiceImpl;
import com.bs.service.impl.UserServiceImpl;
import com.bs.util.PageBean;
import com.bs.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 文章列表控制器：首页、按标题模糊查询、按日期查询、按用户或分类查询。
 */
@WebServlet(name = "ArticleListServlet", urlPatterns = {"/articleList"})
public class ArticleListServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ArticleService articleService = new ArticleServiceImpl();
    private final ArticleTypeService articleTypeService = new ArticleTypeServiceImpl();
    private final UserService userService = new UserServiceImpl();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("user".equals(WebUtil.trim(request.getParameter("mode")))) {
            String userKeyword = WebUtil.trim(request.getParameter("keyword"));
            request.setAttribute("userList", userService.searchUsers(userKeyword));
            request.setAttribute("keyword", userKeyword);
            request.getRequestDispatcher("/searchUser.jsp").forward(request, response);
            return;
        }
        Integer userId = WebUtil.toInteger(request.getParameter("userId"));
        Integer typeId = WebUtil.toInteger(request.getParameter("typeId"));
        String keyword = WebUtil.trim(request.getParameter("keyword"));
        String publishDate = WebUtil.trim(request.getParameter("date"));
        int pageNo = WebUtil.toInt(request.getParameter("pageNo"), 1);

        User listUser = null;
        List<ArticleType> listTypes = null;
        if (userId != null) {
            listUser = userService.findById(userId);
            if (listUser == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            listTypes = articleTypeService.listByUser(userId);
        }

        PageBean<Article> page = articleService.findPage(userId, typeId, keyword, publishDate, pageNo, 10);

        String filterTitle = "最新文章";
        StringBuilder filterDesc = new StringBuilder();
        if (!keyword.isEmpty()) {
            filterTitle = "标题搜索：" + keyword;
            filterDesc.append("按文章名称模糊查询全部用户的文章");
        } else if (!publishDate.isEmpty()) {
            filterTitle = "日期检索：" + publishDate;
            filterDesc.append("查看该日期发表的全部文章");
        } else if (listUser != null && typeId != null) {
            ArticleType type = articleTypeService.findById(typeId);
            filterTitle = listUser.getRealName() + " · " + (type == null ? "分类" : type.getName());
            filterDesc.append("浏览该用户该分类下的文章");
        } else if (listUser != null) {
            filterTitle = listUser.getRealName() + " 的全部文章";
            filterDesc.append("用户登录名：").append(listUser.getUsername());
        } else {
            filterDesc.append("默认展示最近发表的 10 篇文章，可按标题或日期继续筛选");
        }

        request.setAttribute("articlePage", page);
        request.setAttribute("filterTitle", filterTitle);
        request.setAttribute("filterDesc", filterDesc.toString());
        request.setAttribute("keyword", keyword);
        request.setAttribute("publishDate", publishDate);
        request.setAttribute("listUser", listUser);
        request.setAttribute("listTypes", listTypes);
        request.setAttribute("selectedTypeId", typeId);
        request.setAttribute("selectedUserId", userId);
        request.getRequestDispatcher("/index.jsp").forward(request, response);
    }
}
