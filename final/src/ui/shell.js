import { clearSession, getUser, isAuthenticated } from '../lib/session.js';
import { isMockMode } from '../api/client.js';
import { el, button } from './dom.js';

export function renderShell(content, { title, actions = [], back = null } = {}) {
  const user = getUser();
  const app = document.getElementById('app');
  app.innerHTML = '';

  const header = el('header', { className: 'topbar' }, [
    el('div', { className: 'topbar__brand' }, [
      el('a', { href: '#/objects', className: 'brand', title: 'К списку объектов' }, [
        el('span', { className: 'brand__mark', text: 'РПК' }),
        el('span', { className: 'brand__name', text: 'Ремонт под контролем' }),
      ]),
      isMockMode()
        ? el('span', { className: 'pill', text: 'Mock API' })
        : el('span', { className: 'pill pill--live', text: 'Live API' }),
    ]),
    el('div', { className: 'topbar__meta' }, [
      user
        ? el('div', { className: 'userchip' }, [
            el('strong', { text: user.display_name }),
            el('span', { text: user.email }),
          ])
        : null,
      user
        ? button('Выйти', {
            variant: 'ghost',
            onClick: () => {
              clearSession();
              location.hash = '#/login';
            },
          })
        : null,
    ]),
  ]);

  const headChildren = [];
  if (back?.href) {
    headChildren.push(
      el('a', { className: 'back-link', href: back.href }, [
        el('span', { className: 'back-link__arrow', text: '←' }),
        el('span', { text: back.label || 'Назад' }),
      ]),
    );
  }
  if (title || actions.length) {
    const titleRow = [];
    if (title) titleRow.push(el('h1', { className: 'page__title', text: title }));
    if (actions.length) titleRow.push(el('div', { className: 'page__actions' }, actions));
    headChildren.push(el('div', { className: 'page__title-row' }, titleRow));
  }

  const main = el('main', { className: 'page' }, [
    headChildren.length ? el('div', { className: 'page__head' }, headChildren) : null,
    el('div', { className: 'page__body' }, content),
  ]);

  app.append(header, main);
}

export function requireAuthGuard() {
  if (!isAuthenticated()) {
    location.hash = '#/login';
    return false;
  }
  return true;
}

export function guestGuard() {
  if (isAuthenticated()) {
    location.hash = '#/objects';
    return false;
  }
  return true;
}
