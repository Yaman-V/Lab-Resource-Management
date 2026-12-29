<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Booking settings"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<form class="card" method="post" action="/admin/settings">
    <h1>Booking settings</h1>
    <label>Time slot length
        <select name="slotMinutes">
            <c:forEach var="minutes" items="5,10,15,20,30,60">
                <option value="${minutes}" ${minutes == slotMinutes ? 'selected' : ''}>${minutes} minutes</option>
            </c:forEach>
        </select>
    </label>
    <label>Longest booking (hours) <input name="maxBookingHours" type="number" min="1" max="24" required value="${maxBookingHours}"></label>
    <%-- An unticked checkbox sends nothing; Spring reads this marker field as "sameDayOnly is false". --%>
    <input type="hidden" name="_sameDayOnly" value="on">
    <label class="checkbox"><input name="sameDayOnly" type="checkbox" ${sameDayOnly ? 'checked' : ''}> A booking must start and end on the same day</label>
    <button type="submit">Save</button>
    <c:if test="${not empty saved}"><p class="notice" role="status"><c:out value="${saved}"/></p></c:if>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
</form>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
