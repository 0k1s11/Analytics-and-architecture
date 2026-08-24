import { api } from '../api/client.js';
import { ApiError } from '../lib/errors.js';
import { isValidEmail } from '../lib/constants.js';
import { setSession } from '../lib/session.js';
import { el, field, button, errorBlock } from '../ui/dom.js';
import { guestGuard, renderShell } from '../ui/shell.js';

export async function renderLoginPage() {
  if (!guestGuard()) return;

  const form = el('form', { className: 'panel form', novalidate: true }, [
    el('p', {
      className: 'lede',
      text: 'Войдите под seed-аккаунтом. Самостоятельная регистрация в MVP не предусмотрена.',
    }),
    field({
      label: 'Email',
      name: 'email',
      type: 'email',
      required: true,
      placeholder: 'customer@demo.local',
    }),
    field({
      label: 'Пароль',
      name: 'password',
      type: 'password',
      required: true,
      placeholder: 'password123',
    }),
    el('div', { className: 'demo-accounts' }, [
      el('p', { text: 'Демо-аккаунты:' }),
      el('code', { text: 'customer@demo.local / password123' }),
      el('code', { text: 'executor@demo.local / password123' }),
      el('code', { text: 'executor2@demo.local / password123' }),
    ]),
    el('div', { className: 'form__actions' }, [
      button('Войти', { type: 'submit', variant: 'primary' }),
    ]),
    el('div', { className: 'form__feedback', 'aria-live': 'polite' }),
  ]);

  renderShell(form, { title: 'Вход' });

  const feedback = form.querySelector('.form__feedback');
  const submitBtn = form.querySelector('button[type="submit"]');

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    feedback.innerHTML = '';

    const data = new FormData(form);
    const email = String(data.get('email') || '').trim();
    const password = String(data.get('password') || '');

    if (!email || !password) {
      feedback.append(errorBlock('Email и пароль обязательны'));
      return;
    }
    if (!isValidEmail(email)) {
      feedback.append(errorBlock('Введите корректный email'));
      return;
    }

    submitBtn.disabled = true;
    submitBtn.textContent = 'Вход…';

    try {
      const result = await api.login({ email, password });
      setSession({
        accessToken: result.accessToken,
        user: result.user || { email },
      });
      // OpenAPI LoginResponse может не отдавать user — добираем через /api/users/me
      if (!result.user) {
        const me = await api.me();
        setSession({ accessToken: result.accessToken, user: me });
      }
      location.hash = '#/objects';
    } catch (err) {
      const message =
        err instanceof ApiError ? err.message : 'Не удалось войти. Попробуйте ещё раз.';
      feedback.append(errorBlock(message));
    } finally {
      submitBtn.disabled = false;
      submitBtn.textContent = 'Войти';
    }
  });
}
