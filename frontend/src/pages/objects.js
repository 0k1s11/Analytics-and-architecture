import { api } from '../api/client.js';
import { ApiError } from '../lib/errors.js';
import { ROLE, ROLE_LABEL, formatMoney } from '../lib/constants.js';
import { el, badge, button, linkButton, loadingBlock, emptyBlock, errorBlock } from '../ui/dom.js';
import { requireAuthGuard, renderShell } from '../ui/shell.js';

export async function renderObjectsPage(query = {}) {
  if (!requireAuthGuard()) return;

  const roleFilter = query.role || '';
  const body = el('div', { className: 'stack' }, [loadingBlock('Загрузка списка объектов…')]);

  renderShell(body, {
    title: 'Объекты',
    actions: [linkButton('#/objects/new', 'Создать объект', 'primary')],
  });

  const filters = el('div', { className: 'filters' }, [
    button('Все', {
      variant: !roleFilter ? 'primary' : 'ghost',
      onClick: () => {
        location.hash = '#/objects';
      },
    }),
    button(ROLE_LABEL.CUSTOMER, {
      variant: roleFilter === ROLE.CUSTOMER ? 'primary' : 'ghost',
      onClick: () => {
        location.hash = '#/objects?role=CUSTOMER';
      },
    }),
    button(ROLE_LABEL.EXECUTOR, {
      variant: roleFilter === ROLE.EXECUTOR ? 'primary' : 'ghost',
      onClick: () => {
        location.hash = '#/objects?role=EXECUTOR';
      },
    }),
  ]);

  try {
    const data = await api.listObjects(roleFilter || undefined);
    body.innerHTML = '';
    body.append(filters);

    if (!data.items?.length) {
      body.append(emptyBlock('У вас пока нет объектов'));
      return;
    }

    const list = el(
      'div',
      { className: 'card-list' },
      data.items.map((object) =>
        el('a', { className: 'object-card', href: `#/objects/${object.id}` }, [
          el('div', { className: 'object-card__top' }, [
            el('h2', { className: 'object-card__title', text: object.name }),
            badge(ROLE_LABEL[object.role] || object.role, object.role === ROLE.CUSTOMER ? 'customer' : 'executor'),
          ]),
          el('p', { className: 'muted', text: object.address }),
          el('div', { className: 'object-card__finance' }, [
            el('span', { text: `Всего: ${formatMoney(object.total_cost)}` }),
            el('span', { text: `К оплате: ${formatMoney(object.awaiting_payment)}` }),
            el('span', { text: `Оплачено: ${formatMoney(object.paid)}` }),
          ]),
        ]),
      ),
    );
    body.append(list);
  } catch (err) {
    body.innerHTML = '';
    body.append(filters);
    body.append(
      errorBlock(err instanceof ApiError ? err.message : 'Ошибка загрузки объектов'),
    );
  }
}
