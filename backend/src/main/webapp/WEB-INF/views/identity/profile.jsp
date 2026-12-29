<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="My profile"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card">
    <h1>My profile</h1>
    <dl class="details">
        <dt>Name</dt><dd><c:out value="${profile.fullName}"/></dd>
        <dt>Email</dt><dd><c:out value="${profile.email}"/></dd>
        <dt>University ID</dt><dd><c:out value="${profile.universityId}"/></dd>
        <dt>Role</dt><dd><c:out value="${profile.role.label}"/></dd>
        <dt>Faculty</dt><dd><c:out value="${profile.facultyName}"/></dd>
        <dt>Department</dt><dd><c:out value="${profile.departmentName}"/></dd>
        <dt>Member since</dt><dd><c:out value="${profile.memberSince}"/></dd>
    </dl>
</section>
<form class="card" method="post" action="/profile">
    <h2>Edit profile</h2>
    <label>Full name <input name="fullName" required maxlength="150" autocomplete="name" value="<c:out value='${fullName}'/>"></label>
    <p class="hint">Fill in both password fields to change your password, or leave both empty to keep it.</p>
    <label>Current password <input name="currentPassword" type="password" autocomplete="current-password"></label>
    <label>New password <input name="newPassword" type="password" minlength="8" autocomplete="new-password"></label>
    <button type="submit">Save</button>
    <c:if test="${not empty saved}"><p class="notice" role="status"><c:out value="${saved}"/></p></c:if>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
</form>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
