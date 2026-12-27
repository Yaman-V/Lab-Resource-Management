<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Book a resource"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card">
    <h1>Book a resource</h1>
    <p class="error" id="error" role="alert" hidden></p>
    <p class="notice" id="notice" role="status" hidden></p>
    <form id="book-form">
        <label>Resource <select name="resourceId" required></select></label>
        <label>Date <input type="date" name="date" required></label>
        <label>From <select name="start" required></select></label>
        <label>To <select name="end" required></select></label>
        <label>Purpose <textarea name="purpose" required></textarea></label>
        <button type="submit">Request booking</button>
    </form>
</section>
<script src="/js/reservations/book.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
