const list = document.getElementById('faculties');
const addFacultyForm = document.getElementById('add-faculty');
const errorMessage = document.getElementById('faculties-error');

function fromTemplate(templateId, item) {
    const element = document.getElementById(templateId).content.firstElementChild.cloneNode(true);
    element.dataset.id = item.id;
    element.querySelector('[data-field=name]').textContent = item.name;
    element.querySelectorAll('[data-action]').forEach(button => button.setAttribute('aria-label', `${button.textContent} ${item.name}`));
    return element;
}

function facultySection(faculty) {
    const section = fromTemplate('faculty-template', faculty);
    section.querySelector('ul').append(...faculty.departments.map(department => fromTemplate('department-template', department)));
    section.querySelector('input').setAttribute('aria-label', 'New department in ' + faculty.name);
    section.querySelector('button[type=submit]').setAttribute('aria-label', 'Add department to ' + faculty.name);
    return section;
}

function loadFaculties() {
    return api('GET', '/admin/faculties')
        .then(faculties => list.replaceChildren(...faculties.map(facultySection)))
        .catch(error => showError(errorMessage, error));
}

// Sends one change and, when it succeeds, reloads the list so it shows what the server holds.
// A failed change leaves the page as it is, so typed names are kept. Resolves true on success.
async function change(method, path, body) {
    errorMessage.hidden = true;
    try {
        await api(method, path, body);
        await loadFaculties();
        return true;
    } catch (error) {
        showError(errorMessage, error);
        return false;
    }
}

async function addFromForm(event, path) {
    event.preventDefault();
    const form = event.target;
    event.submitter.disabled = true;
    if (await change('POST', path, { name: form.elements.name.value })) {
        form.reset();
    }
    event.submitter.disabled = false;
    form.elements.name.focus();
}

addFacultyForm.addEventListener('submit', event => addFromForm(event, '/admin/faculties'));

list.addEventListener('submit', async event => {
    const facultyId = event.target.closest('[data-id]').dataset.id;
    await addFromForm(event, `/admin/faculties/${facultyId}/departments`);
    list.querySelector(`.faculty[data-id="${facultyId}"] input`).focus();
});

list.addEventListener('click', event => {
    const action = event.target.dataset.action;
    if (!action) {
        return;
    }
    const item = event.target.closest('[data-id]');
    const name = item.querySelector('[data-field=name]').textContent;
    const path = item.dataset.path + item.dataset.id;
    if (action === 'rename') {
        const newName = prompt(`New name for ${name}`, name);
        if (newName) {
            change('PUT', path, { name: newName });
        }
    } else if (confirm(`Delete ${name}?`)) {
        change('DELETE', path);
    }
});

loadFaculties();
