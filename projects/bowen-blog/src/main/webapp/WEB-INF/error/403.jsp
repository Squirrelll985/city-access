<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>403 无权访问 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<body>
<main class="site-main">
    <div class="container">
        <div class="empty-state" style="margin-top:60px;">
            <strong>403 · 无权访问</strong>
            <p>当前账号没有访问该页面的权限，管理员功能仅对管理员账号开放。</p>
            <p><a class="btn btn-primary" href="<%=request.getContextPath()%>/index.jsp">返回首页</a></p>
        </div>
    </div>
</main>
</body>
</html>
