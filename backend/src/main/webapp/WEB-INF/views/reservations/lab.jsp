<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Lab reservations"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Lab reservations</h1>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <table>
        <thead><tr><th>Resource</th><th>User</th><th>From</th><th>To</th><th>Purpose</th><th>Status</th><th>Actions</th></tr></thead>
        <tbody>
        <c:forEach var="r" items="${reservations}">
            <tr>
                <td><c:out value="${r.resourceName}"/></td>
                <td><c:out value="${r.userName}"/></td>
                <td>${r.start}</td>
                <td>${r.end}</td>
                <td><c:out value="${r.purpose}"/></td>
                <td>${r.status}</td>
                <td>
                    <c:if test="${r.pending}">
                        <form method="post" action="/lab/reservations/${r.id}/approve">
                            <button type="submit">Approve</button>
                        </form>
                        <details>
                            <summary class="danger">Reject</summary>
                            <form method="post" action="/lab/reservations/${r.id}/reject">
                                <label>Reason <input name="reason" required></label>
                                <button type="submit" class="danger">Confirm</button>
                            </form>
                        </details>
                    </c:if>
                    <c:if test="${r.completable}">
                        <form method="post" action="/lab/reservations/${r.id}/complete">
                            <button type="submit">Complete</button>
                        </form>
                    </c:if>
                    <c:if test="${r.active}">
                        <details>
                            <summary class="danger">Cancel</summary>
                            <form method="post" action="/lab/reservations/${r.id}/cancel">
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
