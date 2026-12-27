<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Reservation"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <p><a href="/reservations">Back to my reservations</a></p>
    <h1 id="name">Reservation</h1>
    <p class="error" id="error" role="alert" hidden></p>
    <dl class="details" id="details"></dl>
    <h2>History</h2>
    <ul id="history"></ul>
</section>
<script src="/js/reservations/detail.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
