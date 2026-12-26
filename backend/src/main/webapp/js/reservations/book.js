const form = document.getElementById('book-form');
const errorMessage = document.getElementById('error');
const notice = document.getElementById('notice');
let resources = [];

const pad = number => String(number).padStart(2, '0');
const toMinutes = time => Number(time.slice(0, 2)) * 60 + Number(time.slice(3, 5));

// Every 30 minutes within the chosen resource's opening hours.
function fillTimes() {
    const resource = resources.find(r => String(r.id) === form.resourceId.value);
    const slots = [];
    if (resource) {
        for (let m = toMinutes(resource.openTime); m <= toMinutes(resource.closeTime); m += 30) {
            slots.push(`${pad(Math.floor(m / 60))}:${pad(m % 60)}`);
        }
    }
    [form.start, form.end].forEach(select =>
        select.replaceChildren(new Option('Choose', ''), ...slots.map(time => new Option(time, time))));
}

const now = new Date();
form.date.min = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
form.resourceId.addEventListener('change', fillTimes);

api('GET', '/resources')
    .then(list => {
        resources = list;
        form.resourceId.replaceChildren(...list.map(r => new Option(r.name, r.id)));
        const wanted = new URLSearchParams(location.search).get('resourceId');
        if (wanted) {
            form.resourceId.value = wanted;
        }
        fillTimes();
    })
    .catch(error => showError(errorMessage, error));

form.addEventListener('submit', async event => {
    event.preventDefault();
    errorMessage.hidden = true;
    notice.hidden = true;
    const date = form.date.value;
    try {
        const saved = await api('POST', '/reservations', {
            resourceId: Number(form.resourceId.value),
            startTime: `${date}T${form.start.value}:00`,
            endTime: `${date}T${form.end.value}:00`,
            purpose: form.purpose.value,
        });
        notice.textContent = `Request #${saved.id} sent. It is waiting for approval.`;
        notice.hidden = false;
    } catch (error) {
        showError(errorMessage, error);
    }
});
