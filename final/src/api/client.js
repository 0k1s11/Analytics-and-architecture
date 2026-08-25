import { ApiError } from '../lib/errors.js';
import { getToken, clearSession } from '../lib/session.js';
import * as mock from '../mock/api.js';

const USE_MOCK = String(import.meta.env.VITE_USE_MOCK ?? 'true') === 'true';
/** Пустая строка = relative `/api` через Vite proxy на localhost:8080 */
const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? '';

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
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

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

function normalizeUser(user) {
  if (!user) return null;
  return {
    id: user.id,
    email: user.email,
    name: user.name,
    display_name: user.display_name || user.name || user.email,
    specialization: user.specialization ?? null,
  };
}

function asItems(data) {
  if (Array.isArray(data)) return { items: data };
  if (data?.items) return data;
  if (data?.content) return { items: data.content, page: data.page, size: data.size, total: data.totalElements };
  return { items: [] };
}

async function transition(id, targetStatus, comment) {
  const body = { target_status: targetStatus };
  if (comment !== undefined) body.comment = comment;
  return realRequest(`/api/work-cards/${id}/transitions`, { method: 'POST', body });
}

/** Единый клиент API: mock или реальный backend на localhost */
export const api = {
  login: async (payload) => {
    if (USE_MOCK) return callMock('login', payload);
    return realRequest('/api/auth/login', { method: 'POST', body: payload });
  },

  me: async () => {
    if (USE_MOCK) return callMock('me');
    return normalizeUser(await realRequest('/api/users/me'));
  },

  listUsers: async () => {
    if (USE_MOCK) return callMock('listUsers');
    const data = await realRequest('/api/users?page=0&size=100');
    return {
      items: (data.content || []).map(normalizeUser),
      page: data.page,
      size: data.size,
      total: data.totalElements,
    };
  },

  listObjects: async (role) => {
    if (USE_MOCK) return callMock('listObjects', role);
    const q = role ? `?role=${encodeURIComponent(role)}` : '';
    const data = await realRequest(`/api/objects${q}`);
    return asItems(data);
  },

  getObject: async (objectId) => {
    if (USE_MOCK) return callMock('getObject', objectId);
    return realRequest(`/api/objects/${objectId}`);
  },

  createObject: async (payload) => {
    if (USE_MOCK) return callMock('createObject', payload);
    return realRequest('/api/objects', { method: 'POST', body: payload });
  },

  listMembers: async (objectId) => {
    if (USE_MOCK) return callMock('listMembers', objectId);
    const rows = await realRequest(`/api/objects/${objectId}/members`);
    return {
      items: (rows || []).map((m) => ({
        ...m,
        user: {
          id: m.user_id,
          email: m.email,
          display_name: m.name,
        },
      })),
    };
  },

  addMember: async (objectId, payload) => {
    if (USE_MOCK) return callMock('addMember', objectId, payload);
    return realRequest(`/api/objects/${objectId}/members`, {
      method: 'POST',
      body: { user_id: payload.user_id },
    });
  },

  listWorkCards: async (objectId) => {
    if (USE_MOCK) return callMock('listWorkCards', objectId);
    const rows = await realRequest(`/api/objects/${objectId}/work-cards`);
    return {
      items: (rows || []).map((card) => ({
        ...card,
        assignee: card.assignee || {
          id: card.assigned_executor_id,
          display_name: `Исполнитель #${card.assigned_executor_id}`,
        },
      })),
    };
  },

  createWorkCard: async (objectId, payload) => {
    if (USE_MOCK) return callMock('createWorkCard', objectId, payload);
    return realRequest(`/api/objects/${objectId}/work-cards`, { method: 'POST', body: payload });
  },

  getWorkCard: async (id) => {
    if (USE_MOCK) return callMock('getWorkCard', id);
    const card = await realRequest(`/api/work-cards/${id}`);
    const object = await realRequest(`/api/objects/${card.object_id}`);

    let assignee = {
      id: card.assigned_executor_id,
      display_name: `Исполнитель #${card.assigned_executor_id}`,
    };
    try {
      const user = await realRequest(`/api/users/${card.assigned_executor_id}`);
      assignee = normalizeUser(user);
    } catch {
      // ignore
    }

    return {
      ...card,
      my_role: object.role,
      assignee,
      comments: (card.comments || []).map((c) => ({
        ...c,
        text: c.content,
        author: { id: c.author_id, display_name: c.author_name },
      })),
      status_history: (card.status_history || []).map((h) => ({
        ...h,
        changed_by_user: { id: h.changed_by, display_name: h.changed_by_name },
      })),
      submissions: (card.submissions || []).map((s, index) => ({
        ...s,
        submission_number: s.submission_number || index + 1,
        media: (s.media || []).map((m) => ({
          ...m,
          // превью грузим отдельно через /api/media/{id} с Bearer
          preview_url: null,
        })),
      })),
    };
  },

  updateWorkCard: async (id, payload) => {
    if (USE_MOCK) return callMock('updateWorkCard', id, payload);
    return realRequest(`/api/work-cards/${id}`, { method: 'PATCH', body: payload });
  },

  startWork: (id) => (USE_MOCK ? callMock('startWork', id) : transition(id, 'IN_PROGRESS')),
  resumeWork: (id) => (USE_MOCK ? callMock('resumeWork', id) : transition(id, 'IN_PROGRESS')),
  acceptWork: (id) => (USE_MOCK ? callMock('acceptWork', id) : transition(id, 'AWAITING_PAYMENT')),
  payWork: (id) => (USE_MOCK ? callMock('payWork', id) : transition(id, 'PAID')),
  returnToRework: (id, comment) =>
    USE_MOCK ? callMock('returnToRework', id, comment) : transition(id, 'REWORK', comment),

  submitWork: async (id, files, video = null) => {
    if (USE_MOCK) return callMock('submitWork', id, files, video);
    const formData = new FormData();
    [...files].forEach((file) => formData.append('files', file));
    if (video) formData.append('video', video);
    await realRequest(`/api/work-cards/${id}/submissions`, { method: 'POST', formData });
    return api.getWorkCard(id);
  },

  addComment: async (id, text) => {
    if (USE_MOCK) return callMock('addComment', id, text);
    return realRequest(`/api/work-cards/${id}/comments`, {
      method: 'POST',
      body: { content: text },
    });
  },

  getStatusHistory: async (id) => {
    if (USE_MOCK) return callMock('getStatusHistory', id);
    const rows = await realRequest(`/api/work-cards/${id}/status-history`);
    return { items: rows || [] };
  },

  /** Скачать фото с авторизацией → blob URL для <img> */
  getMediaObjectUrl: async (mediaId) => {
    if (USE_MOCK) return null;
    const token = getToken();
    const response = await fetch(`${BASE_URL}/api/media/${mediaId}`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    if (!response.ok) {
      throw new ApiError('Не удалось загрузить файл', { status: response.status });
    }
    const blob = await response.blob();
    return URL.createObjectURL(blob);
  },
};

export function isMockMode() {
  return USE_MOCK;
}
