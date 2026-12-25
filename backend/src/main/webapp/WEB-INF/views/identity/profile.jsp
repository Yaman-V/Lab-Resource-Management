<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="My profile"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card">
    <h1>My profile</h1>
    <dl class="details">
        <dt>Name</dt><dd data-field="fullName"></dd>
        <dt>Email</dt><dd data-field="email"></dd>
        <dt>University ID</dt><dd data-field="universityId"></dd>
        <dt>Role</dt><dd data-field="role"></dd>
        <dt>Faculty</dt><dd data-field="facultyName"></dd>
        <dt>Department</dt><dd data-field="departmentName"></dd>
        <dt>Member since</dt><dd data-field="createdAt"></dd>
    </dl>
</section>
<form id="profile-form" class="card" method="post">
    <h2>Edit profile</h2>
    <label>Full name <input name="fullName" required maxlength="150" autocomplete="name"></label>
    <p class="hint">Fill in both password fields to change your password, or leave both empty to keep it.</p>
    <label>Current password <input name="currentPassword" type="password" autocomplete="current-password"></label>
    <label>New password <input name="newPassword" type="password" minlength="8" autocomplete="new-password"></label>
    <button type="submit">Save</button>
    <p class="notice" id="profile-saved" role="status" hidden></p>
    <p class="error" id="profile-error" role="alert" hidden></p>
</form>
<script src="/js/identity/profile.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
