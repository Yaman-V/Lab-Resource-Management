<%@ include file="/WEB-INF/views/common/prelude.jspf" %>
<c:set var="title" value="Faculties and departments"/>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<section class="card wide">
    <h1>Faculties and departments</h1>
    <form id="add-faculty" class="inline" method="post">
        <label>New faculty <input name="name" required maxlength="120"></label>
        <button type="submit">Add faculty</button>
    </form>
    <p class="error" id="faculties-error" role="alert" hidden></p>
    <div id="faculties"></div>
</section>
<template id="faculty-template">
    <section class="faculty" data-path="/admin/faculties/">
        <div class="item-title">
            <h2 data-field="name"></h2>
            <button type="button" data-action="rename">Rename</button>
            <button type="button" data-action="delete" class="danger">Delete</button>
        </div>
        <ul class="departments"></ul>
        <form class="inline" method="post">
            <label>New department <input name="name" required maxlength="120"></label>
            <button type="submit">Add department</button>
        </form>
    </section>
</template>
<template id="department-template">
    <li data-path="/admin/departments/">
        <span data-field="name"></span>
        <button type="button" data-action="rename">Rename</button>
        <button type="button" data-action="delete" class="danger">Delete</button>
    </li>
</template>
<script src="/js/identity/faculties.js" defer></script>
<%@ include file="/WEB-INF/views/common/footer.jspf" %>
