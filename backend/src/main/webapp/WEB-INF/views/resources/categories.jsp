<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Resource categories"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Resource categories</h1>
    <form class="inline" method="post" action="/admin/categories">
        <label>New category <input name="name" required maxlength="120"></label>
        <button type="submit">Add category</button>
    </form>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <c:if test="${empty categories}"><p>No categories yet.</p></c:if>
    <ul class="departments">
        <c:forEach var="category" items="${categories}">
            <c:set var="categoryName"><c:out value="${category.name}"/></c:set>
            <li class="item-title">
                <span>${categoryName}</span>
                <details>
                    <summary aria-label="Rename ${categoryName}">Rename</summary>
                    <form class="inline" method="post" action="/admin/categories/${category.id}/rename">
                        <label>New name <input name="name" required maxlength="120" value="${categoryName}"></label>
                        <button type="submit">Save</button>
                    </form>
                </details>
                <details>
                    <summary class="danger" aria-label="Delete ${categoryName}">Delete</summary>
                    <form method="post" action="/admin/categories/${category.id}/delete">
                        <button type="submit" class="danger" aria-label="Confirm deleting ${categoryName}">Confirm</button>
                    </form>
                </details>
            </li>
        </c:forEach>
    </ul>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
