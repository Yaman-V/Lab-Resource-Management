<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Resources"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<h1>Resources</h1>
<p>Browse university laboratories, equipment, workstations, and meeting rooms.</p>
<c:choose>
    <c:when test="${empty resources}">
        <p>No resources are currently listed.</p>
    </c:when>
    <c:otherwise>
        <ul class="resource-list">
            <c:forEach var="resource" items="${resources}">
                <li class="card">
                    <c:if test="${not empty resource.imageUrl}">
                        <img class="resource-image" src="<c:out value='${resource.imageUrl}'/>" alt="<c:out value='${resource.name}'/>">
                    </c:if>
                    <h2><a href="/resources/${resource.id}"><c:out value="${resource.name}"/></a></h2>
                    <p><c:out value="${resource.typeLabel}"/> &middot;
                        <c:if test="${not empty resource.categoryName}"><c:out value="${resource.categoryName}"/> &middot;</c:if>
                        <c:out value="${resource.location}" default="Location not specified"/></p>
                    <p>Status: <c:out value="${resource.statusLabel}"/></p>
                    <c:if test="${not empty resource.description}">
                        <p><c:out value="${resource.description}"/></p>
                    </c:if>
                </li>
            </c:forEach>
        </ul>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
