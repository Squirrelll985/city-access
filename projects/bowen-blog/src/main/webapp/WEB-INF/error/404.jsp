<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>404 页面不存在 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<body>
<main class="site-main">
    <div class="container">
        <div class="empty-state" style="margin-top:60px;">
            <strong>404 · 页面不存在</strong>
            <p>你访问的页面或文章可能已经被删除，请返回首页继续浏览。</p>
            <p><a class="btn btn-primary" href="<%=request.getContextPath()%>/index.jsp">返回首页</a></p>
        </div>
    </div>
</main>
</body>
</html>
