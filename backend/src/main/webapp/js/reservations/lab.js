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
    [item.resourceName, item.userName, format(item.startTime), format(item.endTime), item.purpose, label(item.status)]
        .forEach(value => tr.insertCell().append(value ?? ''));
    const actions = tr.insertCell();
    actions.className = 'actions';
    const url = `/lab/reservations/${item.id}`;
    if (item.status === 'PENDING_APPROVAL') {
        actions.append(button('Approve', () => act(url + '/approve')), button('Reject', () => reject(url), true));
    }
    if (item.status === 'APPROVED' && new Date(item.startTime) <= new Date()) {
        actions.append(button('Complete', () => act(url + '/complete')));
    }
    if (['PENDING_APPROVAL', 'APPROVED'].includes(item.status)) {
        actions.append(button('Cancel', () => {
            if (confirm('Cancel this reservation?')) {
                act(`/reservations/${item.id}/cancel`);
            }
        }, true));
    }
    return tr;
}

function load() {
    api('GET', '/lab/reservations')
        .then(items => body.replaceChildren(...items.map(row)))
        .catch(error => showError(errorMessage, error));
}

async function act(path, data) {
    errorMessage.hidden = true;
    await api('POST', path, data).catch(error => showError(errorMessage, error));
    load();
}

function reject(url) {
    const reason = prompt('Reason for rejection:');
    if (reason?.trim()) {
        act(url + '/reject', { reason });
    }
}

load();
