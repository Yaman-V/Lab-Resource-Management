<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Booking settings"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<form id="settings-form" class="card" method="post">
    <h1>Booking settings</h1>
    <label>Time slot length
        <select name="slotMinutes">
            <c:forEach var="minutes" items="5,10,15,20,30,60">
                <option value="${minutes}">${minutes} minutes</option>
            </c:forEach>
        </select>
    </label>
    <label>Longest booking (hours) <input name="maxBookingHours" type="number" min="1" max="24" required></label>
    <label class="checkbox"><input name="sameDayOnly" type="checkbox"> A booking must start and end on the same day</label>
    <button type="submit">Save</button>
    <p class="notice" id="settings-saved" role="status" hidden></p>
    <p class="error" id="settings-error" role="alert" hidden></p>
</form>
<script src="/js/identity/settings.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
