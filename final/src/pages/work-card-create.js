import { api } from '../api/client.js';
import { ApiError } from '../lib/errors.js';
import { formatDate } from '../lib/constants.js';
import { el, field, button, errorBlock, linkButton, loadingBlock } from '../ui/dom.js';
import { requireAuthGuard, renderShell } from '../ui/shell.js';

export async function renderWorkCardCreatePage(objectId) {
  if (!requireAuthGuard()) return;

  const body = el('div', { className: 'stack' }, [loadingBlock('Загрузка объекта…')]);
  renderShell(body, {
    title: 'Новая карточка работы',
    back: { href: `#/objects/${objectId}`, label: 'К объекту' },
  });

  try {
    const object = await api.getObject(objectId);
    const planStart = object.planned_start_date;
    const planEnd = object.planned_end_date;

    const form = el('form', { className: 'panel form', novalidate: true }, [
      el('p', {
        className: 'muted',
        text: `Срок работы должен попадать в план объекта: ${formatDate(planStart)} — ${formatDate(planEnd)}`,
      }),
      field({ label: 'Название работы', name: 'title', required: true }),
      field({ label: 'Описание', name: 'description', type: 'textarea', required: true }),
      field({
        label: 'Стоимость (₽)',
        name: 'price',
        type: 'number',
        required: true,
        placeholder: '45000',
      }),
      field({
        label: 'Срок выполнения',
        name: 'deadline',
        type: 'date',
        required: true,
        hint: `Допустимо: ${planStart} … ${planEnd}`,
      }),
      el('div', { className: 'form__actions' }, [
        linkButton(`#/objects/${objectId}`, 'Отмена', 'ghost'),
        button('Создать карточку', { type: 'submit' }),
      ]),
      el('div', { className: 'form__feedback', 'aria-live': 'polite' }),
    ]);

    const deadlineInput = form.querySelector('input[name="deadline"]');
    if (planStart) deadlineInput.min = planStart;
    if (planEnd) deadlineInput.max = planEnd;

    renderShell(form, {
      title: 'Новая карточка работы',
      back: { href: `#/objects/${objectId}`, label: 'К объекту' },
    });

    const feedback = form.querySelector('.form__feedback');
    const submitBtn = form.querySelector('button[type="submit"]');

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      feedback.innerHTML = '';
      const data = Object.fromEntries(new FormData(form).entries());

      if (!data.title?.trim() || !data.description?.trim() || !data.price || !data.deadline) {
        feedback.append(errorBlock('Все поля обязательны'));
        return;
      }
      if (Number(data.price) <= 0) {
        feedback.append(errorBlock('Стоимость должна быть больше 0'));
        return;
      }
      if (
        (planStart && data.deadline < planStart) ||
        (planEnd && data.deadline > planEnd)
      ) {
        feedback.append(
          errorBlock(
            `Срок должен быть внутри плана объекта: ${formatDate(planStart)} — ${formatDate(planEnd)}`,
          ),
        );
        return;
      }

      submitBtn.disabled = true;
      submitBtn.textContent = 'Создание…';
      try {
        const card = await api.createWorkCard(objectId, {
          title: data.title,
          description: data.description,
          price: Number(data.price),
          deadline: data.deadline,
        });
        location.hash = `#/objects/${objectId}/work-items/${card.id}`;
      } catch (err) {
        feedback.append(errorBlock(err instanceof ApiError ? err.message : 'Ошибка создания'));
      } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = 'Создать карточку';
      }
    });
  } catch (err) {
    body.innerHTML = '';
    body.append(errorBlock(err instanceof ApiError ? err.message : 'Не удалось загрузить объект'));
  }
}
