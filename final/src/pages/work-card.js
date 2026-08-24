import { api } from '../api/client.js';
import { ApiError } from '../lib/errors.js';
import {
  ROLE,
  STATUS,
  STATUS_LABEL,
  formatMoney,
  formatDate,
  formatDateTime,
} from '../lib/constants.js';
import {
  el,
  badge,
  button,
  field,
  loadingBlock,
  emptyBlock,
  errorBlock,
} from '../ui/dom.js';
import { requireAuthGuard, renderShell } from '../ui/shell.js';
import { getUser } from '../lib/session.js';

export async function renderWorkCardPage(objectId, workItemId) {
  if (!requireAuthGuard()) return;

  const body = el('div', { className: 'stack' }, [loadingBlock('Загрузка карточки…')]);
  renderShell(body, {
    title: 'Карточка работы',
    back: { href: `#/objects/${objectId}`, label: 'К объекту' },
  });

  try {
    const card = await api.getWorkCard(workItemId);
    await paint(card);
  } catch (err) {
    body.innerHTML = '';
    body.append(errorBlock(err instanceof ApiError ? err.message : 'Карточка не найдена'));
  }

  async function paint(card) {
    const pageBody = document.querySelector('.page__body');
    pageBody.innerHTML = '';

    const me = getUser();
    const isCustomer = card.my_role === ROLE.CUSTOMER;
    const isAssignee =
      card.my_role === ROLE.EXECUTOR && me && Number(card.assigned_executor_id) === Number(me.id);

    const actions = el('div', { className: 'action-bar' });

    if (isAssignee && card.status === STATUS.PLANNED) {
      actions.append(
        button('Начать работу', {
          onClick: async () => {
            try {
              await api.startWork(card.id);
              await reload();
            } catch (err) {
              alert(err.message);
            }
          },
        }),
      );
    }

    if (isAssignee && card.status === STATUS.REWORK) {
      actions.append(
        button('Возобновить работу', {
          onClick: async () => {
            try {
              await api.resumeWork(card.id);
              await reload();
            } catch (err) {
              alert(err.message);
            }
          },
        }),
      );
    }

    if (isCustomer && card.status === STATUS.ON_REVIEW) {
      actions.append(
        button('Принять работу', {
          onClick: async () => {
            try {
              await api.acceptWork(card.id);
              await reload();
            } catch (err) {
              alert(err.message);
            }
          },
        }),
      );
    }

    if (isCustomer && card.status === STATUS.AWAITING_PAYMENT) {
      actions.append(
        button('Отметить оплаченной', {
          onClick: async () => {
            try {
              await api.payWork(card.id);
              await reload();
            } catch (err) {
              alert(err.message);
            }
          },
        }),
      );
    }

    pageBody.append(
      el('section', { className: 'panel stack' }, [
        el('div', { className: 'work-card__top' }, [
          el('h2', { text: card.title }),
          badge(STATUS_LABEL[card.status] || card.status, 'status'),
        ]),
        el('p', { text: card.description }),
        el('div', { className: 'meta-row' }, [
          el('span', { text: formatMoney(card.price) }),
          el('span', { className: 'muted', text: `Срок: ${formatDate(card.deadline)}` }),
          el('span', {
            className: 'muted',
            text: `Исполнитель: ${card.assignee?.display_name || '—'}`,
          }),
        ]),
        actions.childNodes.length ? actions : null,
      ]),
    );

    if (isAssignee && card.status === STATUS.PLANNED) {
      pageBody.append(renderEditForm(card));
    }

    if (isAssignee && card.status === STATUS.IN_PROGRESS) {
      pageBody.append(renderSubmitForm(card));
    }

    if (isCustomer && card.status === STATUS.ON_REVIEW) {
      pageBody.append(renderReworkForm(card));
    }

    pageBody.append(renderSubmissions(card));
    pageBody.append(renderComments(card));
    pageBody.append(renderHistory(card));
  }

  function renderEditForm(card) {
    const form = el('form', { className: 'panel form' }, [
      el('h2', { className: 'section-title', text: 'Редактирование (только PLANNED)' }),
      field({ label: 'Название', name: 'title', value: card.title, required: true }),
      field({
        label: 'Описание',
        name: 'description',
        type: 'textarea',
        value: card.description,
        required: true,
      }),
      field({
        label: 'Стоимость',
        name: 'price',
        type: 'number',
        value: String(card.price),
        required: true,
      }),
      field({
        label: 'Срок',
        name: 'deadline',
        type: 'date',
        value: card.deadline,
        required: true,
      }),
      el('div', { className: 'form__actions' }, [button('Сохранить', { type: 'submit' })]),
      el('div', { className: 'form__feedback' }),
    ]);

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      const feedback = form.querySelector('.form__feedback');
      feedback.innerHTML = '';
      const data = Object.fromEntries(new FormData(form).entries());
      try {
        await api.updateWorkCard(card.id, {
          title: data.title,
          description: data.description,
          price: Number(data.price),
          deadline: data.deadline,
        });
        await reload();
      } catch (err) {
        feedback.append(errorBlock(err.message));
      }
    });

    return form;
  }

  function renderSubmitForm(card) {
    const form = el('form', { className: 'panel form' }, [
      el('h2', { className: 'section-title', text: 'Отправить на проверку' }),
      el('p', {
        className: 'muted',
        text: 'Обязательно 1–10 новых фото (JPG/PNG/WebP, до 10 МБ). Это техническая сдача, не создаёт долг.',
      }),
      field({
        label: 'Фотографии',
        name: 'files',
        type: 'file',
        required: true,
      }),
      el('div', { className: 'form__actions' }, [
        button('Отправить результат', { type: 'submit' }),
      ]),
      el('div', { className: 'form__feedback' }),
    ]);

    const fileInput = form.querySelector('input[name="files"]');
    fileInput.multiple = true;
    fileInput.accept = 'image/jpeg,image/png,image/webp';

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      const feedback = form.querySelector('.form__feedback');
      feedback.innerHTML = '';
      const files = fileInput.files;
      if (!files?.length) {
        feedback.append(errorBlock('Прикрепите хотя бы одно фото'));
        return;
      }
      try {
        await api.submitWork(card.id, files);
        await reload();
      } catch (err) {
        feedback.append(errorBlock(err.message));
      }
    });

    return form;
  }

  function renderReworkForm(card) {
    const form = el('form', { className: 'panel form' }, [
      el('h2', { className: 'section-title', text: 'Вернуть на доработку' }),
      field({
        label: 'Причина возврата',
        name: 'comment',
        type: 'textarea',
        required: true,
        hint: 'Обязательное поле. Сохраняется в аудит-логе.',
      }),
      el('div', { className: 'form__actions' }, [
        button('Вернуть на доработку', { type: 'submit', variant: 'danger' }),
      ]),
      el('div', { className: 'form__feedback' }),
    ]);

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      const feedback = form.querySelector('.form__feedback');
      feedback.innerHTML = '';
      const comment = String(new FormData(form).get('comment') || '').trim();
      if (!comment) {
        feedback.append(errorBlock('Укажите причину возврата'));
        return;
      }
      try {
        await api.returnToRework(card.id, comment);
        await reload();
      } catch (err) {
        feedback.append(errorBlock(err.message));
      }
    });

    return form;
  }

  function renderSubmissions(card) {
    const section = el('section', { className: 'panel stack' }, [
      el('h2', { className: 'section-title', text: 'Подачи результата' }),
    ]);

    if (!card.submissions?.length) {
      section.append(emptyBlock('Подач пока нет'));
      return section;
    }

    card.submissions.forEach((submission) => {
      const grid = el('div', { className: 'photo-grid' });

      (submission.media || []).forEach((media) => {
        const img = el('img', {
          src: media.preview_url || '',
          alt: media.file_name || 'Фото',
        });
        grid.append(
          el('figure', { className: 'photo' }, [
            img,
            el('figcaption', { text: media.file_name || 'photo' }),
          ]),
        );

        if (!media.preview_url && media.id) {
          api.getMediaObjectUrl(media.id)
            .then((url) => {
              if (url) img.src = url;
            })
            .catch(() => {
              img.alt = 'Не удалось загрузить фото';
            });
        }
      });

      section.append(
        el('div', { className: 'submission' }, [
          el('div', { className: 'meta-row' }, [
            el('strong', { text: `Подача №${submission.submission_number}` }),
            el('span', {
              className: 'muted',
              text: formatDateTime(submission.submitted_at),
            }),
          ]),
          grid,
        ]),
      );
    });

    return section;
  }

  function renderComments(card) {
    const list = el('div', { className: 'comment-list' });
    if (!card.comments?.length) {
      list.append(emptyBlock('Комментариев пока нет'));
    } else {
      card.comments.forEach((comment) => {
        list.append(
          el('div', { className: 'comment' }, [
            el('div', { className: 'meta-row' }, [
              el('strong', { text: comment.author?.display_name || 'Участник' }),
              el('span', { className: 'muted', text: formatDateTime(comment.created_at) }),
            ]),
            el('p', { text: comment.text || comment.content }),
          ]),
        );
      });
    }

    const form = el('form', { className: 'form' }, [
      field({ label: 'Новый комментарий', name: 'text', type: 'textarea', required: true }),
      el('div', { className: 'form__actions' }, [
        button('Отправить комментарий', { type: 'submit', variant: 'ghost' }),
      ]),
      el('div', { className: 'form__feedback' }),
    ]);

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      const feedback = form.querySelector('.form__feedback');
      feedback.innerHTML = '';
      const text = String(new FormData(form).get('text') || '').trim();
      if (!text) {
        feedback.append(errorBlock('Комментарий не может быть пустым'));
        return;
      }
      try {
        await api.addComment(card.id, text);
        await reload();
      } catch (err) {
        feedback.append(errorBlock(err.message));
      }
    });

    return el('section', { className: 'panel stack' }, [
      el('h2', { className: 'section-title', text: 'Комментарии' }),
      list,
      form,
    ]);
  }

  function renderHistory(card) {
    const section = el('section', { className: 'panel stack' }, [
      el('h2', { className: 'section-title', text: 'История статусов' }),
    ]);

    if (!card.status_history?.length) {
      section.append(emptyBlock('История пуста'));
      return section;
    }

    section.append(
      el(
        'ul',
        { className: 'history-list' },
        card.status_history.map((item) =>
          el('li', {}, [
            el('div', { className: 'meta-row' }, [
              el('strong', {
                text: `${STATUS_LABEL[item.old_status] || item.old_status} → ${STATUS_LABEL[item.new_status] || item.new_status}`,
              }),
              el('span', { className: 'muted', text: formatDateTime(item.created_at) }),
            ]),
            el('div', {
              className: 'muted',
              text: item.changed_by_user?.display_name || 'Система',
            }),
            item.comment ? el('p', { text: item.comment }) : null,
          ]),
        ),
      ),
    );

    return section;
  }

  async function reload() {
    const fresh = await api.getWorkCard(workItemId);
    await paint(fresh);
  }
}
