<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.User" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.WebUtil" %>
<%
    User profileUser = (User) request.getAttribute("profileUser");
    if (profileUser == null) {
        profileUser = (User) session.getAttribute("loginUser");
    }
    String error = (String) request.getAttribute("error");
    String birthdayText = WebUtil.escapeHtml(DateUtil.formatDate(profileUser.getBirthday()));
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>个人资料 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1>个人资料</h1>
        <p>完善的资料有助于读者了解你。修改登录名、密码请使用对应功能。</p>
    </div>
    <div class="table-actions">
        <a class="btn btn-outline" href="<%=ctx%>/article?action=home">返回我的主页</a>
        <a class="btn btn-outline" href="<%=ctx%>/user?action=password">修改密码</a>
    </div>
</div>

<% if (error != null) { %>
<div class="alert alert-error"><%=WebUtil.escapeHtml(error)%></div>
<% } %>

<div class="two-col">
    <aside>
        <div class="panel author-card">
            <div class="avatar-lg" id="avatarPreview">
                <% if (profileUser.getAvatar() != null && !profileUser.getAvatar().isEmpty()) { %>
                <img src="<%=ctx%>/<%=profileUser.getAvatar()%>" alt="我的头像" style="width:100%;height:100%;object-fit:cover;">
                <% } else { %>
                <%=WebUtil.escapeHtml(profileUser.getRealName().substring(0, 1))%>
                <% } %>
            </div>
            <h3><%=WebUtil.escapeHtml(profileUser.getRealName())%></h3>
            <div class="meta">@<%=WebUtil.escapeHtml(profileUser.getUsername())%></div>
            <p class="desc"><%=WebUtil.escapeHtml(profileUser.getDescription())%></p>

            <form action="<%=ctx%>/user" method="post" enctype="multipart/form-data" style="text-align:left;margin-top:14px;">
                <input type="hidden" name="action" value="avatar">
                <label class="form-tip" for="avatarFile">上传头像（jpg / png / gif，2MB 以内）</label>
                <input type="file" id="avatarFile" name="avatarFile" accept="image/*"
                       style="width:100%;margin:8px 0 10px;font-size:13px;">
                <button class="btn btn-outline btn-sm btn-block" type="submit">保存头像</button>
            </form>
        </div>

        <div class="panel">
            <h3>账号信息</h3>
            <ul class="link-list">
                <li><span>登录名</span><span class="count"><%=WebUtil.escapeHtml(profileUser.getUsername())%></span></li>
                <li><span>角色</span><span class="count"><%=profileUser.isAdmin() ? "管理员" : "普通用户"%></span></li>
                <li><span>注册日期</span><span class="count"><%=DateUtil.formatDate(profileUser.getRegDate())%></span></li>
                <li><span>最后修改</span><span class="count"><%=DateUtil.formatDate(profileUser.getLastModifyDate())%></span></li>
            </ul>
        </div>
    </aside>

    <section class="form-panel">
        <h2 style="font-size:19px;">基本资料</h2>
        <p class="form-tip" style="margin-bottom:20px;">带 <span style="color:#d64545;">*</span> 的为必填项。</p>
        <form id="profileForm" action="<%=ctx%>/user" method="post" novalidate>
            <input type="hidden" name="action" value="update">
            <div class="form-grid">
                <div class="form-item">
                    <label>登录名</label>
                    <input type="text" value="<%=WebUtil.escapeHtml(profileUser.getUsername())%>" readonly>
                </div>
                <div class="form-item">
                    <label for="realName">姓名<span class="required">*</span></label>
                    <input type="text" id="realName" name="realName" value="<%=WebUtil.escapeHtml(profileUser.getRealName())%>"
                           maxlength="20">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label>性别<span class="required">*</span></label>
                    <div class="radio-row">
                        <label><input type="radio" name="sex" value="男" <%= "男".equals(profileUser.getSex()) ? "checked" : "" %>> 男</label>
                        <label><input type="radio" name="sex" value="女" <%= "女".equals(profileUser.getSex()) ? "checked" : "" %>> 女</label>
                    </div>
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="birthday">出生日期<span class="required">*</span></label>
                    <input type="date" id="birthday" name="birthday" value="<%=birthdayText%>">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="phone">手机号码<span class="required">*</span></label>
                    <input type="text" id="phone" name="phone" value="<%=WebUtil.escapeHtml(profileUser.getPhone())%>" maxlength="11">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="email">电子邮箱<span class="required">*</span></label>
                    <input type="text" id="email" name="email" value="<%=WebUtil.escapeHtml(profileUser.getEmail())%>" maxlength="60">
                    <span class="field-error"></span>
                </div>
                <div class="form-item">
                    <label for="wechat">微信号</label>
                    <input type="text" id="wechat" name="wechat" value="<%=WebUtil.escapeHtml(profileUser.getWechat())%>"
                           placeholder="选填，字母开头5-20位" maxlength="20">
                    <span class="field-error"></span>
                </div>
                <div class="form-item full">
                    <label for="description">个人描述<span class="required">*</span></label>
                    <textarea id="description" name="description" maxlength="200"
                              placeholder="用一段话介绍自己"><%=WebUtil.escapeHtml(profileUser.getDescription())%></textarea>
                    <span class="field-error"></span>
                </div>
            </div>
            <div class="form-actions">
                <button class="btn btn-primary" type="submit">保存资料</button>
                <a class="btn btn-outline" href="<%=ctx%>/article?action=home">返回</a>
            </div>
        </form>
    </section>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
