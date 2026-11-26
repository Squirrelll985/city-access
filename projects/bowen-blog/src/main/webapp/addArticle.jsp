<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<%@ page import="com.bs.entity.ArticleType" %>
<%@ page import="com.bs.util.WebUtil" %>
<%@ page import="java.util.List" %>
<%
    List<ArticleType> types = (List<ArticleType>) request.getAttribute("types");
    String error = (String) request.getAttribute("error");
    String vTitle = WebUtil.trim(request.getParameter("title"));
    Integer vTypeId = WebUtil.toInteger(request.getParameter("typeId"));
    String vContent = request.getParameter("content");
    if (vContent == null) {
        vContent = "";
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>发表文章 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
    <link rel="stylesheet" href="<%=request.getContextPath()%>/static/wangeditor/style.css">
</head>
<%@ include file="/WEB-INF/inc/header.jsp" %>

<div class="page-head">
    <div>
        <h1>发表文章</h1>
        <p>选择一个自己的文章分类，使用富文本编辑器完成排版后发布。</p>
    </div>
    <a class="btn btn-outline" href="<%=ctx%>/article?action=home">返回我的主页</a>
</div>

<% if (error != null) { %>
<div class="alert alert-error"><%=WebUtil.escapeHtml(error)%></div>
<% } %>

<div class="form-panel">
    <form id="articleForm" action="<%=ctx%>/article" method="post" novalidate>
        <input type="hidden" name="action" value="save">
        <div class="form-grid">
            <div class="form-item full">
                <label for="title">文章标题<span class="required">*</span></label>
                <input type="text" id="title" name="title" value="<%=WebUtil.escapeHtml(vTitle)%>"
                       placeholder="请输入文章标题，不超过100个字符" maxlength="100">
                <span class="field-error"></span>
            </div>
            <div class="form-item">
                <label for="typeId">文章类型<span class="required">*</span></label>
                <select id="typeId" name="typeId">
                    <option value="">请选择文章类型</option>
                    <% if (types != null) {
                        for (ArticleType type : types) { %>
                    <option value="<%=type.getId()%>" <%=vTypeId != null && vTypeId.equals(type.getId()) ? "selected" : ""%>>
                        <%=WebUtil.escapeHtml(type.getName())%>
                    </option>
                    <%      }
                       } %>
                </select>
                <span class="field-error"></span>
                <span class="form-tip">只能选择自己创建的文章类型，可在“类型管理”中添加。</span>
            </div>
            <div class="form-item">
                <label>发布说明</label>
                <div class="form-tip" style="margin-top:8px;">
                    文章发表后会立即出现在首页与个人主页；发布后仍可随时修改标题、分类与正文内容。
                </div>
            </div>
            <div class="form-item full">
                <label>文章内容<span class="required">*</span></label>
                <div id="toolbar-container" class="editor-toolbar"></div>
                <div id="editor-container" class="editor-body"></div>
                <textarea id="articleContent" name="content" class="editor-fallback" rows="16"
                          placeholder="请输入文章内容"><%=vContent%></textarea>
                <span class="field-error"></span>
            </div>
        </div>
        <div class="form-actions">
            <button class="btn btn-primary" type="submit">发布文章</button>
            <a class="btn btn-outline" href="<%=ctx%>/article?action=home">取消</a>
        </div>
    </form>
</div>

<script src="<%=ctx%>/static/wangeditor/index.js"></script>
<script src="<%=ctx%>/js/editor.js"></script>
<%@ include file="/WEB-INF/inc/footer.jsp" %>
