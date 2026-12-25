// Calls the JSON API. Resolves with the response body; rejects with the API's {code, message, details} error.
async function api(method, path, body) {
    const response = await fetch('/api' + path, {
        method,
        headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
        body: body === undefined ? undefined : JSON.stringify(body),
    });
    if (response.status === 401) {
        location.href = '/login';
    }
    const data = await response.json().catch(() => null);
    if (!response.ok) {
        throw data?.code ? data : { code: 'HTTP_' + response.status, message: 'The request failed. Please try again.', details: [] };
    }
    return data;
}

document.getElementById('logout')?.addEventListener('click', async () => {
    await fetch('/api/auth/logout', { method: 'POST' });
    location.href = '/login';
});

// Shows an API error and its details, one per line, in the given element.
function showError(element, error) {
    element.textContent = [error.message, ...(error.details ?? [])].join('\n');
    element.hidden = false;
}
