<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.Comment" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.PageBean" %>
<%@ page import="com.bs.util.WebUtil" %>
<%@ page import="java.net.URLEncoder" %>
<%
    PageBean<Comment> commentPage = (PageBean<Comment>) request.getAttribute("commentPage");
    String statusFilter = (String) request.getAttribute("statusFilter");
    if (statusFilter == null) {
        statusFilter = "";
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>评论管理 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1>评论管理</h1>
        <p>管理员可以查看全部用户评论。被禁用的评论不会出现在普通页面，但会保留在这里，可随时解除禁用。</p>
    </div>
</div>

<div class="panel">
    <form class="filter-bar" action="<%=ctx%>/comment" method="get">
        <input type="hidden" name="action" value="adminList">
        <select name="status">
            <option value="">全部评论</option>
            <option value="1" <%= "1".equals(statusFilter) ? "selected" : "" %>>正常显示</option>
            <option value="0" <%= "0".equals(statusFilter) ? "selected" : "" %>>已禁用</option>
        </select>
        <button class="btn btn-primary btn-sm" type="submit">筛选</button>
        <a class="btn btn-outline btn-sm" href="<%=ctx%>/comment?action=adminList">重置</a>
        <span class="form-tip" style="margin-left:auto;">共 <%=commentPage == null ? 0 : commentPage.getTotal()%> 条评论</span>
    </form>

    <div class="table-wrap">
        <table class="data-table">
            <thead>
            <tr>
                <th style="width:54px;">ID</th>
                <th style="width:220px;">所属文章</th>
                <th style="width:100px;">评论人</th>
                <th>评论内容</th>
                <th style="width:150px;">评论时间</th>
                <th style="width:80px;">状态</th>
                <th style="width:110px;">操作</th>
            </tr>
            </thead>
            <tbody>
            <% if (commentPage != null && !commentPage.getList().isEmpty()) {
                for (Comment comment : commentPage.getList()) {
                    boolean disabled = Integer.valueOf(0).equals(comment.getStatus());
            %>
            <tr>
                <td class="cell-muted"><%=comment.getId()%></td>
                <td>
                    <a class="cell-title" href="<%=ctx%>/article?action=detail&amp;id=<%=comment.getArticleId()%>">
                        <%=WebUtil.escapeHtml(WebUtil.abbreviate(comment.getArticleTitle(), 18))%>
                    </a>
                </td>
                <td><%=WebUtil.escapeHtml(comment.getRealName())%></td>
                <td>
                    <% if (comment.isReply() && comment.getReplyToName() != null) { %>
                    <span class="reply-to">回复 @<%=WebUtil.escapeHtml(comment.getReplyToName())%>：</span>
                    <% } %>
                    <%=WebUtil.escapeHtml(WebUtil.abbreviate(comment.getContent(), 60))%>
                </td>
                <td class="cell-muted"><%=DateUtil.formatDateTime(comment.getCreateDate())%></td>
                <td>
                    <span class="badge <%=disabled ? "badge-off" : "badge-on"%>"><%=disabled ? "已禁用" : "正常"%></span>
                </td>
                <td>
                    <form class="inline-form" action="<%=ctx%>/comment" method="post">
                        <input type="hidden" name="action" value="status">
                        <input type="hidden" name="id" value="<%=comment.getId()%>">
                        <input type="hidden" name="status" value="<%=disabled ? 1 : 0%>">
                        <button class="btn <%=disabled ? "btn-outline" : "btn-light-danger"%> btn-sm" type="submit"
                                data-confirm="确定要<%=disabled ? "解除禁用" : "禁用"%>这条评论吗？">
                            <%=disabled ? "解除禁用" : "禁用"%>
                        </button>
                    </form>
                </td>
            </tr>
            <%      }
               } else { %>
            <tr>
                <td colspan="7" class="cell-muted" style="text-align:center;padding:26px;">暂无评论</td>
            </tr>
            <% } %>
            </tbody>
        </table>
    </div>

    <% request.setAttribute("pager", commentPage);
       request.setAttribute("pagerUrl", ctx + "/comment?action=adminList&status=" + URLEncoder.encode(statusFilter, "UTF-8")); %>
    <jsp:include page="/WEB-INF/inc/pager.jsp"/>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
