const API_BASE = '/api/v1';

async function requestJson(path, options = {}) {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {})
    },
    ...options
  });

  if (res.status === 204) {
    return null;
  }

  const text = await res.text();
  const data = text ? JSON.parse(text) : null;

  if (!res.ok) {
    throw new Error(data?.message || `Request failed with status ${res.status}`);
  }
  return data;
}

export const api = {
  // Analytics
  getAnalyticsSummary: (windowMinutes = 15) =>
    requestJson(`/analytics/summary?windowMinutes=${windowMinutes}`),

  getBucketState: ({ clientId, apiKey, endpoint = '/api/v1/gateway/orders', method = 'GET' }) => {
    const params = new URLSearchParams({ endpoint, method });
    if (clientId) params.set('clientId', clientId);
    if (apiKey) params.set('apiKey', apiKey);
    return requestJson(`/analytics/bucket-state?${params.toString()}`);
  },

  // Logs & Violations
  getLogs: (params = {}) => {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') qs.set(k, v);
    });
    return requestJson(`/logs?${qs.toString()}`);
  },

  getViolations: (windowMinutes = 60, page = 0, size = 25) =>
    requestJson(`/logs/violations?windowMinutes=${windowMinutes}&page=${page}&size=${size}`),

  getExportLogsUrl: (params = {}) => {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') qs.set(k, v);
    });
    return `${API_BASE}/logs/export?${qs.toString()}`;
  },

  // Rules CRUD
  getRules: () => requestJson('/rules'),
  createRule: (payload) => requestJson('/rules', { method: 'POST', body: JSON.stringify(payload) }),
  updateRule: (id, payload) => requestJson(`/rules/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  toggleRule: (id, enabled) =>
    requestJson(`/rules/${id}/toggle`, { method: 'PATCH', body: JSON.stringify({ enabled }) }),
  deleteRule: (id) => requestJson(`/rules/${id}`, { method: 'DELETE' }),

  // Clients CRUD
  getClients: () => requestJson('/clients'),
  createClient: (payload) => requestJson('/clients', { method: 'POST', body: JSON.stringify(payload) }),
  updateClient: (id, payload) => requestJson(`/clients/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  setClientStatus: (id, active) =>
    requestJson(`/clients/${id}/status`, { method: 'PATCH', body: JSON.stringify({ active }) }),
  resetClientQuota: (id) => requestJson(`/clients/${id}/reset-quota`, { method: 'POST' }),
  deleteClient: (id) => requestJson(`/clients/${id}`, { method: 'DELETE' }),

  // Gateway call (for live traffic simulator — returns full status + rate-limit headers)
  invokeGateway: async ({ endpoint, method = 'GET', apiKey, clientId, delayMs = 0 }) => {
    const url = `${endpoint}${delayMs > 0 ? `?delayMs=${delayMs}` : ''}`;
    const headers = {};
    if (apiKey) headers['X-API-Key'] = apiKey;
    if (clientId) headers['X-User-Id'] = clientId;

    const start = performance.now();
    const res = await fetch(url, { method, headers });
    const elapsedMs = Math.round(performance.now() - start);
    let body = null;
    try {
      body = await res.json();
    } catch {
      body = null;
    }

    return {
      ok: res.ok,
      status: res.status,
      elapsedMs,
      headers: {
        limit: res.headers.get('X-RateLimit-Limit'),
        remaining: res.headers.get('X-RateLimit-Remaining'),
        reset: res.headers.get('X-RateLimit-Reset'),
        policy: res.headers.get('X-RateLimit-Policy'),
        concurrentActive: res.headers.get('X-Concurrent-Active'),
        concurrentLimit: res.headers.get('X-Concurrent-Limit'),
        retryAfter: res.headers.get('Retry-After'),
        requestId: res.headers.get('X-Request-Id')
      },
      body
    };
  }
};
