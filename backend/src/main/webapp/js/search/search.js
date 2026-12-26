const form = document.getElementById('search-form');
const results = document.getElementById('results');
const summary = document.getElementById('search-summary');
const errorMessage = document.getElementById('search-error');
const rowTemplate = document.getElementById('result-row');
const typeNames = { LABORATORY: 'Laboratory', COMPUTER_WORKSTATION: 'Computer workstation',
    SCIENTIFIC_EQUIPMENT: 'Scientific equipment', MEETING_ROOM: 'Meeting room' };
const statusNames = { AVAILABLE: 'Available', UNAVAILABLE: 'Unavailable', UNDER_MAINTENANCE: 'Under maintenance' };
const departmentNames = new Map();

// The filters live in the page URL (the form submits with GET), so a search can be refreshed, shared or gone back to.
const filters = new URLSearchParams([...new URLSearchParams(location.search)].filter(([, value]) => value.trim() !== ''));

function resultRow(resource) {
    const row = rowTemplate.content.firstElementChild.cloneNode(true);
    const shown = {
        ...resource,
        type: typeNames[resource.type],
        department: departmentNames.get(resource.departmentId) ?? '',
        capacity: resource.capacity ?? '',
        hours: `${resource.openTime.slice(0, 5)}-${resource.closeTime.slice(0, 5)}`,
        status: statusNames[resource.status],
    };
    row.querySelectorAll('[data-field]').forEach(field => field.textContent = shown[field.dataset.field]);
    return row;
}

function showResults(resources) {
    results.tBodies[0].replaceChildren(...resources.map(resultRow));
    results.hidden = resources.length === 0;
    summary.textContent = resources.length === 0 ? 'No resources match these filters.'
        : `${resources.length} resource${resources.length === 1 ? '' : 's'} found.`;
}

async function loadPage() {
    const faculties = await api('GET', '/auth/register');
    faculties.forEach(faculty => {
        const group = document.createElement('optgroup');
        group.label = faculty.name;
        group.append(...faculty.departments.map(department => new Option(department.name, department.id)));
        faculty.departments.forEach(department => departmentNames.set(department.id, department.name));
        form.elements.departmentId.append(group);
    });
    // A filter the form cannot show (unknown field, or a type/department with no option) is dropped,
    // so the results always match what the form displays.
    [...filters].forEach(([key, value]) => {
        if (form.elements[key]) {
            form.elements[key].value = value;
        }
        if (form.elements[key]?.value !== value) {
            filters.delete(key);
        }
    });
    showResults(await api('GET', '/search/resources?' + filters));
}

loadPage().catch(error => showError(errorMessage, error));
