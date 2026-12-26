const errorMessage = document.getElementById('error');
const format = time => (time ? time.replace('T', ' ').slice(0, 16) : '');
const label = status => status.replaceAll('_', ' ').toLowerCase();

function element(tag, text) {
    const node = document.createElement(tag);
    node.textContent = text;
    return node;
}

api('GET', '/reservations/' + location.pathname.split('/').pop())
    .then(({ reservation: r, history }) => {
        document.getElementById('name').textContent = r.resourceName;
        const rows = [['From', format(r.startTime)], ['To', format(r.endTime)],
            ['Status', label(r.status)], ['Purpose', r.purpose]];
        if (r.rejectionReason) {
            rows.push(['Rejection reason', r.rejectionReason]);
        }
        document.getElementById('details').replaceChildren(
            ...rows.flatMap(([term, value]) => [element('dt', term), element('dd', value)]));
        document.getElementById('history').replaceChildren(...history.map(h =>
            element('li', `${format(h.changedAt)}: ${label(h.status)}${h.note ? ` (${h.note})` : ''}`)));
    })
    .catch(error => showError(errorMessage, error));
