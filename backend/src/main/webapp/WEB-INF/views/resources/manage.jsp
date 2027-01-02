<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Manage resources"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<h1>Manage resources</h1>
<p><a href="/resources">Resource catalog</a></p>
<c:if test="${not empty notice}"><p class="notice" role="status"><c:out value="${notice}"/></p></c:if>
<c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
<p><a class="button-link" href="/lab/resources/new">Create resource</a></p>

<section class="card wide">
    <h2>Managed resources</h2>
    <c:choose>
        <c:when test="${empty resources}">
            <p>No managed resources yet.</p>
        </c:when>
        <c:otherwise>
            <ul class="resource-list">
                <c:forEach var="resource" items="${resources}">
                    <li class="resource-item">
                        <h3><c:out value="${resource.name}"/></h3>
                        <p><c:out value="${resource.typeLabel}"/> &middot;
                            <c:if test="${not empty resource.categoryName}"><c:out value="${resource.categoryName}"/> &middot;</c:if>
                            <c:out value="${resource.departmentName}"/> &middot;
                            <c:out value="${resource.statusLabel}"/></p>
                        <div class="resource-actions">
                            <a href="/lab/resources/${resource.id}/edit">Edit</a>
                            <a href="/lab/resources/${resource.id}/history">History</a>
                            <a href="/lab/resources/${resource.id}/utilization">Utilization</a>
                            <form method="post" action="/lab/resources/${resource.id}/delete">
                                <button type="submit" class="danger">Delete</button>
                            </form>
                            <c:if test="${resource.statusKey eq 'INACTIVE'}">
                                <form method="post" action="/lab/resources/${resource.id}/status/activate">
                                    <button type="submit">Activate</button>
                                </form>
                            </c:if>
                            <c:if test="${resource.statusKey ne 'INACTIVE' and resource.statusKey ne 'UNDER_MAINTENANCE'}">
                                <form method="post" action="/lab/resources/${resource.id}/status/deactivate">
                                    <button type="submit">Deactivate</button>
                                </form>
                            </c:if>
                            <c:if test="${resource.statusKey eq 'AVAILABLE'}">
                                <form method="post" action="/lab/resources/${resource.id}/status/unavailable">
                                    <button type="submit">Mark unavailable</button>
                                </form>
                            </c:if>
                            <c:if test="${resource.statusKey eq 'UNAVAILABLE'}">
                                <form method="post" action="/lab/resources/${resource.id}/status/available">
                                    <button type="submit">Mark available</button>
                                </form>
                            </c:if>
                            <a href="/lab/resources?maintenanceFor=${resource.id}">Manage maintenance</a>
                        </div>
                    </li>
                </c:forEach>
            </ul>
        </c:otherwise>
    </c:choose>
</section>

<c:if test="${not empty maintenanceResourceId}">
    <section class="card wide">
        <h2>Maintenance windows</h2>
        <p><a href="/lab/resources">Close maintenance panel</a></p>
        <c:if test="${not empty validationErrors}">
            <ul class="error" role="alert">
                <c:forEach var="validationError" items="${validationErrors}">
                    <li><c:out value="${validationError}"/></li>
                </c:forEach>
            </ul>
        </c:if>
        <form method="post" action="/lab/resources/${maintenanceResourceId}/maintenance">
            <label>Starts
                <input name="startTime" type="datetime-local" value="${maintenanceForm.startTime}" required>
            </label>
            <label>Ends
                <input name="endTime" type="datetime-local" value="${maintenanceForm.endTime}" required>
            </label>
            <label>Reason (optional)
                <textarea name="reason"><c:out value="${maintenanceForm.reason}"/></textarea>
            </label>
            <button type="submit">Schedule maintenance</button>
        </form>
        <h3>Scheduled windows</h3>
        <c:choose>
            <c:when test="${empty maintenanceWindows}">
                <p>No maintenance windows scheduled.</p>
            </c:when>
            <c:otherwise>
                <ul>
                    <c:forEach var="window" items="${maintenanceWindows}">
                        <li>
                            <p><c:out value="${window.startTime}"/> &ndash; <c:out value="${window.endTime}"/></p>
                            <c:if test="${not empty window.reason}"><p><c:out value="${window.reason}"/></p></c:if>
                            <form method="post" action="/lab/resources/${maintenanceResourceId}/maintenance/${window.id}/delete">
                                <button type="submit" class="danger">Delete window</button>
                            </form>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>
    </section>
</c:if>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
