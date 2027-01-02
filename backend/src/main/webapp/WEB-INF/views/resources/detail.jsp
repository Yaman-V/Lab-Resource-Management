<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Resource details"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<p><a href="/resources">Back to resources</a></p>
<h1><c:out value="${resource.name}"/></h1>
<c:if test="${not empty resource.imageUrl}">
    <img class="resource-image" src="<c:out value='${resource.imageUrl}'/>" alt="<c:out value='${resource.name}'/>">
</c:if>
<p><c:out value="${resource.typeLabel}"/></p>
<p>Status: <c:out value="${resource.statusLabel}"/></p>
<c:if test="${not empty resource.description}">
    <p><c:out value="${resource.description}"/></p>
</c:if>
<dl class="details">
    <dt>Location</dt>
    <dd><c:out value="${resource.location}" default="Not specified"/></dd>
    <c:if test="${not empty resource.categoryName}">
        <dt>Category</dt><dd><c:out value="${resource.categoryName}"/></dd>
    </c:if>
    <dt>Department</dt>
    <dd><c:out value="${resource.departmentName}"/></dd>
    <c:if test="${not empty resource.capacity}">
        <dt>Capacity</dt><dd><c:out value="${resource.capacity}"/></dd>
    </c:if>
    <dt>Operating hours</dt>
    <dd><c:out value="${resource.openTime}"/> &ndash; <c:out value="${resource.closeTime}"/></dd>
    <c:forEach var="field" items="${resource.typeDetails}">
        <c:if test="${not empty field.value}">
            <dt><c:out value="${field.key}"/></dt>
            <dd><c:out value="${field.value}"/></dd>
        </c:if>
    </c:forEach>
</dl>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
