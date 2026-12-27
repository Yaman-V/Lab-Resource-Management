<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Log in"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<form class="card" method="post" action="/login">
    <h1>Log in</h1>
    <c:if test="${param.registered == 'true'}"><p class="notice">Your account was created. Please log in.</p></c:if>
    <label>Email <input name="email" type="email" required autocomplete="username" autofocus value="<c:out value='${param.email}'/>"></label>
    <label>Password <input name="password" type="password" required autocomplete="current-password"></label>
    <button type="submit">Log in</button>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <p>No account yet? <a href="/register">Register</a></p>
</form>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
