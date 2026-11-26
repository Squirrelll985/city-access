<%@ page pageEncoding="UTF-8" %>
<%@ page import="com.bs.util.PageBean" %>
<%
    PageBean<?> pager = (PageBean<?>) request.getAttribute("pager");
    String pagerUrl = (String) request.getAttribute("pagerUrl");
    if (pager != null && pager.getTotal() > 0 && pagerUrl != null) {
        String sep = pagerUrl.indexOf('?') >= 0 ? "&" : "?";
%>
<div class="pager">
    <span class="pager-info">共 <%=pager.getTotal()%> 条记录 · 第 <%=pager.getPageNo()%> / <%=pager.getTotalPages()%> 页</span>
    <div class="pager-links">
        <a class="<%=pager.isHasPrev() ? "" : "disabled"%>"
           href="<%=pager.isHasPrev() ? pagerUrl + sep + "pageNo=" + pager.getPrevPage() : "javascript:void(0)"%>">上一页</a>
        <% for (int i = pager.getStartPage(); i <= pager.getEndPage(); i++) { %>
        <a class="<%=i == pager.getPageNo() ? "current" : ""%>"
           href="<%=pagerUrl + sep + "pageNo=" + i%>"><%=i%></a>
        <% } %>
        <a class="<%=pager.isHasNext() ? "" : "disabled"%>"
           href="<%=pager.isHasNext() ? pagerUrl + sep + "pageNo=" + pager.getNextPage() : "javascript:void(0)"%>">下一页</a>
    </div>
</div>
<% } %>
