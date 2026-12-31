<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Search resources"/>
<c:set var="noJavaScript" value="${true}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Search resources</h1>
    <c:if test="${pageContext.request.isUserInRole('STUDENT')}">
        <p class="hint">Students can use the resources of their own department, so only those are listed.</p>
    </c:if>
    <form class="filters" action="/search">
        <label>Name <input name="name" maxlength="150" value="<c:out value='${param.name}'/>"></label>
        <label>Type
            <select name="type">
                <option value="">Any type</option>
                <option value="LABORATORY" ${param.type == 'LABORATORY' ? 'selected' : ''}>Laboratory</option>
                <option value="COMPUTER_WORKSTATION" ${param.type == 'COMPUTER_WORKSTATION' ? 'selected' : ''}>Computer workstation</option>
                <option value="SCIENTIFIC_EQUIPMENT" ${param.type == 'SCIENTIFIC_EQUIPMENT' ? 'selected' : ''}>Scientific equipment</option>
                <option value="MEETING_ROOM" ${param.type == 'MEETING_ROOM' ? 'selected' : ''}>Meeting room</option>
            </select>
        </label>
        <label>Faculty
            <select name="facultyId">
                <option value="">Any faculty</option>
                <c:forEach var="faculty" items="${faculties}">
                    <option value="${faculty.id}" ${faculty.id.toString() == param.facultyId ? 'selected' : ''}><c:out value="${faculty.name}"/></option>
                </c:forEach>
            </select>
        </label>
        <label>Department
            <select name="departmentId">
                <option value="">Any department</option>
                <c:forEach var="faculty" items="${faculties}">
                    <optgroup label="<c:out value='${faculty.name}'/>">
                        <c:forEach var="department" items="${faculty.departments}">
                            <option value="${department.id}" ${department.id.toString() == param.departmentId ? 'selected' : ''}><c:out value="${department.name}"/></option>
                        </c:forEach>
                    </optgroup>
                </c:forEach>
            </select>
        </label>
        <label>Location <input name="location" maxlength="200" value="<c:out value='${param.location}'/>"></label>
        <label>Minimum capacity <input name="minCapacity" type="number" min="1" value="<c:out value='${param.minCapacity}'/>"></label>
        <label>Specifications <input name="specs" maxlength="200" placeholder="e.g. ubuntu, projector" value="<c:out value='${param.specs}'/>"></label>
        <label>Free on <input name="date" type="date" value="<c:out value='${param.date}'/>"></label>
        <label>From <input name="from" type="time" value="<c:out value='${param.from}'/>"></label>
        <label>To <input name="to" type="time" value="<c:out value='${param.to}'/>"></label>
        <label class="checkbox"><input name="availableNow" type="checkbox" value="true" ${param.availableNow == 'true' ? 'checked' : ''}> Available now</label>
        <button type="submit">Search</button>
        <a class="button-link" href="/search">Reset</a>
    </form>
    <c:if test="${not empty error}"><p class="error" role="alert"><c:out value="${error}"/></p></c:if>
    <c:if test="${results != null}">
        <p role="status">
            <c:choose>
                <c:when test="${empty results}">No resources match these filters.</c:when>
                <c:otherwise>${results.size()} resource${results.size() == 1 ? '' : 's'} found.</c:otherwise>
            </c:choose>
        </p>
    </c:if>
    <c:if test="${not empty results}">
        <table>
            <thead>
                <tr><th>Name</th><th>Type</th><th>Department</th><th>Location</th><th>Capacity</th><th>Open</th><th>Status</th></tr>
            </thead>
            <tbody>
            <c:forEach var="resource" items="${results}">
                <tr>
                    <td><a href="/resources/${resource.id}"><c:out value="${resource.name}"/></a></td>
                    <td>${resource.type}</td>
                    <td><c:out value="${resource.department}"/></td>
                    <td><c:out value="${resource.location}"/></td>
                    <td>${resource.capacity}</td>
                    <td class="nowrap">${resource.hours}</td>
                    <td>${resource.status}</td>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </c:if>
</section>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
