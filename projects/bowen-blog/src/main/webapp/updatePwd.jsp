<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.util.WebUtil" %>
<%
    String error = (String) request.getAttribute("error");
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>修改密码 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1>修改密码</h1>
        <p>为保障账号安全，修改密码后需要重新登录。</p>
    </div>
    <a class="btn btn-outline" href="<%=ctx%>/user?action=info">返回个人资料</a>
</div>

<% if (error != null) { %>
<div class="alert alert-error"><%=WebUtil.escapeHtml(error)%></div>
<% } %>

<div class="form-panel" style="max-width:560px;">
    <form id="pwdForm" action="<%=ctx%>/user" method="post" novalidate>
        <input type="hidden" name="action" value="password">
        <div class="form-item">
            <label for="oldPassword">原密码<span class="required">*</span></label>
            <input type="password" id="oldPassword" name="oldPassword" maxlength="20" autocomplete="current-password">
            <span class="field-error"></span>
        </div>
        <div class="form-item">
            <label for="newPassword">新密码<span class="required">*</span></label>
            <input type="password" id="newPassword" name="newPassword" maxlength="20" autocomplete="new-password">
            <span class="field-error"></span>
            <span class="form-tip">6-20位，不能包含空格，且不能与原密码相同。</span>
        </div>
        <div class="form-item">
            <label for="confirmPassword">确认新密码<span class="required">*</span></label>
            <input type="password" id="confirmPassword" name="confirmPassword" maxlength="20" autocomplete="new-password">
            <span class="field-error"></span>
        </div>
        <div class="form-actions">
            <button class="btn btn-primary" type="submit">确认修改</button>
            <a class="btn btn-outline" href="<%=ctx%>/article?action=home">取消</a>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
