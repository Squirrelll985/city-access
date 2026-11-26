<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.User" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.PageBean" %>
<%@ page import="com.bs.util.WebUtil" %>
<%@ page import="java.net.URLEncoder" %>
<%
    PageBean<User> userPage = (PageBean<User>) request.getAttribute("userPage");
    User editUser = (User) request.getAttribute("editUser");
    boolean addMode = Boolean.TRUE.equals(request.getAttribute("addMode"));
    boolean formOpen = addMode || editUser != null;
    String keyword = (String) request.getAttribute("keyword");
    String role = (String) request.getAttribute("role");
    Integer totalUsers = (Integer) request.getAttribute("totalUsers");
    Integer totalArticles = (Integer) request.getAttribute("totalArticles");
    Integer totalComments = (Integer) request.getAttribute("totalComments");
    if (keyword == null) {
        keyword = "";
    }
    if (role == null) {
        role = "";
    }
    String vUsername = editUser != null ? editUser.getUsername() : "";
    String vRealName = editUser != null ? editUser.getRealName() : "";
    String vSex = editUser != null ? editUser.getSex() : "男";
    String vBirthday = editUser != null ? DateUtil.formatDate(editUser.getBirthday()) : "";
    String vPhone = editUser != null ? editUser.getPhone() : "";
    String vEmail = editUser != null ? editUser.getEmail() : "";
    String vWechat = editUser != null ? editUser.getWechat() : "";
    String vDescription = editUser != null ? editUser.getDescription() : "";
    String vRole = editUser != null ? editUser.getRole() : "USER";
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>用户管理 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1>用户管理</h1>
        <p>检索与查看用户资料，添加普通用户或管理员，重置密码，以及禁用、启用账号。</p>
    </div>
    <a class="btn btn-primary" href="<%=ctx%>/adminUser?action=add">添加用户</a>
</div>

<div class="stat-grid">
    <div class="stat-card">
        <div class="label">用户总数</div>
        <div class="value"><%=totalUsers == null ? 0 : totalUsers%><small>人</small></div>
    </div>
    <div class="stat-card">
        <div class="label">文章总数</div>
        <div class="value"><%=totalArticles == null ? 0 : totalArticles%><small>篇</small></div>
    </div>
    <div class="stat-card">
        <div class="label">评论总数</div>
        <div class="value"><%=totalComments == null ? 0 : totalComments%><small>条</small></div>
    </div>
    <div class="stat-card">
        <div class="label">当前登录</div>
        <div class="value" style="font-size:18px;"><%=WebUtil.escapeHtml(loginUser.getRealName())%></div>
    </div>
</div>

<% if (formOpen) { %>
<div class="form-panel" style="margin-bottom:22px;">
    <div class="section-head">
        <h2 style="font-size:19px;"><%=addMode ? "添加用户" : "编辑用户资料"%></h2>
        <a class="read-more" href="<%=ctx%>/adminUser">关闭</a>
    </div>
    <form id="adminUserForm" action="<%=ctx%>/adminUser" method="post" novalidate>
        <input type="hidden" name="action" value="<%=addMode ? "add" : "update"%>">
        <% if (editUser != null) { %>
        <input type="hidden" name="id" value="<%=editUser.getId()%>">
        <% } %>
        <div class="form-grid">
            <div class="form-item">
                <label for="username">登录名<span class="required">*</span></label>
                <input type="text" id="username" name="username" value="<%=WebUtil.escapeHtml(vUsername)%>"
                       maxlength="20" <%=addMode ? "" : "readonly"%>>
                <span class="field-error"></span>
                <% if (!addMode) { %><span class="form-tip">登录名创建后不可修改。</span><% } %>
            </div>
            <% if (addMode) { %>
            <div class="form-item">
                <label for="password">初始密码<span class="required">*</span></label>
                <input type="password" id="password" name="password" maxlength="20" autocomplete="new-password">
                <span class="field-error"></span>
            </div>
            <% } else { %>
            <div class="form-item">
                <label>用户编号</label>
                <input type="text" value="<%=editUser.getId()%>" readonly>
            </div>
            <% } %>
            <div class="form-item">
                <label for="realName">姓名<span class="required">*</span></label>
                <input type="text" id="realName" name="realName" value="<%=WebUtil.escapeHtml(vRealName)%>" maxlength="20">
                <span class="field-error"></span>
            </div>
            <div class="form-item">
                <label>性别<span class="required">*</span></label>
                <div class="radio-row">
                    <label><input type="radio" name="sex" value="男" <%= "男".equals(vSex) ? "checked" : "" %>> 男</label>
                    <label><input type="radio" name="sex" value="女" <%= "女".equals(vSex) ? "checked" : "" %>> 女</label>
                </div>
                <span class="field-error"></span>
            </div>
            <div class="form-item">
                <label for="birthday">出生日期<span class="required">*</span></label>
                <input type="date" id="birthday" name="birthday" value="<%=vBirthday%>">
                <span class="field-error"></span>
            </div>
            <div class="form-item">
                <label for="phone">手机号码<span class="required">*</span></label>
                <input type="text" id="phone" name="phone" value="<%=WebUtil.escapeHtml(vPhone)%>" maxlength="11">
                <span class="field-error"></span>
            </div>
            <div class="form-item">
                <label for="email">电子邮箱<span class="required">*</span></label>
                <input type="text" id="email" name="email" value="<%=WebUtil.escapeHtml(vEmail)%>" maxlength="60">
                <span class="field-error"></span>
            </div>
            <div class="form-item">
                <label for="wechat">微信号</label>
                <input type="text" id="wechat" name="wechat" value="<%=WebUtil.escapeHtml(vWechat)%>" maxlength="20">
                <span class="field-error"></span>
            </div>
            <div class="form-item">
                <label for="role">用户角色<span class="required">*</span></label>
                <% if (addMode) { %>
                <select id="role" name="role">
                    <option value="USER" <%= "USER".equals(vRole) ? "selected" : "" %>>普通用户</option>
                    <option value="ADMIN" <%= "ADMIN".equals(vRole) ? "selected" : "" %>>管理员</option>
                </select>
                <% } else { %>
                <input type="text" value="<%=editUser.isAdmin() ? "管理员" : "普通用户"%>" readonly>
                <% } %>
                <span class="form-tip">管理员账号只能由管理员添加。</span>
            </div>
            <div class="form-item full">
                <label for="description">个人描述<span class="required">*</span></label>
                <textarea id="description" name="description" maxlength="200"><%=WebUtil.escapeHtml(vDescription)%></textarea>
                <span class="field-error"></span>
            </div>
        </div>
        <div class="form-actions">
            <button class="btn btn-primary" type="submit"><%=addMode ? "添加用户" : "保存修改"%></button>
            <a class="btn btn-outline" href="<%=ctx%>/adminUser">取消</a>
        </div>
    </form>
</div>
<% } %>

<div class="panel">
    <form class="filter-bar" action="<%=ctx%>/adminUser" method="get">
        <input type="text" name="keyword" value="<%=WebUtil.escapeHtml(keyword)%>" placeholder="按登录名或姓名检索">
        <select name="role">
            <option value="">全部角色</option>
            <option value="USER" <%= "USER".equals(role) ? "selected" : "" %>>普通用户</option>
            <option value="ADMIN" <%= "ADMIN".equals(role) ? "selected" : "" %>>管理员</option>
        </select>
        <button class="btn btn-primary btn-sm" type="submit">查询</button>
        <a class="btn btn-outline btn-sm" href="<%=ctx%>/adminUser">重置</a>
        <span class="form-tip" style="margin-left:auto;">共 <%=userPage == null ? 0 : userPage.getTotal()%> 位用户</span>
    </form>

    <div class="table-wrap">
        <table class="data-table">
            <thead>
            <tr>
                <th style="width:54px;">ID</th>
                <th>用户</th>
                <th style="width:90px;">角色</th>
                <th style="width:80px;">状态</th>
                <th style="width:120px;">手机</th>
                <th>邮箱</th>
                <th style="width:100px;">注册日期</th>
                <th style="width:270px;">操作</th>
            </tr>
            </thead>
            <tbody>
            <% if (userPage != null) {
                for (User user : userPage.getList()) {
                    boolean self = user.getId().equals(loginUser.getId());
            %>
            <tr>
                <td class="cell-muted"><%=user.getId()%></td>
                <td>
                    <div style="font-weight:600;"><%=WebUtil.escapeHtml(user.getRealName())%></div>
                    <div class="cell-muted">@<%=WebUtil.escapeHtml(user.getUsername())%></div>
                </td>
                <td>
                    <span class="badge <%=user.isAdmin() ? "badge-admin" : "badge-user"%>">
                        <%=user.isAdmin() ? "管理员" : "普通用户"%>
                    </span>
                </td>
                <td>
                    <span class="badge <%=user.isEnabled() ? "badge-on" : "badge-off"%>">
                        <%=user.isEnabled() ? "正常" : "已禁用"%>
                    </span>
                </td>
                <td class="cell-muted"><%=WebUtil.escapeHtml(user.getPhone())%></td>
                <td class="cell-muted"><%=WebUtil.escapeHtml(user.getEmail())%></td>
                <td class="cell-muted"><%=DateUtil.formatDate(user.getRegDate())%></td>
                <td>
                    <div class="table-actions">
                        <a class="btn btn-outline btn-sm" href="<%=ctx%>/adminUser?action=edit&amp;id=<%=user.getId()%>">编辑</a>
                        <details class="inline-details">
                            <summary>重置密码</summary>
                            <form class="inline-form reset-pwd-form" action="<%=ctx%>/adminUser" method="post">
                                <input type="hidden" name="action" value="resetPwd">
                                <input type="hidden" name="id" value="<%=user.getId()%>">
                                <input type="password" name="newPassword" placeholder="新密码" maxlength="20">
                                <button class="btn btn-outline btn-sm" type="submit">确认</button>
                            </form>
                        </details>
                        <% if (self && user.isEnabled()) { %>
                        <button class="btn btn-light-danger btn-sm" type="button" disabled title="不能禁用当前登录的账号">禁用</button>
                        <% } else { %>
                        <form class="inline-form" action="<%=ctx%>/adminUser" method="post">
                            <input type="hidden" name="action" value="status">
                            <input type="hidden" name="id" value="<%=user.getId()%>">
                            <input type="hidden" name="status" value="<%=user.isEnabled() ? 0 : 1%>">
                            <button class="btn <%=user.isEnabled() ? "btn-light-danger" : "btn-outline"%> btn-sm" type="submit"
                                    data-confirm="确定要<%=user.isEnabled() ? "禁用" : "启用"%>用户“<%=WebUtil.escapeHtml(user.getUsername())%>”吗？">
                                <%=user.isEnabled() ? "禁用" : "启用"%>
                            </button>
                        </form>
                        <% } %>
                    </div>
                </td>
            </tr>
            <%      }
               } %>
            </tbody>
        </table>
    </div>

    <% request.setAttribute("pager", userPage);
       request.setAttribute("pagerUrl", ctx + "/adminUser?keyword=" + URLEncoder.encode(keyword, "UTF-8")
               + "&role=" + URLEncoder.encode(role, "UTF-8")); %>
    <jsp:include page="/WEB-INF/inc/pager.jsp"/>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
