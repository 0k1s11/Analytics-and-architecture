import './style.css';
import { startRouter } from './router.js';
import { isAuthenticated } from './lib/session.js';

if (!location.hash) {
  location.hash = isAuthenticated() ? '#/objects' : '#/login';
}

startRouter();
