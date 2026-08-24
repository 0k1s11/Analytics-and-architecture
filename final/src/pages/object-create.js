import { api } from '../api/client.js';
import { ApiError } from '../lib/errors.js';
import { el, field, button, errorBlock, linkButton } from '../ui/dom.js';
import { requireAuthGuard, renderShell } from '../ui/shell.js';

export async function renderObjectCreatePage() {
  if (!requireAuthGuard()) return;

  const form = el('form', { className: 'panel form', novalidate: true }, [
    field({ label: 'Название', name: 'name', required: true }),
    field({ label: 'Адрес', name: 'address', required: true }),
    field({
      label: 'Описание',
      name: 'description',
      type: 'textarea',
      required: true,
      hint: 'Обязательное поле для backend',
    }),
    field({ label: 'Плановая дата начала', name: 'planned_start_date', type: 'date', required: true }),
    field({ label: 'Плановая дата окончания', name: 'planned_end_date', type: 'date', required: true }),
    el('div', { className: 'form__actions' }, [
      linkButton('#/objects', 'Отмена', 'ghost'),
      button('Создать', { type: 'submit' }),
    ]),
    el('div', { className: 'form__feedback', 'aria-live': 'polite' }),
  ]);

  renderShell(form, {
    title: 'Новый объект',
    back: { href: '#/objects', label: 'К списку объектов' },
  });

  const feedback = form.querySelector('.form__feedback');
  const submitBtn = form.querySelector('button[type="submit"]');

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    feedback.innerHTML = '';
    const data = Object.fromEntries(new FormData(form).entries());

    if (
      !data.name?.trim() ||
      !data.address?.trim() ||
      !data.description?.trim() ||
      !data.planned_start_date ||
      !data.planned_end_date
    ) {
      feedback.append(errorBlock('Заполните обязательные поля'));
      return;
    }
    if (data.planned_end_date < data.planned_start_date) {
      feedback.append(errorBlock('Дата окончания не может быть раньше даты начала'));
      return;
    }

    submitBtn.disabled = true;
    submitBtn.textContent = 'Создание…';
    try {
      const object = await api.createObject(data);
      location.hash = `#/objects/${object.id}`;
    } catch (err) {
      feedback.append(errorBlock(err instanceof ApiError ? err.message : 'Ошибка создания'));
    } finally {
      submitBtn.disabled = false;
      submitBtn.textContent = 'Создать';
    }
  });
}
