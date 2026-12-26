<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Search resources"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Search resources</h1>
    <form id="search-form" class="filters" action="/search">
        <label>Name <input name="name" maxlength="150"></label>
        <label>Type
            <select name="type">
                <option value="">Any type</option>
                <option value="LABORATORY">Laboratory</option>
                <option value="COMPUTER_WORKSTATION">Computer workstation</option>
                <option value="SCIENTIFIC_EQUIPMENT">Scientific equipment</option>
                <option value="MEETING_ROOM">Meeting room</option>
            </select>
        </label>
        <label>Department
            <select name="departmentId"><option value="">Any department</option></select>
        </label>
        <label>Location <input name="location" maxlength="200"></label>
        <label>Minimum capacity <input name="minCapacity" type="number" min="1"></label>
        <label>Specifications <input name="specs" maxlength="200" placeholder="e.g. ubuntu, projector"></label>
        <button type="submit">Search</button>
    </form>
    <p class="error" id="search-error" role="alert" hidden></p>
    <p id="search-summary" role="status"></p>
    <table id="results" hidden>
        <thead>
            <tr><th>Name</th><th>Type</th><th>Department</th><th>Location</th><th>Capacity</th><th>Open</th><th>Status</th></tr>
        </thead>
        <tbody></tbody>
    </table>
</section>
<template id="result-row">
    <tr>
        <td data-field="name"></td>
        <td data-field="type"></td>
        <td data-field="department"></td>
        <td data-field="location"></td>
        <td data-field="capacity"></td>
        <td data-field="hours" class="nowrap"></td>
        <td data-field="status"></td>
    </tr>
</template>
<script src="/js/search/search.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
