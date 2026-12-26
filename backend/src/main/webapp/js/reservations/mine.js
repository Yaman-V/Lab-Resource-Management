const body = document.querySelector('#reservations tbody');
const errorMessage = document.getElementById('error');
const format = time => time.replace('T', ' ').slice(0, 16);
const label = status => status.replaceAll('_', ' ').toLowerCase();

function button(text, action, danger) {
    const element = document.createElement('button');
    element.type = 'button';
    element.textContent = text;
    element.className = danger ? 'danger' : '';
    element.addEventListener('click', action);
    return element;
}

function row(item) {
    const tr = document.createElement('tr');
    const link = document.createElement('a');
    link.href = `/reservations/${item.id}`;
    link.textContent = item.resourceName;
    [link, format(item.startTime), format(item.endTime), label(item.status)]
        .forEach(value => tr.insertCell().append(value));
    const actions = tr.insertCell();
    if (['PENDING_APPROVAL', 'APPROVED'].includes(item.status) && new Date(item.startTime) > new Date()) {
        actions.append(button('Cancel', () => cancel(item.id), true));
    }
    return tr;
}

function load() {
    api('GET', '/reservations')
        .then(items => body.replaceChildren(...items.map(row)))
        .catch(error => showError(errorMessage, error));
}

async function cancel(id) {
    if (!confirm('Cancel this reservation?')) {
        return;
    }
    errorMessage.hidden = true;
    await api('POST', `/reservations/${id}/cancel`).catch(error => showError(errorMessage, error));
    load();
}

load();
