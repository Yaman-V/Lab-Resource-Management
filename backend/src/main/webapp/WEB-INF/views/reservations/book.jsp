<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Book a resource"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card">
    <h1>Book a resource</h1>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <form method="post" action="/reservations/new">
        <label>Resource
            <select name="resourceId" required>
                <c:forEach var="resource" items="${resources}">
                    <option value="${resource.id}" ${param.resourceId == resource.id ? 'selected' : ''}><c:out value="${resource.label}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>Date <input type="date" name="date" min="${today}" value="<c:out value='${param.date}'/>" required></label>
        <label>From
            <select name="start" required>
                <option value="">Choose</option>
                <c:forEach var="time" items="${times}">
                    <option ${param.start == time ? 'selected' : ''}>${time}</option>
                </c:forEach>
            </select>
        </label>
        <c:if test="${not sameDayOnly}">
            <label>End date (leave empty for the same day) <input type="date" name="endDate" min="${today}" value="<c:out value='${param.endDate}'/>"></label>
        </c:if>
        <label>To
            <select name="end" required>
                <option value="">Choose</option>
                <c:forEach var="time" items="${times}">
                    <option ${param.end == time ? 'selected' : ''}>${time}</option>
                </c:forEach>
            </select>
        </label>
        <label>Purpose <textarea name="purpose" maxlength="500" required><c:out value="${param.purpose}"/></textarea></label>
        <button type="submit">Request booking</button>
    </form>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
