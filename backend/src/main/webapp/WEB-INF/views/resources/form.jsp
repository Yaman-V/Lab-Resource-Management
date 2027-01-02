<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="${empty editingId ? 'Create resource' : 'Edit resource'}"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<p><a href="/lab/resources">Back to managed resources</a></p>
<h1><c:out value="${title}"/></h1>
<c:if test="${not empty formError}"><p class="error" role="alert"><c:out value="${formError}"/></p></c:if>
<c:if test="${not empty validationErrors}">
    <ul class="error" role="alert">
        <c:forEach var="validationError" items="${validationErrors}">
            <li><c:out value="${validationError}"/></li>
        </c:forEach>
    </ul>
</c:if>

<c:if test="${empty editingId}">
    <section class="card wide">
        <h2>Choose resource type</h2>
        <nav class="type-links">
            <a href="/lab/resources/new?type=LABORATORY">Laboratory</a>
            <a href="/lab/resources/new?type=COMPUTER_WORKSTATION">Computer workstation</a>
            <a href="/lab/resources/new?type=SCIENTIFIC_EQUIPMENT">Scientific equipment</a>
            <a href="/lab/resources/new?type=MEETING_ROOM">Meeting room</a>
        </nav>
    </section>
</c:if>

<form class="card wide" method="post" enctype="multipart/form-data" action="<c:out value='${formAction}'/>">
    <c:choose>
        <c:when test="${not empty editingId}">
            <p>Type: <c:out value="${resourceTypeLabel}"/> (cannot be changed)</p>
            <input type="hidden" name="type" value="<c:out value='${resourceForm.type}'/>">
        </c:when>
        <c:otherwise>
            <input type="hidden" name="type" value="<c:out value='${resourceForm.type}'/>">
            <p>Selected type: <c:out value="${resourceTypeLabel}"/></p>
        </c:otherwise>
    </c:choose>
    <label>Name
        <input name="name" value="<c:out value='${resourceForm.name}'/>" required maxlength="150">
    </label>
    <label>Description
        <textarea name="description"><c:out value="${resourceForm.description}"/></textarea>
    </label>
    <c:choose>
        <c:when test="${systemAdmin and empty editingId}">
            <label>Department
                <select name="departmentId" required>
                    <option value="">Choose a department</option>
                    <c:forEach var="faculty" items="${faculties}">
                        <optgroup label="<c:out value='${faculty.name}'/>">
                            <c:forEach var="department" items="${faculty.departments}">
                                <option value="${department.id}" ${department.id == resourceForm.departmentId ? 'selected' : ''}>
                                    <c:out value="${department.name}"/>
                                </option>
                            </c:forEach>
                        </optgroup>
                    </c:forEach>
                </select>
            </label>
        </c:when>
        <c:when test="${not empty editingId}">
            <p>Department: <c:out value="${resourceForm.departmentName}"/> (fixed)</p>
        </c:when>
        <c:otherwise>
            <p>Department: <c:out value="${resourceForm.departmentName}"/> (fixed)</p>
        </c:otherwise>
    </c:choose>
    <label>Category
        <select name="categoryId">
            <option value="">No category</option>
            <c:forEach var="category" items="${categories}">
                <option value="${category.id}" ${category.id == resourceForm.categoryId ? 'selected' : ''}><c:out value="${category.name}"/></option>
            </c:forEach>
        </select>
    </label>
    <label>Location
        <input name="location" value="<c:out value='${resourceForm.location}'/>" maxlength="200">
    </label>
    <label>Capacity
        <input name="capacity" type="number" min="1" value="<c:out value='${resourceForm.capacity}'/>">
    </label>
    <label>Opens
        <input name="openTime" type="time" value="<c:out value='${resourceForm.openTime}'/>" required>
    </label>
    <label>Closes
        <input name="closeTime" type="time" value="<c:out value='${resourceForm.closeTime}'/>" required>
    </label>
    <c:if test="${not empty resourceImageUrl}">
        <p>Current image</p>
        <img class="resource-image" src="<c:out value='${resourceImageUrl}'/>" alt="Current resource image">
        <label class="checkbox"><input type="checkbox" name="removeImage" value="true"> Remove current image</label>
    </c:if>
    <label>Resource image (JPG or PNG, up to 5 MB)
        <input name="image" type="file" accept="image/jpeg,image/png,.jpg,.jpeg,.png">
    </label>

    <fieldset>
        <legend><c:out value="${resourceTypeLabel}"/> details</legend>
        <c:choose>
            <c:when test="${resourceTypeKey eq 'LABORATORY'}">
                <label>Lab number
                    <input name="labNumber" value="<c:out value='${resourceForm.labNumber}'/>" maxlength="30">
                </label>
                <label>Lab supervisor
                    <input name="labSupervisor" value="<c:out value='${resourceForm.labSupervisor}'/>" maxlength="150">
                </label>
                <label>Available workstations
                    <input name="availableWorkstations" type="number" min="1" value="<c:out value='${resourceForm.availableWorkstations}'/>">
                </label>
                <label>Supported activities
                    <textarea name="supportedActivities"><c:out value="${resourceForm.supportedActivities}"/></textarea>
                </label>
            </c:when>
            <c:when test="${resourceTypeKey eq 'COMPUTER_WORKSTATION'}">
                <label>Computer specifications
                    <textarea name="computerSpecifications"><c:out value="${resourceForm.computerSpecifications}"/></textarea>
                </label>
                <label>Installed software
                    <textarea name="installedSoftware"><c:out value="${resourceForm.installedSoftware}"/></textarea>
                </label>
                <label>Operating system
                    <input name="operatingSystem" value="<c:out value='${resourceForm.operatingSystem}'/>" maxlength="100">
                </label>
            </c:when>
            <c:when test="${resourceTypeKey eq 'SCIENTIFIC_EQUIPMENT'}">
                <label>Equipment model
                    <input name="equipmentModel" value="<c:out value='${resourceForm.equipmentModel}'/>" maxlength="100">
                </label>
                <label>Serial number
                    <input name="equipmentSerialNumber" value="<c:out value='${resourceForm.equipmentSerialNumber}'/>" maxlength="100">
                </label>
                <label>Usage instructions
                    <textarea name="usageInstructions"><c:out value="${resourceForm.usageInstructions}"/></textarea>
                </label>
                <label>Required training
                    <textarea name="requiredTraining"><c:out value="${resourceForm.requiredTraining}"/></textarea>
                </label>
            </c:when>
            <c:when test="${resourceTypeKey eq 'MEETING_ROOM'}">
                <label>Room number
                    <input name="roomNumber" value="<c:out value='${resourceForm.roomNumber}'/>" maxlength="30">
                </label>
                <label>Seating capacity
                    <input name="seatingCapacity" type="number" min="1" value="<c:out value='${resourceForm.seatingCapacity}'/>">
                </label>
                <label>Available facilities
                    <textarea name="availableFacilities"><c:out value="${resourceForm.availableFacilities}"/></textarea>
                </label>
            </c:when>
        </c:choose>
    </fieldset>
    <button type="submit"><c:out value="${empty editingId ? 'Create resource' : 'Save changes'}"/></button>
</form>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
