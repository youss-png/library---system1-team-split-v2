// FILE:  fronted/js/api.js
// OWNER: Member 4 (Frontend: app shell, API helper, Dashboard)
// WHAT IT DOES:
//   Defines the global object API with get(url), post(url, data), put(url, data), del(url).
//   Calls /api + url, sends data as form-encoded text, returns the JSON, and throws an Error with the server's message.
//   If the server answers 401 (not logged in) go to login.html - except for the /auth/ urls.
//   Also shows a friendly message when the server can't be reached.

/* Talks to the Java backend. The login cookie is sent automatically because everything is served from the same address. */
const API = (() => {
    async function request(method, url, data) {
        const options = { method, headers: {} };
        if (data) {
            options.headers['Content-Type'] = 'application/x-www-form-urlencoded; charset=UTF-8';
            options.body = new URLSearchParams(data).toString();
        }
        let res;
        try {
            res = await fetch('/api' + url, options);
        } catch (e) {
            throw new Error("Can't reach the server. Make sure the backend is running.");
        }
        const json = await res.json().catch(() => ({}));
        // session expired (for example the server was restarted): go back to the login page
        if (res.status === 401 && !url.startsWith('/auth/') && !location.pathname.endsWith('login.html')) {
            location.href = 'login.html';
        }
        if (!res.ok) throw new Error(json.error || 'Request failed');
        return json;
    }

    return {
        get: (url) => request('GET', url),
        post: (url, data) => request('POST', url, data || {}),
        put: (url, data) => request('PUT', url, data),
        del: (url) => request('DELETE', url),
    };
})();
