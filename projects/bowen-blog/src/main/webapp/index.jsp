<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.Article" %>
<%@ page import="com.bs.entity.ArticleType" %>
<%@ page import="com.bs.entity.User" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.PageBean" %>
<%@ page import="com.bs.util.WebUtil" %>
<%@ page import="java.net.URLEncoder" %>
<%@ page import="java.util.List" %>
<%
    PageBean<Article> articlePage = (PageBean<Article>) request.getAttribute("articlePage");
    if (articlePage == null) {
        request.getRequestDispatcher("/articleList").forward(request, response);
        return;
    }
    List<Article> articles = articlePage.getList();
    User listUser = (User) request.getAttribute("listUser");
    List<ArticleType> listTypes = (List<ArticleType>) request.getAttribute("listTypes");
    String keyword = (String) request.getAttribute("keyword");
    String publishDate = (String) request.getAttribute("publishDate");
    String filterTitle = (String) request.getAttribute("filterTitle");
    String filterDesc = (String) request.getAttribute("filterDesc");
    Integer selectedUserId = (Integer) request.getAttribute("selectedUserId");
    Integer selectedTypeId = (Integer) request.getAttribute("selectedTypeId");
    if (keyword == null) {
        keyword = "";
    }
    if (publishDate == null) {
        publishDate = "";
    }
    StringBuilder pagerUrl = new StringBuilder(request.getContextPath() + "/articleList?");
    if (selectedUserId != null) {
        pagerUrl.append("userId=").append(selectedUserId).append("&amp;");
    }
    if (selectedTypeId != null) {
        pagerUrl.append("typeId=").append(selectedTypeId).append("&amp;");
    }
    if (!keyword.isEmpty()) {
        pagerUrl.append("keyword=").append(URLEncoder.encode(keyword, "UTF-8")).append("&amp;");
    }
    if (!publishDate.isEmpty()) {
        pagerUrl.append("date=").append(URLEncoder.encode(publishDate, "UTF-8")).append("&amp;");
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%= WebUtil.escapeHtml(filterTitle) %> · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<section class="hero">
    <div class="hero-copy">
        <h1>记录思考，分享见闻</h1>
        <p>博文轩是一个面向个人写作者的轻量博客社区。在这里，你可以拥有独立的文章类型，发布、修改自己的文章，与读者在评论区交流。</p>
        <form class="hero-search" action="<%=ctx%>/articleList" method="get">
            <input type="text" name="keyword" value="<%=WebUtil.escapeHtml(keyword)%>"
                   placeholder="输入文章标题关键字，例如：Java、数据库" maxlength="50">
            <button class="btn btn-primary" type="submit">搜索文章</button>
        </form>
    </div>
    <div class="hero-aside">
        <div class="hero-stat">
            <strong><%=articlePage.getTotal()%></strong>
            <span>篇符合当前条件的文章</span>
        </div>
        <form action="<%=ctx%>/articleList" method="get">
            <input type="date" name="date" value="<%=WebUtil.escapeHtml(publishDate)%>" aria-label="按日期浏览">
            <button class="btn btn-outline btn-sm" type="submit">按日期浏览</button>
        </form>
        <a class="btn btn-outline btn-sm" href="<%=ctx%>/searchUser.jsp">按作者查找文章</a>
    </div>
</section>

<div class="content-grid">
    <section>
        <div class="section-head">
            <h2><%=WebUtil.escapeHtml(filterTitle)%></h2>
            <p><%=WebUtil.escapeHtml(filterDesc)%></p>
        </div>

        <% if (articles == null || articles.isEmpty()) { %>
        <div class="empty-state">
            <strong>暂时没有找到文章</strong>
            <p>可以尝试更换关键字、日期，或浏览全部最新文章。</p>
            <p><a class="btn btn-outline btn-sm" href="<%=ctx%>/articleList">查看全部文章</a></p>
        </div>
        <% } else {
            for (Article article : articles) {
        %>
        <article class="post-card">
            <div class="post-meta">
                <span class="tag"><%=WebUtil.escapeHtml(article.getTypeName())%></span>
                <span><%=DateUtil.formatDateTime(article.getPublishDate())%></span>
                <span>作者：<a href="<%=ctx%>/articleList?userId=<%=article.getUserId()%>"><%=WebUtil.escapeHtml(article.getAuthorName())%></a></span>
                <span><%=article.getCommentCount()%> 条评论</span>
            </div>
            <h3>
                <a href="<%=ctx%>/article?action=detail&amp;id=<%=article.getId()%>"><%=WebUtil.escapeHtml(article.getTitle())%></a>
            </h3>
            <p class="post-excerpt"><%=WebUtil.escapeHtml(WebUtil.abbreviate(WebUtil.stripHtml(article.getContent()), 150))%></p>
            <a class="read-more" href="<%=ctx%>/article?action=detail&amp;id=<%=article.getId()%>">阅读全文 →</a>
        </article>
        <%      }
           } %>

        <% request.setAttribute("pager", articlePage);
           request.setAttribute("pagerUrl", pagerUrl.toString()); %>
        <jsp:include page="/WEB-INF/inc/pager.jsp"/>
    </section>

    <aside>
        <% if (listUser != null) { %>
        <div class="panel author-card">
            <% if (listUser.getAvatar() != null && !listUser.getAvatar().isEmpty()) { %>
            <img class="avatar-lg" src="<%=ctx%>/<%=listUser.getAvatar()%>" alt="作者头像">
            <% } else { %>
            <div class="avatar-lg"><%=WebUtil.escapeHtml(listUser.getRealName().substring(0, 1))%></div>
            <% } %>
            <h3><%=WebUtil.escapeHtml(listUser.getRealName())%></h3>
            <div class="meta">@<%=WebUtil.escapeHtml(listUser.getUsername())%> · 注册于 <%=DateUtil.formatDate(listUser.getRegDate())%></div>
            <p class="desc"><%=WebUtil.escapeHtml(listUser.getDescription())%></p>
            <div class="table-actions" style="justify-content:center;">
                <a class="btn btn-outline btn-sm" href="<%=ctx%>/articleList?userId=<%=listUser.getId()%>">全部文章</a>
                <a class="btn btn-primary btn-sm" href="<%=ctx%>/searchUser.jsp?mode=user&amp;keyword=<%=URLEncoder.encode(listUser.getRealName(), "UTF-8")%>">搜索记录</a>
            </div>
        </div>

        <div class="panel">
            <h3>该用户的分类</h3>
            <% if (listTypes == null || listTypes.isEmpty()) { %>
            <p class="form-tip">该用户还没有创建文章分类。</p>
            <% } else { %>
            <ul class="link-list">
                <% for (ArticleType type : listTypes) { %>
                <li>
                    <a href="<%=ctx%>/articleList?userId=<%=listUser.getId()%>&amp;typeId=<%=type.getId()%>"><%=WebUtil.escapeHtml(type.getName())%></a>
                    <span class="count"><%=type.getArticleCount()%></span>
                </li>
                <% } %>
            </ul>
            <% } %>
        </div>
        <% } else { %>
        <div class="panel">
            <h3>找作者</h3>
            <p class="form-tip">输入作者姓名、登录名或描述中的关键字，找到感兴趣的作者并浏览其全部文章。</p>
            <form action="<%=ctx%>/searchUser.jsp" method="get" style="display:flex;gap:8px;margin-top:10px;">
                <input type="text" name="keyword" placeholder="作者姓名 / 描述"
                       style="flex:1;border:1px solid #e3e9f2;border-radius:8px;padding:8px 10px;font-family:inherit;font-size:13.5px;outline:none;">
                <button class="btn btn-primary btn-sm" type="submit">查找</button>
            </form>
        </div>

        <div class="panel">
            <h3>浏览指南</h3>
            <ul class="link-list">
                <li><a href="<%=ctx%>/articleList">全部最新文章</a><span class="count">10 篇 / 页</span></li>
                <li><a href="<%=ctx%>/searchUser.jsp">按作者浏览</a><span class="count">作者</span></li>
                <li><a href="<%=ctx%>/register.jsp">注册成为作者</a><span class="count">加入</span></li>
            </ul>
            <p class="form-tip" style="margin-top:12px;">访客无需登录即可阅读全部文章；登录后可发表评论、管理个人文章与分类。</p>
        </div>
        <% } %>
    </aside>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
