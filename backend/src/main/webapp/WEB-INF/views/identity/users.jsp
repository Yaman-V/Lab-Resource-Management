<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Users"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Users</h1>
    <p class="hint">Blocking or deleting a user also cancels their pending and approved reservations that have not ended. Unblocking does not restore them.</p>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <table>
        <thead>
            <tr><th>Name</th><th>Email</th><th>University ID</th><th>Role</th><th>Status</th><th>Actions</th></tr>
        </thead>
        <tbody>
        <c:forEach var="user" items="${users}">
            <c:set var="name"><c:out value="${user.fullName}"/></c:set>
            <tr>
                <td>${name}</td>
                <td><c:out value="${user.email}"/></td>
                <td><c:out value="${user.universityId}"/></td>
                <c:choose>
                    <c:when test="${user.email == pageContext.request.remoteUser}">
                        <td>${user.role.label}</td>
                        <td>${user.status.label}</td>
                        <td>Your account</td>
                    </c:when>
                    <c:otherwise>
                        <td>
                            <form class="role" method="post" action="/admin/users/${user.id}/role">
                                <select name="role" aria-label="Role of ${name}">
                                    <c:forEach var="role" items="${roles}">
                                        <option value="${role}" ${role == user.role ? 'selected' : ''}>${role.label}</option>
                                    </c:forEach>
                                </select>
                                <button type="submit" aria-label="Save role of ${name}">Save</button>
                            </form>
                        </td>
                        <td>${user.status.label}</td>
                        <td class="actions">
                            <c:choose>
                                <c:when test="${user.status == 'ACTIVE'}">
                                    <form method="post" action="/admin/users/${user.id}/block">
                                        <button type="submit" aria-label="Block ${name}">Block</button>
                                    </form>
                                </c:when>
                                <c:otherwise>
                                    <form method="post" action="/admin/users/${user.id}/unblock">
                                        <button type="submit" aria-label="Unblock ${name}">Unblock</button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                            <details>
                                <summary class="danger" aria-label="Delete ${name}">Delete</summary>
                                <form method="post" action="/admin/users/${user.id}/delete">
                                    <button type="submit" class="danger" aria-label="Confirm deleting ${name}">Confirm</button>
                                </form>
                            </details>
                        </td>
                    </c:otherwise>
                </c:choose>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
