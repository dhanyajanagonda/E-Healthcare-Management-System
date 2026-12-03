// Auth storage + fetch wrapper. All pages call api(method, path, body).
const Auth = {
  get token() { return localStorage.getItem('eh_token'); },
  get user() { try { return JSON.parse(localStorage.getItem('eh_user')); } catch (e) { return null; } },
  save(token, user) { localStorage.setItem('eh_token', token); localStorage.setItem('eh_user', JSON.stringify(user)); },
  clear() { localStorage.removeItem('eh_token'); localStorage.removeItem('eh_user'); }
};

async function api(method, path, body) {
  if (APP_CONFIG.USE_MOCK) {
    return MockServer.handle(method, path, body, Auth.token);
  }
  const headers = { 'Content-Type': 'application/json' };
  if (Auth.token) headers['Authorization'] = 'Bearer ' + Auth.token;
  let res;
  try {
    res = await fetch(APP_CONFIG.API_BASE + path, {
      method, headers, body: body !== undefined && body !== null ? JSON.stringify(body) : undefined
    });
  } catch (e) {
    throw new Error('Cannot reach the server. Is the backend running at ' + APP_CONFIG.API_BASE + '?');
  }
  let data = null;
  try { data = await res.json(); } catch (e) { /* empty body */ }
  if (res.status === 401 && Auth.token) {
    Auth.clear();
    location.href = (document.body.dataset.root || '') + 'login.html';
    throw new Error('Session expired. Please log in again.');
  }
  if (!res.ok) {
    throw new Error((data && (data.message || data.error)) || ('Request failed (' + res.status + ')'));
  }
  return data;
}
