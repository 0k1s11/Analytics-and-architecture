import { renderLoginPage } from './pages/login.js';
import { renderObjectsPage } from './pages/objects.js';
import { renderObjectCreatePage } from './pages/object-create.js';
import { renderObjectDetailPage } from './pages/object-detail.js';
import { renderMembersPage } from './pages/members.js';
import { renderWorkCardCreatePage } from './pages/work-card-create.js';
import { renderWorkCardPage } from './pages/work-card.js';

function parseHash() {
  const raw = location.hash.replace(/^#/, '') || '/objects';
  const [pathPart, queryPart = ''] = raw.split('?');
  const path = pathPart.startsWith('/') ? pathPart : `/${pathPart}`;
  const query = Object.fromEntries(new URLSearchParams(queryPart));
  return { path, query };
}

export async function startRouter() {
  const route = async () => {
    const { path, query } = parseHash();

    if (path === '/' || path === '') {
      location.hash = '#/objects';
      return;
    }

    if (path === '/login') {
      await renderLoginPage();
      return;
    }

    if (path === '/objects') {
      await renderObjectsPage(query);
      return;
    }

    if (path === '/objects/new') {
      await renderObjectCreatePage();
      return;
    }

    let match = path.match(/^\/objects\/(\d+)$/);
    if (match) {
      await renderObjectDetailPage(match[1]);
      return;
    }

    match = path.match(/^\/objects\/(\d+)\/members$/);
    if (match) {
      await renderMembersPage(match[1]);
      return;
    }

    match = path.match(/^\/objects\/(\d+)\/work-items\/new$/);
    if (match) {
      await renderWorkCardCreatePage(match[1]);
      return;
    }

    match = path.match(/^\/objects\/(\d+)\/work-items\/(\d+)$/);
    if (match) {
      await renderWorkCardPage(match[1], match[2]);
      return;
    }

    location.hash = '#/objects';
  };

  window.addEventListener('hashchange', route);
  await route();
}
