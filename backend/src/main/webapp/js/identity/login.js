document.getElementById('login-form').addEventListener('submit', async event => {
    event.preventDefault();
    const response = await fetch('/api/auth/login', { method: 'POST', body: new URLSearchParams(new FormData(event.target)) })
        .catch(() => null);
    if (response?.ok) {
        location.href = '/';
    } else {
        document.querySelector('.notice')?.remove();
        document.getElementById('login-error').hidden = false;
    }
});
