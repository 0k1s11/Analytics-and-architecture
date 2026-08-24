export function el(tag, attrs = {}, children = []) {
  const node = document.createElement(tag);
  Object.entries(attrs).forEach(([key, value]) => {
    if (value === undefined || value === null || value === false) return;
    if (key === 'className') node.className = value;
    else if (key === 'text') node.textContent = value;
    else if (key === 'html') node.innerHTML = value;
    else if (key.startsWith('on') && typeof value === 'function') {
      node.addEventListener(key.slice(2).toLowerCase(), value);
    } else if (key === 'dataset') {
      Object.entries(value).forEach(([dk, dv]) => {
        node.dataset[dk] = dv;
      });
    } else {
      node.setAttribute(key, value === true ? '' : String(value));
    }
  });

  const list = Array.isArray(children) ? children : [children];
  list.flat().forEach((child) => {
    if (child === null || child === undefined || child === false) return;
    if (typeof child === 'string' || typeof child === 'number') {
      node.appendChild(document.createTextNode(String(child)));
    } else {
      node.appendChild(child);
    }
  });

  return node;
}

export function stateBlock(type, title, text) {
  return el('div', { className: `state state--${type}` }, [
    el('h2', { className: 'state__title', text: title }),
    text ? el('p', { className: 'state__text', text }) : null,
  ]);
}

export function loadingBlock(text = 'Загрузка…') {
  return stateBlock('loading', text);
}

export function emptyBlock(text) {
  return stateBlock('empty', text);
}

export function errorBlock(text) {
  return stateBlock('error', text || 'Произошла ошибка');
}

export function badge(text, tone = 'neutral') {
  return el('span', { className: `badge badge--${tone}`, text });
}

export function field({
  label,
  name,
  type = 'text',
  required = false,
  value = '',
  placeholder = '',
  hint = '',
  rows,
}) {
  const id = `field-${name}`;
  const control =
    type === 'textarea'
      ? el('textarea', {
          id,
          name,
          className: 'input',
          required,
          rows: rows || 4,
          placeholder,
          text: value,
        })
      : el('input', {
          id,
          name,
          className: 'input',
          type,
          required,
          value,
          placeholder,
        });

  return el('label', { className: 'field', for: id }, [
    el('span', { className: 'field__label', text: label }),
    control,
    hint ? el('span', { className: 'field__hint', text: hint }) : null,
  ]);
}

export function button(text, { type = 'button', variant = 'primary', disabled = false, onClick } = {}) {
  return el(
    'button',
    {
      className: `btn btn--${variant}`,
      type,
      disabled,
      onClick,
    },
    text,
  );
}

export function linkButton(href, text, variant = 'ghost') {
  return el('a', { className: `btn btn--${variant}`, href }, text);
}
