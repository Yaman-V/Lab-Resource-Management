<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Reservation"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <p><a href="/reservations">Back to my reservations</a></p>
    <h1><c:out value="${reservation.resourceName}"/></h1>
    <dl class="details">
        <dt>From</dt><dd>${reservation.start}</dd>
        <dt>To</dt><dd>${reservation.end}</dd>
        <dt>Status</dt><dd>${reservation.status}</dd>
        <dt>Purpose</dt><dd><c:out value="${reservation.purpose}"/></dd>
        <c:if test="${not empty reservation.rejectionReason}">
            <dt>Rejection reason</dt><dd><c:out value="${reservation.rejectionReason}"/></dd>
        </c:if>
    </dl>
    <h2>History</h2>
    <ul>
        <c:forEach var="change" items="${history}">
            <li>${change.changedAt}: ${change.status} <c:out value="${change.note}"/></li>
        </c:forEach>
    </ul>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
