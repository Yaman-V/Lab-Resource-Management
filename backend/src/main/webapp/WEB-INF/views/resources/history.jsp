<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Reservation history"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Reservation history: <c:out value="${resourceName}"/></h1>
    <p><a href="/lab/resources">Back to manage resources</a></p>
    <c:choose>
        <c:when test="${empty history}">
            <p>No reservations for this resource yet.</p>
        </c:when>
        <c:otherwise>
            <table>
                <thead><tr><th>User</th><th>From</th><th>To</th><th>Purpose</th><th>Status</th><th>Decided</th><th>Rejection reason</th></tr></thead>
                <tbody>
                <c:forEach var="item" items="${history}">
                    <tr>
                        <td><c:out value="${item.userName}"/></td>
                        <td><c:out value="${item.startTime}"/></td>
                        <td><c:out value="${item.endTime}"/></td>
                        <td><c:out value="${item.purpose}"/></td>
                        <td><c:out value="${item.statusLabel}"/></td>
                        <td><c:out value="${item.decidedAt}"/></td>
                        <td><c:out value="${item.rejectionReason}"/></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
