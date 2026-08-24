export const STATUS = {
  PLANNED: 'PLANNED',
  IN_PROGRESS: 'IN_PROGRESS',
  ON_REVIEW: 'ON_REVIEW',
  REWORK: 'REWORK',
  AWAITING_PAYMENT: 'AWAITING_PAYMENT',
  PAID: 'PAID',
};

export const STATUS_LABEL = {
  PLANNED: 'Запланирована',
  IN_PROGRESS: 'В работе',
  ON_REVIEW: 'На проверке',
  REWORK: 'На доработке',
  AWAITING_PAYMENT: 'Ожидает оплаты',
  PAID: 'Оплачена',
};

export const ROLE = {
  CUSTOMER: 'CUSTOMER',
  EXECUTOR: 'EXECUTOR',
};

export const ROLE_LABEL = {
  CUSTOMER: 'Заказчик',
  EXECUTOR: 'Исполнитель',
};

/** Допустимые переходы статусов (DL-01) */
export const ALLOWED_TRANSITIONS = {
  [STATUS.PLANNED]: [STATUS.IN_PROGRESS],
  [STATUS.IN_PROGRESS]: [STATUS.ON_REVIEW],
  [STATUS.ON_REVIEW]: [STATUS.REWORK, STATUS.AWAITING_PAYMENT],
  [STATUS.REWORK]: [STATUS.IN_PROGRESS],
  [STATUS.AWAITING_PAYMENT]: [STATUS.PAID],
  [STATUS.PAID]: [],
};

export function formatMoney(value) {
  return new Intl.NumberFormat('ru-RU', {
    style: 'currency',
    currency: 'RUB',
    maximumFractionDigits: 0,
  }).format(Number(value) || 0);
}

export function formatDate(value) {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleDateString('ru-RU');
}

export function formatDateTime(value) {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return String(value);
  return d.toLocaleString('ru-RU');
}

export function isValidEmail(email) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(String(email || '').trim());
}
