const table = document.getElementById('users');
const rowTemplate = document.getElementById('user-row');
const errorMessage = document.getElementById('users-error');
const statusNames = { ACTIVE: 'Active', BLOCKED: 'Blocked' };

function userRow(user) {
    const row = rowTemplate.content.firstElementChild.cloneNode(true);
    const shown = { ...user, status: statusNames[user.status] };
    row.dataset.id = user.id;
    row.querySelectorAll('[data-field]').forEach(field => field.textContent = shown[field.dataset.field]);
    row.querySelector('select').value = user.role;
    row.querySelector('select').setAttribute('aria-label', 'Role of ' + user.fullName);
    row.querySelectorAll('button').forEach(button => button.setAttribute('aria-label', `${button.textContent} ${user.fullName}`));
    row.querySelector('[data-action=block]').hidden = user.status !== 'ACTIVE';
    row.querySelector('[data-action=unblock]').hidden = user.status === 'ACTIVE';
    if (user.email === table.dataset.currentUser) {
        row.querySelectorAll('select, button').forEach(control => control.disabled = true);
    }
    return row;
}

function loadUsers() {
    api('GET', '/admin/users')
        .then(users => table.tBodies[0].replaceChildren(...users.map(userRow)))
        .catch(error => showError(errorMessage, error));
}

// Runs a change on one user, then redraws that row (or removes it when the API returns nothing).
async function changeUser(row, method, path, body) {
    errorMessage.hidden = true;
    row.querySelectorAll('select, button').forEach(control => control.disabled = true);
    try {
        const user = await api(method, `/admin/users/${row.dataset.id}${path}`, body);
        if (user) {
            row.replaceWith(userRow(user));
        } else {
            row.remove();
        }
    } catch (error) {
        showError(errorMessage, error);
        loadUsers();
    }
}

table.addEventListener('click', event => {
    const action = event.target.dataset.action;
    if (!action) {
        return;
    }
    const row = event.target.closest('tr');
    if (action === 'delete') {
        if (confirm(`Delete ${row.querySelector('[data-field=fullName]').textContent}?`)) {
            changeUser(row, 'DELETE', '');
        }
    } else {
        changeUser(row, 'POST', '/' + action);
    }
});

table.addEventListener('change', event => {
    changeUser(event.target.closest('tr'), 'PUT', '/role', { role: event.target.value });
});

loadUsers();
