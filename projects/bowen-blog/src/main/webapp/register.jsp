<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.User" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.WebUtil" %>
<%
    User formUser = (User) request.getAttribute("formUser");
    String error = (String) request.getAttribute("error");
    String vUsername = formUser != null ? formUser.getUsername() : WebUtil.trim(request.getParameter("username"));
    String vRealName = formUser != null ? formUser.getRealName() : WebUtil.trim(request.getParameter("realName"));
    String vSex = formUser != null ? formUser.getSex() : WebUtil.trim(request.getParameter("sex"));
    String vBirthday = formUser != null ? DateUtil.formatDate(formUser.getBirthday()) : WebUtil.trim(request.getParameter("birthday"));
    String vPhone = formUser != null ? formUser.getPhone() : WebUtil.trim(request.getParameter("phone"));
    String vEmail = formUser != null ? formUser.getEmail() : WebUtil.trim(request.getParameter("email"));
    String vWechat = formUser != null ? formUser.getWechat() : WebUtil.trim(request.getParameter("wechat"));
    String vDescription = formUser != null ? formUser.getDescription() : WebUtil.trim(request.getParameter("description"));
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>注册 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="auth-wrap">
    <div class="auth-intro">
        <h2>加入博文轩</h2>
        <p>注册一个普通用户账号，即可拥有属于自己的写作空间：独立的文章分类、可编辑的文章内容，以及完整的评论互动体验。</p>
        <div class="auth-points">
            <span>免费注册，立即开始写作</span>
            <span>资料可随时修改，密码可自助更换</span>
            <span>文章支持富文本排版</span>
            <span>管理员账号不开放注册</span>
        </div>
    </div>
    <div class="auth-form">
        <h1>用户注册</h1>
        <p class="sub">带 <span style="color:#d64545;">*</span> 的为必填项，请填写真实有效的信息</p>

        <% if (error != null) { %>
        <div class="alert alert-error"><%=WebUtil.escapeHtml(error)%></div>
        <% } %>

        <form id="registerForm" action="<%=ctx%>/register" method="post" novalidate>
            <div class="form-grid">
                <div class="form-item">
                    <label for="username">登录名<span class="required">*</span></label>
                    <input type="text" id="username" name="username" value="<%=WebUtil.escapeHtml(vUsername)%>"
                           placeholder="3-20位字母、数字或下划线" maxlength="20" autocomplete="username">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="realName">姓名<span class="required">*</span></label>
                    <input type="text" id="realName" name="realName" value="<%=WebUtil.escapeHtml(vRealName)%>"
                           placeholder="请输入真实姓名" maxlength="20">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="password">密码<span class="required">*</span></label>
                    <input type="password" id="password" name="password" placeholder="6-20位，不含空格"
                           maxlength="20" autocomplete="new-password">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="confirmPassword">确认密码<span class="required">*</span></label>
                    <input type="password" id="confirmPassword" name="confirmPassword" placeholder="请再次输入密码"
                           maxlength="20" autocomplete="new-password">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label>性别<span class="required">*</span></label>
                    <div class="radio-row">
                        <label><input type="radio" name="sex" value="男" <%= "男".equals(vSex) || vSex.isEmpty() ? "checked" : "" %>> 男</label>
                        <label><input type="radio" name="sex" value="女" <%= "女".equals(vSex) ? "checked" : "" %>> 女</label>
                    </div>
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="birthday">出生日期<span class="required">*</span></label>
                    <input type="date" id="birthday" name="birthday" value="<%=WebUtil.escapeHtml(vBirthday)%>">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="phone">手机号码<span class="required">*</span></label>
                    <input type="text" id="phone" name="phone" value="<%=WebUtil.escapeHtml(vPhone)%>"
                           placeholder="11位手机号码" maxlength="11">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="email">电子邮箱<span class="required">*</span></label>
                    <input type="text" id="email" name="email" value="<%=WebUtil.escapeHtml(vEmail)%>"
                           placeholder="example@mail.com" maxlength="60">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="wechat">微信号</label>
                    <input type="text" id="wechat" name="wechat" value="<%=WebUtil.escapeHtml(vWechat)%>"
                           placeholder="选填，字母开头5-20位" maxlength="20">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="description">个人描述<span class="required">*</span></label>
                    <input type="text" id="description" name="description" value="<%=WebUtil.escapeHtml(vDescription)%>"
                           placeholder="用一句话介绍自己，不超过200字" maxlength="200">
                    <span class="field-error"></span>
                </div>
            </div>
            <div class="form-actions">
                <button class="btn btn-primary" type="submit">注册账号</button>
                <a class="btn btn-outline" href="<%=ctx%>/login.jsp">已有账号，去登录</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
