<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.ArticleType" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.WebUtil" %>
<%@ page import="java.util.List" %>
<%
    List<ArticleType> types = (List<ArticleType>) request.getAttribute("types");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>类型管理 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1>类型管理</h1>
        <p>文章类型按用户独立管理，只能使用和修改自己创建的类型；已被文章使用的类型不能删除。</p>
    </div>
    <a class="btn btn-primary" href="<%=ctx%>/type?action=add">新建类型</a>
</div>

<div class="panel">
    <% if (types == null || types.isEmpty()) { %>
    <div class="empty-state">
        <strong>还没有文章类型</strong>
        <p>发表文章前至少需要一个类型，现在创建第一个吧。</p>
        <p><a class="btn btn-primary btn-sm" href="<%=ctx%>/type?action=add">新建类型</a></p>
    </div>
    <% } else { %>
    <div class="table-wrap">
        <table class="data-table">
            <thead>
            <tr>
                <th style="width:60px;">编号</th>
                <th>类型名称</th>
                <th style="width:120px;">文章数量</th>
                <th style="width:170px;">创建时间</th>
                <th style="width:190px;">操作</th>
            </tr>
            </thead>
            <tbody>
            <% for (ArticleType type : types) { %>
            <tr>
                <td class="cell-muted"><%=type.getId()%></td>
                <td>
                    <a class="cell-title" href="<%=ctx%>/articleList?userId=<%=loginUser.getId()%>&amp;typeId=<%=type.getId()%>">
                        <%=WebUtil.escapeHtml(type.getName())%>
                    </a>
                </td>
                <td><%=type.getArticleCount()%> 篇</td>
                <td class="cell-muted"><%=DateUtil.formatDateTime(type.getCreateDate())%></td>
                <td>
                    <div class="table-actions">
                        <a class="btn btn-outline btn-sm" href="<%=ctx%>/type?action=edit&amp;id=<%=type.getId()%>">编辑</a>
                        <% if (type.getArticleCount() > 0) { %>
                        <button class="btn btn-light-danger btn-sm" type="button" disabled
                                title="该类型下已有文章，不能删除">不可删除</button>
                        <% } else { %>
                        <form class="inline-form" action="<%=ctx%>/type" method="post">
                            <input type="hidden" name="action" value="delete">
                            <input type="hidden" name="id" value="<%=type.getId()%>">
                            <button class="btn btn-light-danger btn-sm" type="submit"
                                    data-confirm="确定要删除类型“<%=WebUtil.escapeHtml(type.getName())%>”吗？">删除</button>
                        </form>
                        <% } %>
                    </div>
                </td>
            </tr>
            <% } %>
            </tbody>
        </table>
    </div>
    <% } %>
</div>

<div class="panel">
    <h3>类型使用说明</h3>
    <p class="form-tip" style="margin:0;">
        文章类型只属于创建者本人，其他用户无法查看或使用；删除类型前需要先删除或修改该类型下的全部文章；
        在发表文章页面只能选择自己创建的类型。
    </p>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
