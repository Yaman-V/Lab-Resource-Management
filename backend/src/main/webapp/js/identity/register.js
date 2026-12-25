const form = document.getElementById('register-form');
const facultySelect = form.elements.facultyId;
const departmentSelect = form.elements.departmentId;
const errorMessage = document.getElementById('register-error');
let faculties = [];

api('GET', '/auth/register').then(list => {
    faculties = list;
    facultySelect.append(...list.map(faculty => new Option(faculty.name, faculty.id)));
}).catch(error => showError(errorMessage, error));

facultySelect.addEventListener('change', () => {
    const faculty = faculties.find(f => String(f.id) === facultySelect.value);
    departmentSelect.replaceChildren(new Option(faculty ? 'Choose a department' : 'Choose a faculty first', ''),
        ...(faculty?.departments ?? []).map(department => new Option(department.name, department.id)));
});

form.addEventListener('submit', async event => {
    event.preventDefault();
    try {
        await api('POST', '/auth/register', Object.fromEntries(new FormData(form)));
        location.href = '/login?registered=true';
    } catch (error) {
        showError(errorMessage, error);
    }
});
