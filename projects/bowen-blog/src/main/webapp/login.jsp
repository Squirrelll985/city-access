<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.User" %>
<%@ page import="com.bs.util.WebUtil" %>
<%
    String error = (String) request.getAttribute("error");
    String username = (String) request.getAttribute("username");
    String from = request.getParameter("from");
    String registered = request.getParameter("registered");
    if (username == null) {
        username = "";
    }
    if (from == null) {
        from = "";
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>登录 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="auth-wrap">
    <div class="auth-intro">
        <h2>欢迎回到博文轩</h2>
        <p>在这里继续你的写作。登录后可以管理自己的文章与分类、修改个人资料，并与读者在评论区交流。</p>
        <div class="auth-points">
            <span>个人文章与分类独立管理</span>
            <span>富文本编辑，专注内容表达</span>
            <span>评论互动，记录真实反馈</span>
            <span>管理员统一维护用户与日志</span>
        </div>
    </div>
    <div class="auth-form">
        <h1>账号登录</h1>
        <p class="sub">请输入登录名、密码与验证码</p>

        <% if (error != null) { %>
        <div class="alert alert-error"><%=WebUtil.escapeHtml(error)%></div>
        <% } %>
        <% if (registered != null) { %>
        <div class="alert alert-success">注册成功，请使用新账号登录。</div>
        <% } %>

        <form id="loginForm" action="<%=ctx%>/login" method="post" novalidate>
            <input type="hidden" name="from" value="<%=WebUtil.escapeHtml(from)%>">
            <div class="form-item">
                <label for="username">登录名<span class="required">*</span></label>
                <input type="text" id="username" name="username" value="<%=WebUtil.escapeHtml(username)%>"
                       placeholder="请输入登录名" maxlength="20" autocomplete="username">
                <span class="field-error"></span>
            </div>
            <div class="form-item">
                <label for="password">密码<span class="required">*</span></label>
                <input type="password" id="password" name="password" placeholder="请输入密码"
                       maxlength="20" autocomplete="current-password">
                <span class="field-error"></span>
            </div>
            <div class="form-item">
                <label for="captcha">验证码<span class="required">*</span></label>
                <div class="captcha-row">
                    <input type="text" id="captcha" name="captcha" placeholder="请输入右侧4位验证码"
                           maxlength="4" autocomplete="off">
                    <img id="captchaImg" src="<%=ctx%>/login?action=captcha"
                         data-src="<%=ctx%>/login?action=captcha" alt="验证码" title="点击刷新验证码">
                </div>
                <span class="field-error"></span>
            </div>
            <button class="btn btn-primary btn-block" type="submit">登 录</button>
        </form>

        <div class="auth-extra">
            <span>还没有账号？<a href="<%=ctx%>/register.jsp">立即注册</a></span>
            <a href="<%=ctx%>/index.jsp">返回首页</a>
        </div>
        <div class="form-tip" style="margin-top:14px;">
            演示账号：管理员 admin / 本地设置的密码；普通用户 zhangsan / 123456
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
