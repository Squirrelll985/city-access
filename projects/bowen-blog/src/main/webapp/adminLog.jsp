<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.LoginLog" %>
<%@ page import="com.bs.entity.OperateLog" %>
<%@ page import="com.bs.util.DateUtil" %>
<%@ page import="com.bs.util.PageBean" %>
<%@ page import="com.bs.util.WebUtil" %>
<%@ page import="java.net.URLEncoder" %>
<%
    PageBean<LoginLog> loginPage = (PageBean<LoginLog>) request.getAttribute("loginPage");
    PageBean<OperateLog> operatePage = (PageBean<OperateLog>) request.getAttribute("operatePage");
    String tab = (String) request.getAttribute("tab");
    String keyword = (String) request.getAttribute("keyword");
    if (tab == null) {
        tab = "login";
    }
    if (keyword == null) {
        keyword = "";
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>日志管理 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1>日志管理</h1>
        <p>登录日志记录所有登录成功与失败的情况；操作日志记录管理员禁用、启用用户与重置密码等操作。</p>
    </div>
</div>

<div class="panel">
    <div class="tabs">
        <a href="<%=ctx%>/log?action=login" class="<%= "login".equals(tab) ? "active" : "" %>">登录日志</a>
        <a href="<%=ctx%>/log?action=operate" class="<%= "operate".equals(tab) ? "active" : "" %>">操作日志</a>
    </div>

    <form class="filter-bar" action="<%=ctx%>/log" method="get">
        <input type="hidden" name="action" value="<%=tab%>">
        <input type="text" name="keyword" value="<%=WebUtil.escapeHtml(keyword)%>"
               placeholder="<%= "login".equals(tab) ? "按登录名筛选" : "按被操作用户名筛选" %>">
        <button class="btn btn-primary btn-sm" type="submit">查询</button>
        <a class="btn btn-outline btn-sm" href="<%=ctx%>/log?action=<%=tab%>">重置</a>
        <span class="form-tip" style="margin-left:auto;">
            <%= "login".equals(tab)
                    ? "共 " + (loginPage == null ? 0 : loginPage.getTotal()) + " 条登录日志"
                    : "共 " + (operatePage == null ? 0 : operatePage.getTotal()) + " 条操作日志" %>
        </span>
    </form>

    <% if ("login".equals(tab)) { %>
    <div class="table-wrap">
        <table class="data-table">
            <thead>
            <tr>
                <th style="width:60px;">ID</th>
                <th style="width:170px;">登录时间</th>
                <th>登录名</th>
                <th style="width:130px;">IP 地址</th>
                <th style="width:90px;">结果</th>
                <th>说明</th>
            </tr>
            </thead>
            <tbody>
            <% if (loginPage != null && !loginPage.getList().isEmpty()) {
                for (LoginLog log : loginPage.getList()) { %>
            <tr>
                <td class="cell-muted"><%=log.getId()%></td>
                <td class="cell-muted"><%=DateUtil.formatDateTimeSec(log.getLoginTime())%></td>
                <td><%=WebUtil.escapeHtml(log.getUsername())%></td>
                <td class="cell-muted"><%=WebUtil.escapeHtml(log.getIp())%></td>
                <td>
                    <span class="badge <%=Integer.valueOf(1).equals(log.getStatus()) ? "badge-on" : "badge-off"%>">
                        <%=Integer.valueOf(1).equals(log.getStatus()) ? "成功" : "失败"%>
                    </span>
                </td>
                <td class="cell-muted"><%=WebUtil.escapeHtml(log.getMessage())%></td>
            </tr>
            <%      }
               } else { %>
            <tr>
                <td colspan="6" class="cell-muted" style="text-align:center;padding:26px;">暂无登录日志</td>
            </tr>
            <% } %>
            </tbody>
        </table>
    </div>
    <% request.setAttribute("pager", loginPage);
       request.setAttribute("pagerUrl", ctx + "/log?action=login&keyword=" + URLEncoder.encode(keyword, "UTF-8")); %>
    <jsp:include page="/WEB-INF/inc/pager.jsp"/>
    <% } else { %>
    <div class="table-wrap">
        <table class="data-table">
            <thead>
            <tr>
                <th style="width:60px;">ID</th>
                <th style="width:170px;">操作时间</th>
                <th>操作人</th>
                <th>被操作用户</th>
                <th style="width:110px;">操作类型</th>
                <th>备注</th>
            </tr>
            </thead>
            <tbody>
            <% if (operatePage != null && !operatePage.getList().isEmpty()) {
                for (OperateLog log : operatePage.getList()) { %>
            <tr>
                <td class="cell-muted"><%=log.getId()%></td>
                <td class="cell-muted"><%=DateUtil.formatDateTimeSec(log.getOperateTime())%></td>
                <td><%=WebUtil.escapeHtml(log.getOperatorName())%></td>
                <td><%=WebUtil.escapeHtml(log.getTargetUsername())%></td>
                <td><span class="tag tag-grey"><%=WebUtil.escapeHtml(log.getOperateType())%></span></td>
                <td class="cell-muted"><%=WebUtil.escapeHtml(log.getRemark())%></td>
            </tr>
            <%      }
               } else { %>
            <tr>
                <td colspan="6" class="cell-muted" style="text-align:center;padding:26px;">暂无操作日志</td>
            </tr>
            <% } %>
            </tbody>
        </table>
    </div>
    <% request.setAttribute("pager", operatePage);
       request.setAttribute("pagerUrl", ctx + "/log?action=operate&keyword=" + URLEncoder.encode(keyword, "UTF-8")); %>
    <jsp:include page="/WEB-INF/inc/pager.jsp"/>
    <% } %>
</div>

<%@ include file="/WEB-INF/inc/footer.jsp" %>
