import { ROLE, STATUS } from '../lib/constants.js';

const now = () => new Date().toISOString();

/** Seed-аккаунты (самостоятельная регистрация вне MVP) */
export const seedUsers = [
  {
    id: 1,
    email: 'customer@demo.local',
    password: 'password123',
    display_name: 'Анна Заказчикова',
    specialization: null,
  },
  {
    id: 2,
    email: 'executor@demo.local',
    password: 'password123',
    display_name: 'Игорь Мастеров',
    specialization: 'Отделка',
  },
  {
    id: 3,
    email: 'executor2@demo.local',
    password: 'password123',
    display_name: 'Мария Плиткина',
    specialization: 'Плиточные работы',
  },
];

function createInitialDb() {
  return {
    users: seedUsers.map(({ password, ...u }) => ({ ...u, created_at: '2026-08-01T10:00:00Z' })),
    credentials: Object.fromEntries(seedUsers.map((u) => [u.email, u.password])),
    objects: [
      {
        id: 1,
        name: 'Квартира на Ленина',
        address: 'г. Москва, ул. Ленина, д. 5, кв. 12',
        description: 'Косметический ремонт двухкомнатной квартиры',
        owner_id: 1,
        planned_start_date: '2026-09-01',
        planned_end_date: '2026-12-01',
        created_at: '2026-08-10T09:00:00Z',
      },
      {
        id: 2,
        name: 'Офис на Садовой',
        address: 'г. Москва, Садовая ул., д. 18',
        description: 'Ремонт переговорной и зоны ресепшн',
        owner_id: 1,
        planned_start_date: '2026-10-01',
        planned_end_date: '2026-11-15',
        created_at: '2026-08-12T11:00:00Z',
      },
    ],
    members: [
      { id: 1, object_id: 1, user_id: 1, role: ROLE.CUSTOMER, joined_at: '2026-08-10T09:00:00Z' },
      { id: 2, object_id: 1, user_id: 2, role: ROLE.EXECUTOR, joined_at: '2026-08-11T10:00:00Z' },
      { id: 3, object_id: 1, user_id: 3, role: ROLE.EXECUTOR, joined_at: '2026-08-11T12:00:00Z' },
      { id: 4, object_id: 2, user_id: 1, role: ROLE.CUSTOMER, joined_at: '2026-08-12T11:00:00Z' },
      { id: 5, object_id: 2, user_id: 2, role: ROLE.EXECUTOR, joined_at: '2026-08-13T09:30:00Z' },
    ],
    workCards: [
      {
        id: 10,
        object_id: 1,
        assigned_executor_id: 2,
        title: 'Укладка плитки в ванной',
        description: 'Укладка керамической плитки на пол и стены ванной комнаты',
        price: 45000,
        deadline: '2026-09-15',
        status: STATUS.IN_PROGRESS,
        created_at: '2026-08-14T12:00:00Z',
        updated_at: '2026-08-20T14:00:00Z',
        submitted_at: null,
        paid_at: null,
        paid_by_user_id: null,
      },
      {
        id: 11,
        object_id: 1,
        assigned_executor_id: 3,
        title: 'Покраска стен в гостиной',
        description: 'Подготовка и покраска стен в два слоя',
        price: 28000,
        deadline: '2026-09-30',
        status: STATUS.PLANNED,
        created_at: '2026-08-15T10:00:00Z',
        updated_at: '2026-08-15T10:00:00Z',
        submitted_at: null,
        paid_at: null,
        paid_by_user_id: null,
      },
      {
        id: 12,
        object_id: 2,
        assigned_executor_id: 2,
        title: 'Монтаж потолка',
        description: 'Натяжной потолок в переговорной',
        price: 62000,
        deadline: '2026-10-20',
        status: STATUS.ON_REVIEW,
        created_at: '2026-08-16T09:00:00Z',
        updated_at: '2026-08-22T16:00:00Z',
        submitted_at: '2026-08-22T16:00:00Z',
        paid_at: null,
        paid_by_user_id: null,
      },
    ],
    submissions: [
      {
        id: 100,
        work_card_id: 12,
        submitted_by: 2,
        submitted_at: '2026-08-22T16:00:00Z',
        submission_number: 1,
        media: [
          {
            id: 1000,
            file_type: 'PHOTO',
            file_name: 'ceiling-1.jpg',
            mime_type: 'image/jpeg',
            file_size: 1200000,
            preview_url:
              'data:image/svg+xml;utf8,' +
              encodeURIComponent(
                `<svg xmlns="http://www.w3.org/2000/svg" width="640" height="400"><rect fill="#d9e2ec" width="100%" height="100%"/><text x="50%" y="50%" text-anchor="middle" fill="#486581" font-family="sans-serif" font-size="22">Фото результата #1</text></svg>`,
              ),
            created_at: '2026-08-22T16:00:00Z',
          },
        ],
      },
    ],
    comments: [
      {
        id: 200,
        work_card_id: 12,
        author_id: 2,
        text: 'Потолок смонтирован, жду проверку.',
        created_at: '2026-08-22T16:05:00Z',
      },
    ],
    statusHistory: [
      {
        id: 300,
        work_card_id: 10,
        old_status: STATUS.PLANNED,
        new_status: STATUS.IN_PROGRESS,
        changed_by: 2,
        comment: null,
        created_at: '2026-08-20T14:00:00Z',
      },
      {
        id: 301,
        work_card_id: 12,
        old_status: STATUS.PLANNED,
        new_status: STATUS.IN_PROGRESS,
        changed_by: 2,
        comment: null,
        created_at: '2026-08-18T10:00:00Z',
      },
      {
        id: 302,
        work_card_id: 12,
        old_status: STATUS.IN_PROGRESS,
        new_status: STATUS.ON_REVIEW,
        changed_by: 2,
        comment: null,
        created_at: '2026-08-22T16:00:00Z',
      },
    ],
    sequences: {
      object: 2,
      member: 5,
      workCard: 12,
      submission: 100,
      media: 1000,
      comment: 200,
      history: 302,
    },
    tokens: new Map(),
  };
}

let db = createInitialDb();

export function getDb() {
  return db;
}

export function resetDb() {
  db = createInitialDb();
  return db;
}

export function nextId(key) {
  db.sequences[key] += 1;
  return db.sequences[key];
}

export function findUser(id) {
  return db.users.find((u) => u.id === Number(id));
}

export function publicUser(user) {
  if (!user) return null;
  return {
    id: user.id,
    email: user.email,
    display_name: user.display_name,
    specialization: user.specialization,
  };
}

export function getMembership(objectId, userId) {
  return db.members.find(
    (m) => m.object_id === Number(objectId) && m.user_id === Number(userId),
  );
}

export function calcFinance(objectId) {
  const cards = db.workCards.filter((c) => c.object_id === Number(objectId));
  const total_cost = cards.reduce((sum, c) => sum + Number(c.price), 0);
  const awaiting_payment = cards
    .filter((c) => c.status === STATUS.AWAITING_PAYMENT)
    .reduce((sum, c) => sum + Number(c.price), 0);
  const paid = cards
    .filter((c) => c.status === STATUS.PAID)
    .reduce((sum, c) => sum + Number(c.price), 0);
  return { total_cost, awaiting_payment, paid };
}

export function pushHistory(workCardId, oldStatus, newStatus, userId, comment = null) {
  db.statusHistory.push({
    id: nextId('history'),
    work_card_id: Number(workCardId),
    old_status: oldStatus,
    new_status: newStatus,
    changed_by: Number(userId),
    comment,
    created_at: now(),
  });
}

export { now };
