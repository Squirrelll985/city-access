<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.Article" %>
<%@ page import="com.bs.entity.ArticleType" %>
<%@ page import="com.bs.entity.User" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.PageBean" %>
<%@ page import="com.bs.util.WebUtil" %>
<%@ page import="java.util.List" %>
<%
    PageBean<Article> myArticlePage = (PageBean<Article>) request.getAttribute("myArticlePage");
    List<ArticleType> myTypes = (List<ArticleType>) request.getAttribute("myTypes");
    User profile = (User) session.getAttribute("loginUser");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>我的主页 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1>我的主页</h1>
        <p>你好，<%=WebUtil.escapeHtml(profile.getRealName())%>。这里汇总了你的写作数据与最近发布的文章。</p>
    </div>
    <div class="table-actions">
        <a class="btn btn-outline" href="<%=ctx%>/user?action=info">个人资料</a>
        <a class="btn btn-primary" href="<%=ctx%>/article?action=add">写新文章</a>
    </div>
</div>

<div class="stat-grid">
    <div class="stat-card">
        <div class="label">我的文章</div>
        <div class="value"><%=myArticlePage == null ? 0 : myArticlePage.getTotal()%><small>篇</small></div>
    </div>
    <div class="stat-card">
        <div class="label">我的分类</div>
        <div class="value"><%=myTypes == null ? 0 : myTypes.size()%><small>个</small></div>
    </div>
    <div class="stat-card">
        <div class="label">账号角色</div>
        <div class="value" style="font-size:20px;">
            <%=profile.isAdmin() ? "管理员" : "普通用户"%>
        </div>
    </div>
    <div class="stat-card">
        <div class="label">注册时间</div>
        <div class="value" style="font-size:18px;"><%=DateUtil.formatDate(profile.getRegDate())%></div>
    </div>
</div>

<div class="two-col-right">
    <section class="panel">
        <div class="section-head">
            <h2 style="font-size:18px;">最近发布的 10 篇文章</h2>
            <a class="read-more" href="<%=ctx%>/articleList?userId=<%=profile.getId()%>">查看全部</a>
        </div>
        <% if (myArticlePage == null || myArticlePage.getList().isEmpty()) { %>
        <div class="empty-state" style="margin-top:16px;">
            <strong>还没有发表过文章</strong>
            <p>先在“类型管理”中创建文章分类，然后开始你的第一篇写作。</p>
            <p>
                <a class="btn btn-outline btn-sm" href="<%=ctx%>/type?action=add">新建分类</a>
                <a class="btn btn-primary btn-sm" href="<%=ctx%>/article?action=add">写第一篇文章</a>
            </p>
        </div>
        <% } else { %>
        <div class="table-wrap">
            <table class="data-table">
                <thead>
                <tr>
                    <th>文章标题</th>
                    <th>分类</th>
                    <th>发表时间</th>
                    <th>评论</th>
                    <th style="width:150px;">操作</th>
                </tr>
                </thead>
                <tbody>
                <% for (Article article : myArticlePage.getList()) { %>
                <tr>
                    <td>
                        <a class="cell-title" href="<%=ctx%>/article?action=detail&amp;id=<%=article.getId()%>">
                            <%=WebUtil.escapeHtml(article.getTitle())%>
                        </a>
                    </td>
                    <td><span class="tag"><%=WebUtil.escapeHtml(article.getTypeName())%></span></td>
                    <td class="cell-muted"><%=DateUtil.formatDateTime(article.getPublishDate())%></td>
                    <td class="cell-muted"><%=article.getCommentCount()%></td>
                    <td>
                        <div class="table-actions">
                            <a class="btn btn-outline btn-sm" href="<%=ctx%>/article?action=edit&amp;id=<%=article.getId()%>">编辑</a>
                            <form class="inline-form" action="<%=ctx%>/article" method="post">
                                <input type="hidden" name="action" value="delete">
                                <input type="hidden" name="id" value="<%=article.getId()%>">
                                <button class="btn btn-light-danger btn-sm" type="submit"
                                        data-confirm="确定要删除《<%=WebUtil.escapeHtml(article.getTitle())%>》吗？删除后不可恢复。">删除</button>
                            </form>
                        </div>
                    </td>
                </tr>
                <% } %>
                </tbody>
            </table>
        </div>
        <% } %>
    </section>

    <aside>
        <div class="panel">
            <div class="section-head">
                <h3 style="border:0;padding:0;margin:0;">我的分类</h3>
                <a class="read-more" href="<%=ctx%>/type">管理</a>
            </div>
            <% if (myTypes == null || myTypes.isEmpty()) { %>
            <p class="form-tip" style="margin-top:12px;">还没有分类，发布文章前需要先创建分类。</p>
            <a class="btn btn-outline btn-sm" href="<%=ctx%>/type?action=add" style="margin-top:8px;">新建分类</a>
            <% } else { %>
            <ul class="link-list" style="margin-top:10px;">
                <% for (ArticleType type : myTypes) { %>
                <li>
                    <a href="<%=ctx%>/articleList?userId=<%=profile.getId()%>&amp;typeId=<%=type.getId()%>"><%=WebUtil.escapeHtml(type.getName())%></a>
                    <span class="count"><%=type.getArticleCount()%></span>
                </li>
                <% } %>
            </ul>
            <% } %>
        </div>

        <div class="panel">
            <h3>快捷操作</h3>
            <ul class="link-list">
                <li><a href="<%=ctx%>/article?action=add">发表新文章</a><span class="count">写作</span></li>
                <li><a href="<%=ctx%>/user?action=info">修改个人资料</a><span class="count">资料</span></li>
                <li><a href="<%=ctx%>/user?action=password">修改密码</a><span class="count">安全</span></li>
                <li><a href="<%=ctx%>/articleList?userId=<%=profile.getId()%>">我的文章主页</a><span class="count">展示</span></li>
            </ul>
        </div>
    </aside>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
