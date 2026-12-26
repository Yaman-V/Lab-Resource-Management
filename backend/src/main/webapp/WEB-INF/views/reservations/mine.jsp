<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="My reservations"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>My reservations</h1>
    <p class="error" id="error" role="alert" hidden></p>
    <table id="reservations">
        <thead><tr><th>Resource</th><th>From</th><th>To</th><th>Status</th><th>Actions</th></tr></thead>
        <tbody></tbody>
    </table>
</section>
<script src="/js/reservations/mine.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
