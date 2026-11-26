<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.Article" %>
<%@ page import="com.bs.entity.ArticleType" %>
<%@ page import="com.bs.entity.Comment" %>
<%@ page import="com.bs.entity.User" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.WebUtil" %>
<%@ page import="java.util.List" %>
<%
    Article article = (Article) request.getAttribute("article");
    List<Comment> comments = (List<Comment>) request.getAttribute("comments");
    List<ArticleType> authorTypes = (List<ArticleType>) request.getAttribute("authorTypes");
    Integer commentCount = (Integer) request.getAttribute("commentCount");
    if (commentCount == null) {
        commentCount = 0;
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%=WebUtil.escapeHtml(article.getTitle())%> · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<% boolean owner = loginUser != null && loginUser.getId().equals(article.getUserId()); %>

<div class="content-grid">
    <div>
        <article class="article-head">
            <div class="post-meta">
                <span class="tag"><%=WebUtil.escapeHtml(article.getTypeName())%></span>
                <a href="<%=ctx%>/articleList?userId=<%=article.getUserId()%>">返回作者主页</a>
            </div>
            <h1><%=WebUtil.escapeHtml(article.getTitle())%></h1>
            <div class="article-meta">
                <span>作者：<a href="<%=ctx%>/articleList?userId=<%=article.getUserId()%>"><%=WebUtil.escapeHtml(article.getAuthorName())%></a></span>
                <span>发表于 <%=DateUtil.formatDateTime(article.getPublishDate())%></span>
                <% if (article.getLastModifyDate() != null && article.getPublishDate() != null
                        && article.getLastModifyDate().getTime() - article.getPublishDate().getTime() > 60000) { %>
                <span>最后修改 <%=DateUtil.formatDateTime(article.getLastModifyDate())%></span>
                <% } %>
                <span><%=commentCount%> 条评论</span>
                <% if (owner) { %>
                <span class="article-actions">
                    <a class="btn btn-outline btn-sm" href="<%=ctx%>/article?action=edit&amp;id=<%=article.getId()%>">编辑</a>
                    <form class="inline-form" action="<%=ctx%>/article" method="post">
                        <input type="hidden" name="action" value="delete">
                        <input type="hidden" name="id" value="<%=article.getId()%>">
                        <button class="btn btn-light-danger btn-sm" type="submit"
                                data-confirm="确定要删除这篇文章吗？删除后不可恢复。">删除</button>
                    </form>
                </span>
                <% } %>
            </div>
        </article>

        <div class="article-body">
            <%=article.getContent()%>
        </div>

        <section class="comment-section" id="comments">
            <h2>评论区 · <%=commentCount%> 条</h2>

            <% if (comments == null || comments.isEmpty()) { %>
            <p class="form-tip">还没有评论，来发表第一条评论吧。</p>
            <% } else {
                for (Comment comment : comments) {
                    boolean disabled = comment.getStatus() != null && comment.getStatus() == 0;
            %>
            <div class="comment-item <%=comment.isReply() ? "is-reply" : ""%> <%=disabled ? "is-disabled" : ""%>">
                <% if (comment.getAvatar() != null && !comment.getAvatar().isEmpty()) { %>
                <img class="comment-avatar" src="<%=ctx%>/<%=comment.getAvatar()%>" alt="评论人头像">
                <% } else { %>
                <div class="comment-avatar"><%=WebUtil.escapeHtml(comment.getRealName().substring(0, 1))%></div>
                <% } %>
                <div class="comment-main">
                    <div class="comment-top">
                        <span class="comment-name"><%=WebUtil.escapeHtml(comment.getRealName())%></span>
                        <% if (comment.isReply() && comment.getReplyToName() != null) { %>
                        <span class="comment-time">回复 @<%=WebUtil.escapeHtml(comment.getReplyToName())%></span>
                        <% } %>
                        <span class="comment-time"><%=DateUtil.formatDateTime(comment.getCreateDate())%></span>
                        <% if (disabled) { %>
                        <span class="badge badge-off">已禁用</span>
                        <% } %>
                    </div>
                    <div class="comment-content"><%=WebUtil.escapeHtml(comment.getContent())%></div>
                    <div class="comment-actions">
                        <% if (loginUser != null && !disabled) { %>
                        <button type="button" data-reply-toggle="reply-form-<%=comment.getId()%>">回复</button>
                        <% } %>
                        <% if (loginUser != null && loginUser.isAdmin()) { %>
                        <form class="inline-form" action="<%=ctx%>/comment" method="post">
                            <input type="hidden" name="action" value="status">
                            <input type="hidden" name="id" value="<%=comment.getId()%>">
                            <input type="hidden" name="articleId" value="<%=article.getId()%>">
                            <input type="hidden" name="from" value="detail">
                            <input type="hidden" name="status" value="<%=disabled ? 1 : 0%>">
                            <button class="btn btn-outline btn-sm" type="submit">
                                <%=disabled ? "解除禁用" : "禁用评论"%>
                            </button>
                        </form>
                        <% } %>
                    </div>

                    <% if (loginUser != null && !disabled) { %>
                    <form class="reply-form" id="reply-form-<%=comment.getId()%>"
                          action="<%=ctx%>/comment" method="post">
                        <input type="hidden" name="action" value="add">
                        <input type="hidden" name="articleId" value="<%=article.getId()%>">
                        <input type="hidden" name="parentId" value="<%=comment.getId()%>">
                        <textarea name="content" maxlength="500" placeholder="回复 @<%=WebUtil.escapeHtml(comment.getRealName())%>：" required></textarea>
                        <div class="form-actions" style="margin-top:10px;">
                            <button class="btn btn-primary btn-sm" type="submit">提交回复</button>
                        </div>
                    </form>
                    <% } %>
                </div>
            </div>
            <%      }
               } %>

            <% if (loginUser != null) { %>
            <form class="comment-form" action="<%=ctx%>/comment" method="post">
                <input type="hidden" name="action" value="add">
                <input type="hidden" name="articleId" value="<%=article.getId()%>">
                <textarea name="content" maxlength="500" placeholder="写下你的看法，最多500字……" required></textarea>
                <div class="form-actions" style="margin-top:12px;">
                    <button class="btn btn-primary" type="submit">发表评论</button>
                    <span class="form-tip" style="margin:0;">当前身份：<%=WebUtil.escapeHtml(loginUser.getRealName())%></span>
                </div>
            </form>
            <% } else { %>
            <div class="comment-login-tip">
                参与评论需要先登录。<a href="<%=ctx%>/login.jsp?from=<%=java.net.URLEncoder.encode("/article?action=detail&id=" + article.getId(), "UTF-8")%>">立即登录</a>
                或 <a href="<%=ctx%>/register.jsp">注册新账号</a>。
            </div>
            <% } %>
        </section>
    </div>

    <aside>
        <div class="panel author-card">
            <% if (article.getAuthorName() != null) { %>
            <div class="avatar-lg"><%=WebUtil.escapeHtml(article.getAuthorName().substring(0, 1))%></div>
            <h3><%=WebUtil.escapeHtml(article.getAuthorName())%></h3>
            <div class="meta">@<%=WebUtil.escapeHtml(article.getAuthorUsername())%></div>
            <% } %>
            <a class="btn btn-outline btn-sm" href="<%=ctx%>/articleList?userId=<%=article.getUserId()%>">浏览该作者全部文章</a>
        </div>

        <div class="panel">
            <h3>该作者的分类</h3>
            <% if (authorTypes == null || authorTypes.isEmpty()) { %>
            <p class="form-tip">该作者还没有创建分类。</p>
            <% } else { %>
            <ul class="link-list">
                <% for (ArticleType type : authorTypes) { %>
                <li>
                    <a href="<%=ctx%>/articleList?userId=<%=article.getUserId()%>&amp;typeId=<%=type.getId()%>"><%=WebUtil.escapeHtml(type.getName())%></a>
                    <span class="count"><%=type.getArticleCount()%></span>
                </li>
                <% } %>
            </ul>
            <% } %>
        </div>

        <div class="panel">
            <h3>返回</h3>
            <ul class="link-list">
                <li><a href="<%=ctx%>/index.jsp">首页最新文章</a><span class="count">首页</span></li>
                <li><a href="<%=ctx%>/searchUser.jsp">按作者浏览</a><span class="count">作者</span></li>
            </ul>
        </div>
    </aside>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
