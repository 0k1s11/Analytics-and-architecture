import { ApiError } from '../lib/errors.js';
import { getToken, clearSession } from '../lib/session.js';
import * as mock from '../mock/api.js';

const USE_MOCK = String(import.meta.env.VITE_USE_MOCK ?? 'true') === 'true';
const BASE_URL = import.meta.env.VITE_API_BASE_URL || '';

async function realRequest(path, { method = 'GET', body, formData, headers = {} } = {}) {
  const token = getToken();
  const finalHeaders = { ...headers };

  if (token) {
    finalHeaders.Authorization = `Bearer ${token}`;
  }

  let payload = body;
  if (formData) {
    payload = formData;
  } else if (body !== undefined) {
    finalHeaders['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }

  const response = await fetch(`${BASE_URL}${path}`, {
    method,
    headers: finalHeaders,
    body: payload,
  });

  if (response.status === 204) return null;

  const text = await response.text();
  const data = text ? JSON.parse(text) : null;

  if (!response.ok) {
    if (response.status === 401) clearSession();
    throw new ApiError(data?.message || 'Ошибка запроса', {
      status: response.status,
      code: data?.code,
      details: data?.details,
    });
  }

  return data;
}

function callMock(name, ...args) {
  if (typeof mock[name] !== 'function') {
    throw new ApiError(`Mock method missing: ${name}`, { status: 500 });
  }
  return mock[name](...args);
}

/** Единый клиент API: mock или реальный backend */
export const api = {
  login: (payload) => (USE_MOCK ? callMock('login', payload) : realRequest('/api/auth/login', { method: 'POST', body: payload })),
  me: () => (USE_MOCK ? callMock('me') : realRequest('/api/users/me')),
  listUsers: (query = '') =>
    USE_MOCK ? callMock('listUsers', query) : realRequest(`/api/users${query ? `?query=${encodeURIComponent(query)}` : ''}`),

  listObjects: (role) => {
    const q = role ? `?role=${encodeURIComponent(role)}` : '';
    return USE_MOCK ? callMock('listObjects', role) : realRequest(`/api/objects${q}`);
  },
  getObject: (objectId) =>
    USE_MOCK ? callMock('getObject', objectId) : realRequest(`/api/objects/${objectId}`),
  createObject: (payload) =>
    USE_MOCK ? callMock('createObject', payload) : realRequest('/api/objects', { method: 'POST', body: payload }),

  listMembers: (objectId) =>
    USE_MOCK ? callMock('listMembers', objectId) : realRequest(`/api/objects/${objectId}/members`),
  addMember: (objectId, payload) =>
    USE_MOCK
      ? callMock('addMember', objectId, payload)
      : realRequest(`/api/objects/${objectId}/members`, { method: 'POST', body: payload }),

  listWorkCards: (objectId) =>
    USE_MOCK
      ? callMock('listWorkCards', objectId)
      : realRequest(`/api/objects/${objectId}/work-cards`),
  createWorkCard: (objectId, payload) =>
    USE_MOCK
      ? callMock('createWorkCard', objectId, payload)
      : realRequest(`/api/objects/${objectId}/work-cards`, { method: 'POST', body: payload }),
  getWorkCard: (id) =>
    USE_MOCK ? callMock('getWorkCard', id) : realRequest(`/api/work-cards/${id}`),
  updateWorkCard: (id, payload) =>
    USE_MOCK
      ? callMock('updateWorkCard', id, payload)
      : realRequest(`/api/work-cards/${id}`, { method: 'PUT', body: payload }),

  // UI-flow endpoints (4.8) — в mock реализованы напрямую; на реальном API можно заменить на transitions
  startWork: (id) =>
    USE_MOCK
      ? callMock('startWork', id)
      : realRequest(`/api/work-cards/${id}/transitions`, {
          method: 'POST',
          body: { target_status: 'IN_PROGRESS' },
        }),
  submitWork: (id, files) => {
    if (USE_MOCK) return callMock('submitWork', id, files);
    const formData = new FormData();
    [...files].forEach((file) => formData.append('files', file));
    return realRequest(`/api/work-cards/${id}/submissions`, { method: 'POST', formData });
  },
  returnToRework: (id, comment) =>
    USE_MOCK
      ? callMock('returnToRework', id, comment)
      : realRequest(`/api/work-cards/${id}/transitions`, {
          method: 'POST',
          body: { target_status: 'REWORK', comment },
        }),
  resumeWork: (id) =>
    USE_MOCK
      ? callMock('resumeWork', id)
      : realRequest(`/api/work-cards/${id}/transitions`, {
          method: 'POST',
          body: { target_status: 'IN_PROGRESS' },
        }),
  acceptWork: (id) =>
    USE_MOCK
      ? callMock('acceptWork', id)
      : realRequest(`/api/work-cards/${id}/transitions`, {
          method: 'POST',
          body: { target_status: 'AWAITING_PAYMENT' },
        }),
  payWork: (id) =>
    USE_MOCK
      ? callMock('payWork', id)
      : realRequest(`/api/work-cards/${id}/transitions`, {
          method: 'POST',
          body: { target_status: 'PAID' },
        }),

  addComment: (id, text) =>
    USE_MOCK
      ? callMock('addComment', id, text)
      : realRequest(`/api/work-cards/${id}/comments`, { method: 'POST', body: { text } }),
  getStatusHistory: (id) =>
    USE_MOCK
      ? callMock('getStatusHistory', id)
      : realRequest(`/api/work-cards/${id}/status-history`),
};

export function isMockMode() {
  return USE_MOCK;
}
