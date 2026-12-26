<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Register"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<form id="register-form" class="card" method="post">
    <h1>Create an account</h1>
    <label>Full name <input name="fullName" required maxlength="150" autocomplete="name"></label>
    <label>Email <input name="email" type="email" required maxlength="150" autocomplete="email"></label>
    <label>Password <input name="password" type="password" required minlength="8" autocomplete="new-password"></label>
    <label>University ID <input name="universityId" required maxlength="30"></label>
    <label>I am a
        <select name="role" required>
            <option value="STUDENT">Student</option>
            <option value="FACULTY">Faculty member</option>
        </select>
    </label>
    <label>Faculty
        <select name="facultyId" required><option value="">Choose a faculty</option></select>
    </label>
    <label>Department
        <select name="departmentId" required><option value="">Choose a faculty first</option></select>
    </label>
    <button type="submit">Register</button>
    <p class="error" id="register-error" role="alert" hidden></p>
    <p>Already registered? <a href="/login">Log in</a></p>
</form>
<script src="/js/identity/register.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
