<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Register"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<form class="card" method="post" action="/register">
    <h1>Create an account</h1>
    <label>Full name <input name="fullName" required maxlength="150" autocomplete="name" value="<c:out value='${form.fullName}'/>"></label>
    <label>Email <input name="email" type="email" required maxlength="150" autocomplete="email" value="<c:out value='${form.email}'/>"></label>
    <label>Password <input name="password" type="password" required minlength="8" autocomplete="new-password"></label>
    <label>University ID <input name="universityId" required maxlength="30" value="<c:out value='${form.universityId}'/>"></label>
    <label>I am a
        <select name="role" required>
            <option value="STUDENT">Student</option>
            <option value="FACULTY" ${form.role == 'FACULTY' ? 'selected' : ''}>Faculty member</option>
        </select>
    </label>
    <label>Department
        <select name="departmentId" required>
            <option value="">Choose a department</option>
            <c:forEach var="faculty" items="${faculties}">
                <optgroup label="<c:out value='${faculty.name}'/>">
                    <c:forEach var="department" items="${faculty.departments}">
                        <option value="${department.id}" ${department.id == form.departmentId ? 'selected' : ''}><c:out value="${department.name}"/></option>
                    </c:forEach>
                </optgroup>
            </c:forEach>
        </select>
    </label>
    <button type="submit">Register</button>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <p>Already registered? <a href="/login">Log in</a></p>
</form>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
