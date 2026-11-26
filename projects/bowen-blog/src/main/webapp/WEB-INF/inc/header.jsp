<%@ page pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.User" %>
<%@ page import="com.bs.util.WebUtil" %>
<%
    String ctx = request.getContextPath();
    User loginUser = (User) session.getAttribute("loginUser");
    String currentPath = request.getServletPath();
    String currentAction = request.getParameter("action");
    String flashMessage = (String) session.getAttribute(WebUtil.FLASH_MESSAGE);
    Boolean flashError = (Boolean) session.getAttribute(WebUtil.FLASH_ERROR);
    if (flashMessage != null) {
        session.removeAttribute(WebUtil.FLASH_MESSAGE);
        session.removeAttribute(WebUtil.FLASH_ERROR);
    }
    boolean homeActive = "/index.jsp".equals(currentPath) || "/articleList".equals(currentPath);
    boolean homePageActive = "/article".equals(currentPath) && "home".equals(currentAction);
%>
<body>
<div class="topbar">
    <div class="container topbar-inner">
        <a class="brand" href="<%=ctx%>/index.jsp">
            <span class="brand-mark">博</span>博文轩<small>BlogSystem</small>
        </a>
        <nav class="main-nav">
            <a href="<%=ctx%>/index.jsp" class="<%= homeActive ? "active" : "" %>">首页</a>
            <a href="<%=ctx%>/searchUser.jsp" class="<%= "/searchUser.jsp".equals(currentPath) ? "active" : "" %>">找作者</a>
            <% if (loginUser != null) { %>
            <a href="<%=ctx%>/article?action=home" class="<%= homePageActive ? "active" : "" %>">我的主页</a>
            <a href="<%=ctx%>/article?action=add" class="<%= "/article".equals(currentPath) && "add".equals(currentAction) ? "active" : "" %>">写文章</a>
            <a href="<%=ctx%>/type" class="<%= "/type".equals(currentPath) || "/typeList.jsp".equals(currentPath) || "/addType.jsp".equals(currentPath) ? "active" : "" %>">类型管理</a>
            <% if (loginUser.isAdmin()) { %>
            <a href="<%=ctx%>/adminUser" class="<%= "/adminUser".equals(currentPath) || "/adminUser.jsp".equals(currentPath) ? "active" : "" %>">用户管理</a>
            <a href="<%=ctx%>/comment?action=adminList" class="<%= "/adminComment.jsp".equals(currentPath) ? "active" : "" %>">评论管理</a>
            <a href="<%=ctx%>/log" class="<%= "/log".equals(currentPath) || "/adminLog.jsp".equals(currentPath) ? "active" : "" %>">日志管理</a>
            <% } %>
            <% } %>
        </nav>
        <div class="topbar-right">
            <form class="search-mini" action="<%=ctx%>/articleList" method="get">
                <input type="text" name="keyword" placeholder="搜索文章标题" aria-label="搜索文章标题">
                <button type="submit">搜索</button>
            </form>
            <% if (loginUser == null) { %>
            <a class="btn btn-ghost btn-sm" href="<%=ctx%>/login.jsp">登录</a>
            <a class="btn btn-primary btn-sm" href="<%=ctx%>/register.jsp">注册</a>
            <% } else { %>
            <a class="user-chip" href="<%=ctx%>/user?action=info">
                <% if (loginUser.getAvatar() != null && !loginUser.getAvatar().isEmpty()) { %>
                <img class="avatar-mini" src="<%=ctx%>/<%=loginUser.getAvatar()%>" alt="头像">
                <% } else { %>
                <span class="avatar-mini"><%= WebUtil.escapeHtml(loginUser.getRealName().substring(0, 1)) %></span>
                <% } %>
                <%= WebUtil.escapeHtml(loginUser.getRealName()) %>
            </a>
            <a class="btn btn-ghost btn-sm" href="<%=ctx%>/login?action=logout">退出</a>
            <% } %>
        </div>
    </div>
</div>
<main class="site-main">
    <div class="container">
        <% if (flashMessage != null) { %>
        <div class="alert <%= Boolean.TRUE.equals(flashError) ? "alert-error" : "alert-success" %>">
            <%= WebUtil.escapeHtml(flashMessage) %>
        </div>
        <% } %>
