import { api } from '../api/client.js';
import { ApiError } from '../lib/errors.js';
import {
  ROLE,
  ROLE_LABEL,
  STATUS_LABEL,
  formatMoney,
  formatDate,
} from '../lib/constants.js';
import {
  el,
  badge,
  loadingBlock,
  emptyBlock,
  errorBlock,
  linkButton,
} from '../ui/dom.js';
import { requireAuthGuard, renderShell } from '../ui/shell.js';

export async function renderObjectDetailPage(objectId) {
  if (!requireAuthGuard()) return;

  const body = el('div', { className: 'stack' }, [loadingBlock('Загрузка объекта…')]);
  renderShell(body, { title: 'Объект' });

  try {
    const [object, workCards] = await Promise.all([
      api.getObject(objectId),
      api.listWorkCards(objectId),
    ]);

    const actions = [];
    if (object.role === ROLE.CUSTOMER) {
      actions.push(linkButton(`#/objects/${objectId}/members`, 'Участники', 'ghost'));
    }
    if (object.role === ROLE.EXECUTOR) {
      actions.push(
        linkButton(`#/objects/${objectId}/work-items/new`, 'Новая карточка', 'primary'),
      );
    }

    const content = el('div', { className: 'stack' }, [
      el('section', { className: 'panel' }, [
        el('p', { className: 'muted', text: object.address }),
        object.description ? el('p', { text: object.description }) : null,
        el('div', { className: 'meta-row' }, [
          badge(
            ROLE_LABEL[object.role],
            object.role === ROLE.CUSTOMER ? 'customer' : 'executor',
          ),
          el('span', {
            className: 'muted',
            text: `План: ${formatDate(object.planned_start_date)} — ${formatDate(object.planned_end_date)}`,
          }),
        ]),
        el('div', { className: 'finance-grid' }, [
          el('div', { className: 'finance-item' }, [
            el('span', { className: 'finance-item__label', text: 'Общая стоимость' }),
            el('strong', { text: formatMoney(object.total_cost) }),
          ]),
          el('div', { className: 'finance-item' }, [
            el('span', { className: 'finance-item__label', text: 'Ожидает оплаты' }),
            el('strong', { text: formatMoney(object.awaiting_payment) }),
          ]),
          el('div', { className: 'finance-item' }, [
            el('span', { className: 'finance-item__label', text: 'Оплачено' }),
            el('strong', { text: formatMoney(object.paid) }),
          ]),
        ]),
      ]),
    ]);

    if (!workCards.items?.length) {
      content.append(emptyBlock('В объекте пока нет карточек работ'));
    } else {
      content.append(
        el('section', { className: 'stack' }, [
          el('h2', { className: 'section-title', text: 'Карточки работ' }),
          el(
            'div',
            { className: 'card-list' },
            workCards.items.map((card) =>
              el(
                'a',
                {
                  className: 'work-card',
                  href: `#/objects/${objectId}/work-items/${card.id}`,
                },
                [
                  el('div', { className: 'work-card__top' }, [
                    el('h3', { text: card.title }),
                    badge(STATUS_LABEL[card.status] || card.status, 'status'),
                  ]),
                  el('p', { className: 'muted', text: card.description }),
                  el('div', { className: 'meta-row' }, [
                    el('span', { text: formatMoney(card.price) }),
                    el('span', {
                      className: 'muted',
                      text: `Срок: ${formatDate(card.deadline)}`,
                    }),
                    el('span', {
                      className: 'muted',
                      text: card.assignee?.display_name || 'Без исполнителя',
                    }),
                  ]),
                ],
              ),
            ),
          ),
        ]),
      );
    }

    renderShell(content, {
      title: object.name,
      actions,
      back: { href: '#/objects', label: 'К списку объектов' },
    });
  } catch (err) {
    body.innerHTML = '';
    if (err instanceof ApiError && err.status === 403) {
      body.append(errorBlock('Нет доступа к объекту'));
      return;
    }
    body.append(errorBlock(err instanceof ApiError ? err.message : 'Объект не найден'));
  }
}
