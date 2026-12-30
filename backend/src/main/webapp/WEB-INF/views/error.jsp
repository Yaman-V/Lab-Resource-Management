<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Error"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<h1><c:out value="${status} ${error}"/></h1>
<p>
    <c:choose>
        <c:when test="${status == 403}">You are not allowed to open this page.</c:when>
        <c:when test="${status == 404}">This page does not exist.</c:when>
        <c:when test="${status == 413}">Image must be 5 MB or smaller. Go back and choose a smaller file.</c:when>
        <c:otherwise>Something went wrong. Please try again.</c:otherwise>
    </c:choose>
</p>
<p><a href="/">Back to home</a></p>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
