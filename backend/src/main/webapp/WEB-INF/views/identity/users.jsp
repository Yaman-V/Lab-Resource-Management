<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Users"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Users</h1>
    <p class="error" id="users-error" role="alert" hidden></p>
    <table id="users" data-current-user="<c:out value='${pageContext.request.remoteUser}'/>">
        <thead>
            <tr><th>Name</th><th>Email</th><th>University ID</th><th>Role</th><th>Status</th><th>Actions</th></tr>
        </thead>
        <tbody></tbody>
    </table>
</section>
<template id="user-row">
    <tr>
        <td data-field="fullName"></td>
        <td data-field="email"></td>
        <td data-field="universityId"></td>
        <td>
            <select name="role">
                <option value="STUDENT">Student</option>
                <option value="FACULTY">Faculty member</option>
                <option value="LAB_ADMIN">Lab admin</option>
                <option value="SYSTEM_ADMIN">System admin</option>
            </select>
        </td>
        <td data-field="status"></td>
        <td class="actions">
            <button type="button" data-action="block">Block</button>
            <button type="button" data-action="unblock">Unblock</button>
            <button type="button" data-action="delete" class="danger">Delete</button>
        </td>
    </tr>
</template>
<script src="/js/identity/users.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
