const API = '/api';

export function unwrap(payload) {
  if (Array.isArray(payload)) return payload;
  if (Array.isArray(payload?.data)) return payload.data;
  if (Array.isArray(payload?.content)) return payload.content;
  if (Array.isArray(payload?.items)) return payload.items;
  throw new Error('Unexpected list response.');
}

export async function api(path, options = {}) {
  const protectedRoute = !path.startsWith('/auth/');
  const token = protectedRoute && sessionStorage.getItem('finditToken');

  const response = await fetch(`${API}${path}`, {
    ...options,
    headers: {
      ...(options.body && !(options.body instanceof FormData) ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers
    }
  });

  if (protectedRoute && response.status === 401) {
    if (token === sessionStorage.getItem('finditToken')) {
      window.dispatchEvent(new Event('findit:expired'));
    }
    throw new Error('Your session has expired. Sign in again.');
  }
  if (response.status === 204) return null;

  const raw = await response.text();
  let result;

  try {
    result = raw ? JSON.parse(raw) : null;
  } catch {
    result = raw;
  }

  if (!response.ok || result?.success === false) {
    throw new Error(
      result?.message || (response.status === 409 && path === '/claims' && !result?.error && 'An active claim already exists for this match.') ||
      (response.status === 403 && !raw ? 'Access denied. You do not have permission for this action.' : result?.error) ||
      (typeof result === 'string' && !result.trim().startsWith('<') && result) ||
      `Request failed (${response.status})`
    );
  }

  return result?.success === true && 'data' in result ? result.data : result;
}

