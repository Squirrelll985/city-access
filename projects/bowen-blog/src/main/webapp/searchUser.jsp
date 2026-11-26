<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.User" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.WebUtil" %>
<%@ page import="java.util.List" %>
<%
    List<User> userList = (List<User>) request.getAttribute("userList");
    if (userList == null) {
        response.sendRedirect(request.getContextPath() + "/articleList?mode=user");
        return;
    }
    String keyword = (String) request.getAttribute("keyword");
    if (keyword == null) {
        keyword = "";
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>寻找作者 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1>寻找作者</h1>
        <p>按姓名、登录名或个人描述搜索作者，进入作者主页浏览其全部文章与分类。</p>
    </div>
    <form class="filter-bar" action="<%=ctx%>/articleList" method="get" style="margin:0;">
        <input type="hidden" name="mode" value="user">
        <input type="text" name="keyword" value="<%=WebUtil.escapeHtml(keyword)%>" placeholder="输入作者姓名或描述关键字">
        <button class="btn btn-primary btn-sm" type="submit">搜索作者</button>
        <a class="btn btn-outline btn-sm" href="<%=ctx%>/articleList?mode=user">全部作者</a>
    </form>
</div>

<% if (userList.isEmpty()) { %>
<div class="empty-state">
    <strong>没有找到匹配的作者</strong>
    <p>换一个关键字试试，或者浏览全部作者。</p>
    <p><a class="btn btn-outline btn-sm" href="<%=ctx%>/articleList?mode=user">查看全部作者</a></p>
</div>
<% } else { %>
<div class="stat-grid" style="grid-template-columns:repeat(3,minmax(0,1fr));">
    <% for (User user : userList) { %>
    <div class="panel author-card" style="margin-bottom:0;">
        <% if (user.getAvatar() != null && !user.getAvatar().isEmpty()) { %>
        <img class="avatar-lg" src="<%=ctx%>/<%=user.getAvatar()%>" alt="作者头像">
        <% } else { %>
        <div class="avatar-lg"><%=WebUtil.escapeHtml(user.getRealName().substring(0, 1))%></div>
        <% } %>
        <h3><%=WebUtil.escapeHtml(user.getRealName())%></h3>
        <div class="meta">@<%=WebUtil.escapeHtml(user.getUsername())%> · 注册于 <%=DateUtil.formatDate(user.getRegDate())%></div>
        <p class="desc"><%=WebUtil.escapeHtml(WebUtil.abbreviate(user.getDescription(), 60))%></p>
        <div class="table-actions" style="justify-content:center;">
            <a class="btn btn-primary btn-sm" href="<%=ctx%>/articleList?userId=<%=user.getId()%>">全部文章</a>
            <a class="btn btn-outline btn-sm" href="<%=ctx%>/searchUser.jsp?mode=user&amp;keyword=<%=java.net.URLEncoder.encode(user.getRealName(), "UTF-8")%>">更多作者</a>
        </div>
    </div>
    <% } %>
</div>
<% } %>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
