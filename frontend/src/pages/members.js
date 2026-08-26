import { api } from '../api/client.js';
import { ApiError } from '../lib/errors.js';
import { ROLE, ROLE_LABEL } from '../lib/constants.js';
import {
  el,
  badge,
  button,
  field,
  loadingBlock,
  emptyBlock,
  errorBlock,
  linkButton,
} from '../ui/dom.js';
import { requireAuthGuard, renderShell } from '../ui/shell.js';

export async function renderMembersPage(objectId) {
  if (!requireAuthGuard()) return;

  const body = el('div', { className: 'stack' }, [loadingBlock('Загрузка участников…')]);
  renderShell(body, {
    title: 'Участники объекта',
    actions: [linkButton(`#/objects/${objectId}`, 'К объекту', 'ghost')],
  });

  try {
    const object = await api.getObject(objectId);
    if (object.role !== ROLE.CUSTOMER) {
      body.innerHTML = '';
      body.append(errorBlock('Только заказчик может управлять участниками'));
      return;
    }

    const [membersData, usersData] = await Promise.all([
      api.listMembers(objectId),
      api.listUsers(),
    ]);

    const existingIds = new Set(membersData.items.map((m) => m.user_id));
    const candidates = usersData.items.filter(
      (u) => !existingIds.has(u.id) && object.role === ROLE.CUSTOMER,
    );

    body.innerHTML = '';

    if (!membersData.items.length) {
      body.append(emptyBlock('Исполнители ещё не добавлены'));
    } else {
      body.append(
        el(
          'div',
          { className: 'card-list' },
          membersData.items.map((member) =>
            el('div', { className: 'member-row' }, [
              el('div', {}, [
                el('strong', { text: member.user?.display_name || 'Пользователь' }),
                el('div', { className: 'muted', text: member.user?.email || '' }),
              ]),
              badge(ROLE_LABEL[member.role] || member.role, member.role === ROLE.CUSTOMER ? 'customer' : 'executor'),
            ]),
          ),
        ),
      );
    }

    const form = el('form', { className: 'panel form' }, [
      el('h2', { className: 'section-title', text: 'Добавить исполнителя' }),
      el('p', {
        className: 'muted',
        text: 'Можно добавить только из готовых seed-аккаунтов. Повторное добавление запрещено.',
      }),
      el(
        'label',
        { className: 'field' },
        [
          el('span', { className: 'field__label', text: 'Пользователь' }),
          el(
            'select',
            { className: 'input', name: 'user_id', required: true },
            [
              el('option', { value: '', text: 'Выберите пользователя' }),
              ...candidates.map((u) =>
                el('option', {
                  value: String(u.id),
                  text: `${u.display_name} (${u.email})`,
                }),
              ),
            ],
          ),
        ],
      ),
      el('div', { className: 'form__actions' }, [button('Добавить', { type: 'submit' })]),
      el('div', { className: 'form__feedback', 'aria-live': 'polite' }),
    ]);

    if (!candidates.length) {
      form.append(el('p', { className: 'muted', text: 'Нет доступных пользователей для добавления.' }));
    }

    body.append(form);

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      const feedback = form.querySelector('.form__feedback');
      feedback.innerHTML = '';
      const userId = Number(new FormData(form).get('user_id'));
      if (!userId) {
        feedback.append(errorBlock('Выберите пользователя'));
        return;
      }
      try {
        await api.addMember(objectId, { user_id: userId, role: ROLE.EXECUTOR });
        await renderMembersPage(objectId);
      } catch (err) {
        feedback.append(
          errorBlock(err instanceof ApiError ? err.message : 'Не удалось добавить'),
        );
      }
    });
  } catch (err) {
    body.innerHTML = '';
    body.append(errorBlock(err instanceof ApiError ? err.message : 'Ошибка загрузки'));
  }
}
