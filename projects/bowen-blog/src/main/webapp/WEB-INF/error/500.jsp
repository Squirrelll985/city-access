<%@ page contentType="text/html;charset=UTF-8" language="java" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>系统繁忙 · 博文轩</title>
    <link rel="stylesheet" href="<%=request.getContextPath()%>/css/style.css">
</head>
<body>
<main class="site-main">
    <div class="container">
        <div class="empty-state" style="margin-top:60px;">
            <strong>系统繁忙，请稍后再试</strong>
            <p>服务器处理请求时出现异常，请检查数据库服务是否正常，或稍后重新访问。</p>
            <p><a class="btn btn-primary" href="<%=request.getContextPath()%>/index.jsp">返回首页</a></p>
        </div>
    </div>
</main>
</body>
</html>
