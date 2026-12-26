const form = document.getElementById('profile-form');
const savedMessage = document.getElementById('profile-saved');
const errorMessage = document.getElementById('profile-error');
const passwordFields = [form.elements.currentPassword, form.elements.newPassword];
const roleNames = { STUDENT: 'Student', FACULTY: 'Faculty member', LAB_ADMIN: 'Lab admin', SYSTEM_ADMIN: 'System admin' };

function showProfile(profile) {
    const shown = {
        ...profile,
        role: roleNames[profile.role],
        createdAt: new Date(profile.createdAt).toLocaleDateString(),
    };
    document.querySelectorAll('[data-field]').forEach(field => field.textContent = shown[field.dataset.field]);
    form.elements.fullName.value = profile.fullName;
}

api('GET', '/profile').then(showProfile).catch(error => showError(errorMessage, error));

form.addEventListener('input', () => {
    const changingPassword = passwordFields.some(field => field.value !== '');
    passwordFields.forEach(field => field.required = changingPassword);
});

form.addEventListener('submit', async event => {
    event.preventDefault();
    savedMessage.hidden = true;
    errorMessage.hidden = true;
    const { fullName, currentPassword, newPassword } = Object.fromEntries(new FormData(form));
    try {
        // An empty newPassword would fail the password rule, so empty fields are left out.
        showProfile(await api('PUT', '/profile', {
            fullName, currentPassword: currentPassword || undefined, newPassword: newPassword || undefined,
        }));
        passwordFields.forEach(field => {
            field.value = '';
            field.required = false;
        });
        savedMessage.textContent = 'Your profile was saved.';
        savedMessage.hidden = false;
    } catch (error) {
        showError(errorMessage, error);
    }
});
