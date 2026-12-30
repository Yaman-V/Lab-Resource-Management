<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Resource utilization"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Utilization: <c:out value="${resourceName}"/></h1>
    <p><a href="/lab/resources">Back to manage resources</a></p>
    <form method="get" action="/lab/resources/${resourceId}/utilization">
        <label>From <input name="from" type="date" value="${from}" required></label>
        <label>To <input name="to" type="date" value="${to}" required></label>
        <button type="submit">Show</button>
    </form>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <c:if test="${not empty report}">
        <p><strong>${report.percent}%</strong> used:
            ${report.bookedHours} booked hours out of ${report.schedulableHours} schedulable hours.</p>
        <p>Booked time counts approved and completed reservations. Schedulable time is operating hours minus maintenance.</p>
        <h2>Reservations in this period</h2>
        <table>
            <thead><tr><th>Status</th><th>Count</th></tr></thead>
            <tbody>
            <c:forEach var="entry" items="${report.counts}">
                <tr><td><c:out value="${entry.key}"/></td><td>${entry.value}</td></tr>
            </c:forEach>
            </tbody>
        </table>
    </c:if>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
