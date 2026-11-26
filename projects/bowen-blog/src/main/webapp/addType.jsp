<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.ArticleType" %>
<%@ page import="com.bs.util.WebUtil" %>
<%
    ArticleType editType = (ArticleType) request.getAttribute("editType");
    boolean editing = editType != null && editType.getId() != null;
    String error = (String) request.getAttribute("error");
    String inputName = (String) request.getAttribute("inputName");
    String vName = inputName != null ? inputName : (editing ? editType.getName() : "");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%=editing ? "修改类型" : "新建类型"%> · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1><%=editing ? "修改文章类型" : "新建文章类型"%></h1>
        <p>类型名称最多 20 个字符，同一用户下类型名称不能重复。</p>
    </div>
    <a class="btn btn-outline" href="<%=ctx%>/type">返回类型列表</a>
</div>

<% if (error != null) { %>
<div class="alert alert-error"><%=WebUtil.escapeHtml(error)%></div>
<% } %>

<div class="form-panel" style="max-width:620px;">
    <form id="typeForm" action="<%=ctx%>/type" method="post" novalidate>
        <input type="hidden" name="action" value="<%=editing ? "update" : "save"%>">
        <% if (editing) { %>
        <input type="hidden" name="id" value="<%=editType.getId()%>">
        <% } %>
        <div class="form-item">
            <label for="name">类型名称<span class="required">*</span></label>
            <input type="text" id="name" name="name" value="<%=WebUtil.escapeHtml(vName)%>"
                   placeholder="例如：Java 技术、读书笔记" maxlength="20">
            <span class="field-error"></span>
            <span class="form-tip">建议使用简短、易识别的名称，便于读者按分类浏览。</span>
        </div>
        <div class="form-actions">
            <button class="btn btn-primary" type="submit"><%=editing ? "保存修改" : "创建类型"%></button>
            <a class="btn btn-outline" href="<%=ctx%>/type">取消</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
