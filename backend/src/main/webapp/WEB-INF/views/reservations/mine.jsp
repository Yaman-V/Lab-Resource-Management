<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="My reservations"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>My reservations</h1>
    <c:if test="${not empty notice}"><p class="notice" role="status"><c:out value="${notice}"/></p></c:if>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <table>
        <thead><tr><th>Resource</th><th>From</th><th>To</th><th>Status</th><th>Actions</th></tr></thead>
        <tbody>
        <c:forEach var="r" items="${reservations}">
            <tr>
                <td><a href="/reservations/${r.id}"><c:out value="${r.resourceName}"/></a></td>
                <td>${r.start}</td>
                <td>${r.end}</td>
                <td>${r.status}</td>
                <td>
                    <c:if test="${r.active and r.upcoming}">
                        <details>
                            <summary class="danger">Cancel</summary>
                            <form method="post" action="/reservations/${r.id}/cancel">
                                <button type="submit" class="danger">Confirm</button>
                            </form>
                        </details>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
