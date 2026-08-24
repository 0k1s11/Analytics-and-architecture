import { clearSession, getUser, isAuthenticated } from '../lib/session.js';
import { isMockMode } from '../api/client.js';
import { el, button } from './dom.js';

export function renderShell(content, { title, actions = [] } = {}) {
  const user = getUser();
  const app = document.getElementById('app');
  app.innerHTML = '';

  const header = el('header', { className: 'topbar' }, [
    el('div', { className: 'topbar__brand' }, [
      el('a', { href: '#/objects', className: 'brand' }, [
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
  if (title) headChildren.push(el('h1', { className: 'page__title', text: title }));
  if (actions.length) headChildren.push(el('div', { className: 'page__actions' }, actions));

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
