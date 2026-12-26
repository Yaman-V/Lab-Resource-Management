<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Log in"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<form id="login-form" class="card" method="post">
    <h1>Log in</h1>
    <c:if test="${param.registered == 'true'}"><p class="notice">Your account was created. Please log in.</p></c:if>
    <label>Email <input name="email" type="email" required autocomplete="username" autofocus></label>
    <label>Password <input name="password" type="password" required autocomplete="current-password"></label>
    <button type="submit">Log in</button>
    <p class="error" id="login-error" role="alert" hidden>Wrong email or password, or the account is blocked.</p>
    <p>No account yet? <a href="/register">Register</a></p>
</form>
<script src="/js/identity/login.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
