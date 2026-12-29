<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Faculties and departments"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Faculties and departments</h1>
    <form class="inline" method="post" action="/admin/faculties">
        <label>New faculty <input name="name" required maxlength="120"></label>
        <button type="submit">Add faculty</button>
    </form>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <c:forEach var="faculty" items="${faculties}">
        <c:set var="facultyName"><c:out value="${faculty.name}"/></c:set>
        <section class="faculty">
            <div class="item-title">
                <h2>${facultyName}</h2>
                <details>
                    <summary aria-label="Rename ${facultyName}">Rename</summary>
                    <form class="inline" method="post" action="/admin/faculties/${faculty.id}/rename">
                        <label>New name <input name="name" required maxlength="120" value="${facultyName}"></label>
                        <button type="submit">Save</button>
                    </form>
                </details>
                <details>
                    <summary class="danger" aria-label="Delete ${facultyName}">Delete</summary>
                    <form method="post" action="/admin/faculties/${faculty.id}/delete">
                        <button type="submit" class="danger" aria-label="Confirm deleting ${facultyName}">Confirm</button>
                    </form>
                </details>
            </div>
            <ul class="departments">
                <c:forEach var="department" items="${faculty.departments}">
                    <c:set var="departmentName"><c:out value="${department.name}"/></c:set>
                    <li class="item-title">
                        <span>${departmentName}</span>
                        <details>
                            <summary aria-label="Rename ${departmentName}">Rename</summary>
                            <form class="inline" method="post" action="/admin/departments/${department.id}/rename">
                                <label>New name <input name="name" required maxlength="120" value="${departmentName}"></label>
                                <button type="submit">Save</button>
                            </form>
                        </details>
                        <details>
                            <summary class="danger" aria-label="Delete ${departmentName}">Delete</summary>
                            <form method="post" action="/admin/departments/${department.id}/delete">
                                <button type="submit" class="danger" aria-label="Confirm deleting ${departmentName}">Confirm</button>
                            </form>
                        </details>
                    </li>
                </c:forEach>
            </ul>
            <form class="inline" method="post" action="/admin/faculties/${faculty.id}/departments">
                <label>New department <input name="name" required maxlength="120" aria-label="New department in ${facultyName}"></label>
                <button type="submit" aria-label="Add department to ${facultyName}">Add department</button>
            </form>
        </section>
    </c:forEach>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
