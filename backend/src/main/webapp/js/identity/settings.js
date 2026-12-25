const form = document.getElementById('settings-form');
const savedMessage = document.getElementById('settings-saved');
const errorMessage = document.getElementById('settings-error');

function showSettings(settings) {
    form.elements.slotMinutes.value = settings.slotMinutes;
    form.elements.maxBookingHours.value = settings.maxBookingHours;
    form.elements.sameDayOnly.checked = settings.sameDayOnly;
}

api('GET', '/admin/settings').then(showSettings).catch(error => {
    showError(errorMessage, error);
    form.querySelector('button').disabled = true;
});

form.addEventListener('submit', async event => {
    event.preventDefault();
    savedMessage.hidden = true;
    errorMessage.hidden = true;
    event.submitter.disabled = true;
    try {
        showSettings(await api('PUT', '/admin/settings', {
            slotMinutes: Number(form.elements.slotMinutes.value),
            maxBookingHours: Number(form.elements.maxBookingHours.value),
            sameDayOnly: form.elements.sameDayOnly.checked,
        }));
        savedMessage.textContent = 'The settings were saved.';
        savedMessage.hidden = false;
    } catch (error) {
        showError(errorMessage, error);
    }
    event.submitter.disabled = false;
});
