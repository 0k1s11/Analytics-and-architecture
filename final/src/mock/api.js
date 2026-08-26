import { ApiError, delay } from '../lib/errors.js';
import { getToken } from '../lib/session.js';
import { ROLE, STATUS } from '../lib/constants.js';
import {
  calcFinance,
  findUser,
  getDb,
  getMembership,
  nextId,
  now,
  publicUser,
  pushHistory,
} from './store.js';

function requireAuth() {
  const token = getToken();
  const db = getDb();
  const userId = db.tokens.get(token);
  if (!userId) {
    throw new ApiError('Требуется авторизация', { status: 401, code: 'UNAUTHORIZED' });
  }
  const user = findUser(userId);
  if (!user) {
    throw new ApiError('Требуется авторизация', { status: 401, code: 'UNAUTHORIZED' });
  }
  return user;
}

function requireMembership(objectId, user) {
  const membership = getMembership(objectId, user.id);
  if (!membership) {
    throw new ApiError('Нет доступа к объекту', { status: 403, code: 'FORBIDDEN' });
  }
  return membership;
}

function toObjectResponse(object, role) {
  const finance = calcFinance(object.id);
  return {
    id: object.id,
    name: object.name,
    address: object.address,
    description: object.description,
    planned_start_date: object.planned_start_date,
    planned_end_date: object.planned_end_date,
    role,
    total_cost: finance.total_cost,
    awaiting_payment: finance.awaiting_payment,
    paid: finance.paid,
    created_at: object.created_at,
  };
}

function enrichWorkCard(card) {
  const executor = findUser(card.assigned_executor_id);
  return {
    ...card,
    assignee: publicUser(executor),
  };
}

function readFilesAsMedia(files, { kind = 'PHOTO' } = {}) {
  const list = [...(files || [])];
  return Promise.all(
    list.map(
      (file) =>
        new Promise((resolve, reject) => {
          if (kind === 'PHOTO') {
            const allowed = ['image/jpeg', 'image/png', 'image/webp'];
            if (!allowed.includes(file.type)) {
              reject(
                new ApiError('Допустимы только JPG/PNG/WebP', {
                  status: 422,
                  code: 'VALIDATION',
                }),
              );
              return;
            }
            if (file.size > 10 * 1024 * 1024) {
              reject(new ApiError('Фото больше 10 МБ', { status: 422, code: 'VALIDATION' }));
              return;
            }
          } else {
            const allowed = ['video/mp4', 'video/webm'];
            if (!allowed.includes(file.type)) {
              reject(
                new ApiError('Допустимы только MP4/WebM', {
                  status: 422,
                  code: 'VALIDATION',
                }),
              );
              return;
            }
            if (file.size > 50 * 1024 * 1024) {
              reject(new ApiError('Видео больше 50 МБ', { status: 422, code: 'VALIDATION' }));
              return;
            }
          }
          const reader = new FileReader();
          reader.onload = () => {
            resolve({
              id: nextId('media'),
              file_type: kind,
              file_name: file.name,
              mime_type: file.type,
              file_size: file.size,
              preview_url: reader.result,
              created_at: now(),
            });
          };
          reader.onerror = () =>
            reject(new ApiError('Не удалось прочитать файл', { status: 400 }));
          reader.readAsDataURL(file);
        }),
    ),
  );
}

function assertDeadlineInPlan(objectId, deadline) {
  const object = getDb().objects.find((o) => o.id === Number(objectId));
  if (!object || !deadline) return;
  const start = object.planned_start_date;
  const end = object.planned_end_date;
  if (deadline < start || deadline > end) {
    throw new ApiError(
      `Срок карточки должен быть внутри плана объекта: ${start} — ${end}`,
      { status: 422, code: 'VALIDATION' },
    );
  }
}

export async function login({ email, password }) {
  await delay();
  const db = getDb();
  const normalized = String(email || '').trim().toLowerCase();
  const user = db.users.find((u) => u.email === normalized);
  if (!user || db.credentials[normalized] !== password) {
    throw new ApiError('Неверный email или пароль', { status: 401, code: 'UNAUTHORIZED' });
  }
  const accessToken = `mock-token-${user.id}-${Date.now()}`;
  db.tokens.set(accessToken, user.id);
  return {
    accessToken,
    tokenType: 'Bearer',
    user: publicUser(user),
  };
}

export async function me() {
  await delay(150);
  return publicUser(requireAuth());
}

export async function listUsers(query = '') {
  await delay();
  requireAuth();
  const q = String(query || '').trim().toLowerCase();
  const db = getDb();
  const items = db.users
    .filter(
      (u) =>
        !q ||
        u.email.toLowerCase().includes(q) ||
        u.display_name.toLowerCase().includes(q),
    )
    .map(publicUser);
  return { items, page: 0, size: items.length, total: items.length };
}

export async function listObjects(role) {
  await delay();
  const user = requireAuth();
  const db = getDb();
  const myMemberships = db.members.filter((m) => m.user_id === user.id);
  const filtered = role
    ? myMemberships.filter((m) => m.role === role)
    : myMemberships;

  const items = filtered
    .map((m) => {
      const object = db.objects.find((o) => o.id === m.object_id);
      return object ? toObjectResponse(object, m.role) : null;
    })
    .filter(Boolean);

  return { items, page: 0, size: items.length, total: items.length };
}

export async function getObject(objectId) {
  await delay();
  const user = requireAuth();
  const membership = requireMembership(objectId, user);
  const object = getDb().objects.find((o) => o.id === Number(objectId));
  if (!object) throw new ApiError('Объект не найден', { status: 404, code: 'NOT_FOUND' });
  return toObjectResponse(object, membership.role);
}

export async function createObject(payload) {
  await delay();
  const user = requireAuth();
  const { name, address, description, planned_start_date, planned_end_date } = payload || {};

  if (!name?.trim() || !address?.trim() || !planned_start_date || !planned_end_date) {
    throw new ApiError('Заполните обязательные поля', { status: 422, code: 'VALIDATION' });
  }
  if (planned_end_date < planned_start_date) {
    throw new ApiError('Дата окончания не может быть раньше даты начала', {
      status: 422,
      code: 'VALIDATION',
    });
  }

  const db = getDb();
  const object = {
    id: nextId('object'),
    name: name.trim(),
    address: address.trim(),
    description: (description || '').trim(),
    owner_id: user.id,
    planned_start_date,
    planned_end_date,
    created_at: now(),
  };
  db.objects.push(object);
  db.members.push({
    id: nextId('member'),
    object_id: object.id,
    user_id: user.id,
    role: ROLE.CUSTOMER,
    joined_at: now(),
  });

  return toObjectResponse(object, ROLE.CUSTOMER);
}

export async function listMembers(objectId) {
  await delay();
  const user = requireAuth();
  requireMembership(objectId, user);
  const db = getDb();
  const items = db.members
    .filter((m) => m.object_id === Number(objectId))
    .map((m) => ({
      ...m,
      user: publicUser(findUser(m.user_id)),
    }));
  return { items };
}

export async function addMember(objectId, payload) {
  await delay();
  const user = requireAuth();
  const membership = requireMembership(objectId, user);
  if (membership.role !== ROLE.CUSTOMER) {
    throw new ApiError('Только заказчик может добавлять участников', {
      status: 403,
      code: 'FORBIDDEN',
    });
  }

  const userId = Number(payload?.user_id);
  const role = payload?.role || ROLE.EXECUTOR;
  if (!userId) {
    throw new ApiError('Укажите пользователя', { status: 422, code: 'VALIDATION' });
  }
  if (role !== ROLE.EXECUTOR) {
    throw new ApiError('В MVP можно добавить только исполнителя', {
      status: 422,
      code: 'VALIDATION',
    });
  }
  if (!findUser(userId)) {
    throw new ApiError('Пользователь не найден', { status: 404, code: 'NOT_FOUND' });
  }
  if (getMembership(objectId, userId)) {
    throw new ApiError('Пользователь уже добавлен в объект', {
      status: 409,
      code: 'CONFLICT',
    });
  }

  const member = {
    id: nextId('member'),
    object_id: Number(objectId),
    user_id: userId,
    role: ROLE.EXECUTOR,
    joined_at: now(),
  };
  getDb().members.push(member);
  return { ...member, user: publicUser(findUser(userId)) };
}

export async function listWorkCards(objectId) {
  await delay();
  const user = requireAuth();
  requireMembership(objectId, user);
  const items = getDb()
    .workCards.filter((c) => c.object_id === Number(objectId))
    .map(enrichWorkCard);
  return { items };
}

export async function createWorkCard(objectId, payload) {
  await delay();
  const user = requireAuth();
  const membership = requireMembership(objectId, user);
  if (membership.role !== ROLE.EXECUTOR) {
    throw new ApiError('Карточку создаёт только исполнитель', {
      status: 403,
      code: 'FORBIDDEN',
    });
  }

  const { title, description, price, deadline } = payload || {};
  if (!title?.trim() || !description?.trim() || price === undefined || !deadline) {
    throw new ApiError('Заполните все поля', { status: 422, code: 'VALIDATION' });
  }
  if (Number(price) <= 0) {
    throw new ApiError('Стоимость должна быть больше 0', { status: 422, code: 'VALIDATION' });
  }
  assertDeadlineInPlan(objectId, deadline);

  const card = {
    id: nextId('workCard'),
    object_id: Number(objectId),
    assigned_executor_id: user.id,
    title: title.trim(),
    description: description.trim(),
    price: Number(price),
    deadline,
    status: STATUS.PLANNED,
    created_at: now(),
    updated_at: now(),
    submitted_at: null,
    paid_at: null,
    paid_by_user_id: null,
  };
  getDb().workCards.push(card);
  return enrichWorkCard(card);
}

export async function getWorkCard(id) {
  await delay();
  const user = requireAuth();
  const db = getDb();
  const card = db.workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404, code: 'NOT_FOUND' });
  requireMembership(card.object_id, user);

  const submissions = db.submissions
    .filter((s) => s.work_card_id === card.id)
    .sort((a, b) => a.submission_number - b.submission_number);
  const comments = db.comments
    .filter((c) => c.work_card_id === card.id)
    .map((c) => ({ ...c, author: publicUser(findUser(c.author_id)) }));
  const status_history = db.statusHistory
    .filter((h) => h.work_card_id === card.id)
    .map((h) => ({
      ...h,
      changed_by_user: publicUser(findUser(h.changed_by)),
    }));

  const membership = getMembership(card.object_id, user.id);

  return {
    ...enrichWorkCard(card),
    my_role: membership.role,
    submissions,
    comments,
    status_history,
  };
}

export async function updateWorkCard(id, payload) {
  await delay();
  const user = requireAuth();
  const db = getDb();
  const card = db.workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404, code: 'NOT_FOUND' });
  requireMembership(card.object_id, user);

  if (card.assigned_executor_id !== user.id) {
    throw new ApiError('Редактировать может только назначенный исполнитель', {
      status: 403,
      code: 'FORBIDDEN',
    });
  }
  if (card.status !== STATUS.PLANNED) {
    throw new ApiError('Редактирование доступно только в статусе «Запланирована»', {
      status: 409,
      code: 'CONFLICT',
    });
  }

  if (payload.title !== undefined) card.title = String(payload.title).trim();
  if (payload.description !== undefined) card.description = String(payload.description).trim();
  if (payload.price !== undefined) {
    if (Number(payload.price) <= 0) {
      throw new ApiError('Стоимость должна быть больше 0', { status: 422, code: 'VALIDATION' });
    }
    card.price = Number(payload.price);
  }
  if (payload.deadline !== undefined) {
    assertDeadlineInPlan(card.object_id, payload.deadline);
    card.deadline = payload.deadline;
  }
  card.updated_at = now();
  return enrichWorkCard(card);
}

export async function startWork(id) {
  await delay();
  const user = requireAuth();
  const card = getDb().workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404 });
  requireMembership(card.object_id, user);
  if (card.assigned_executor_id !== user.id) {
    throw new ApiError('Действие доступно только исполнителю карточки', { status: 403 });
  }
  if (card.status !== STATUS.PLANNED) {
    throw new ApiError('Начать работу можно только из статуса «Запланирована»', {
      status: 409,
    });
  }
  const old = card.status;
  card.status = STATUS.IN_PROGRESS;
  card.updated_at = now();
  pushHistory(card.id, old, card.status, user.id);
  return enrichWorkCard(card);
}

export async function submitWork(id, files, video = null) {
  await delay(500);
  const user = requireAuth();
  const db = getDb();
  const card = db.workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404 });
  requireMembership(card.object_id, user);
  if (card.assigned_executor_id !== user.id) {
    throw new ApiError('Отправить результат может только исполнитель карточки', {
      status: 403,
    });
  }
  if (card.status !== STATUS.IN_PROGRESS) {
    throw new ApiError('Отправка доступна только из статуса «В работе»', { status: 409 });
  }

  const fileList = [...(files || [])];
  if (fileList.length < 1 || fileList.length > 10) {
    throw new ApiError('Нужно прикрепить от 1 до 10 фотографий', {
      status: 422,
      code: 'VALIDATION',
    });
  }

  const media = await readFilesAsMedia(fileList, { kind: 'PHOTO' });
  if (video) {
    const videos = await readFilesAsMedia([video], { kind: 'VIDEO' });
    media.push(...videos);
  }
  const previous = db.submissions.filter((s) => s.work_card_id === card.id);
  const submission = {
    id: nextId('submission'),
    work_card_id: card.id,
    submitted_by: user.id,
    submitted_at: now(),
    submission_number: previous.length + 1,
    media,
  };
  db.submissions.push(submission);

  const old = card.status;
  card.status = STATUS.ON_REVIEW;
  card.submitted_at = submission.submitted_at;
  card.updated_at = now();
  pushHistory(card.id, old, card.status, user.id);
  return enrichWorkCard(card);
}

export async function returnToRework(id, comment) {
  await delay();
  const user = requireAuth();
  const card = getDb().workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404 });
  const membership = requireMembership(card.object_id, user);
  if (membership.role !== ROLE.CUSTOMER) {
    throw new ApiError('Вернуть на доработку может только заказчик', { status: 403 });
  }
  if (card.status !== STATUS.ON_REVIEW) {
    throw new ApiError('Возврат доступен только из статуса «На проверке»', { status: 409 });
  }
  if (!String(comment || '').trim()) {
    throw new ApiError('Укажите причину возврата', { status: 422, code: 'VALIDATION' });
  }

  const old = card.status;
  card.status = STATUS.REWORK;
  card.updated_at = now();
  pushHistory(card.id, old, card.status, user.id, String(comment).trim());
  return enrichWorkCard(card);
}

export async function resumeWork(id) {
  await delay();
  const user = requireAuth();
  const card = getDb().workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404 });
  requireMembership(card.object_id, user);
  if (card.assigned_executor_id !== user.id) {
    throw new ApiError('Возобновить работу может только исполнитель карточки', {
      status: 403,
    });
  }
  if (card.status !== STATUS.REWORK) {
    throw new ApiError('Возобновление доступно только из статуса «На доработке»', {
      status: 409,
    });
  }

  const old = card.status;
  card.status = STATUS.IN_PROGRESS;
  card.updated_at = now();
  pushHistory(card.id, old, card.status, user.id);
  return enrichWorkCard(card);
}

export async function acceptWork(id) {
  await delay();
  const user = requireAuth();
  const card = getDb().workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404 });
  const membership = requireMembership(card.object_id, user);
  if (membership.role !== ROLE.CUSTOMER) {
    throw new ApiError('Принять работу может только заказчик', { status: 403 });
  }
  if (card.status !== STATUS.ON_REVIEW) {
    throw new ApiError('Приёмка доступна только из статуса «На проверке»', { status: 409 });
  }

  const old = card.status;
  card.status = STATUS.AWAITING_PAYMENT;
  card.updated_at = now();
  pushHistory(card.id, old, card.status, user.id);
  return enrichWorkCard(card);
}

export async function payWork(id) {
  await delay();
  const user = requireAuth();
  const card = getDb().workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404 });
  const membership = requireMembership(card.object_id, user);
  if (membership.role !== ROLE.CUSTOMER) {
    throw new ApiError('Отметить оплату может только заказчик', { status: 403 });
  }
  if (card.status !== STATUS.AWAITING_PAYMENT) {
    throw new ApiError('Оплата доступна только из статуса «Ожидает оплаты»', { status: 409 });
  }

  const old = card.status;
  card.status = STATUS.PAID;
  card.paid_at = now();
  card.paid_by_user_id = user.id;
  card.updated_at = now();
  pushHistory(card.id, old, card.status, user.id);
  return enrichWorkCard(card);
}

export async function addComment(id, text) {
  await delay();
  const user = requireAuth();
  const card = getDb().workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404 });
  requireMembership(card.object_id, user);
  if (!String(text || '').trim()) {
    throw new ApiError('Комментарий не может быть пустым', { status: 422 });
  }
  const comment = {
    id: nextId('comment'),
    work_card_id: card.id,
    author_id: user.id,
    text: String(text).trim(),
    created_at: now(),
  };
  getDb().comments.push(comment);
  return { ...comment, author: publicUser(user) };
}

export async function getStatusHistory(id) {
  await delay();
  const user = requireAuth();
  const card = getDb().workCards.find((c) => c.id === Number(id));
  if (!card) throw new ApiError('Карточка не найдена', { status: 404 });
  requireMembership(card.object_id, user);
  return {
    items: getDb()
      .statusHistory.filter((h) => h.work_card_id === card.id)
      .map((h) => ({
        ...h,
        changed_by_user: publicUser(findUser(h.changed_by)),
      })),
  };
}
