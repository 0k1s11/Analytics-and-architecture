# Ремонт под контролем — Frontend

Локальный фронтенд MVP по аналитике и OpenAPI из репозитория [Analytics-and-architecture](https://github.com/0k1s11/Analytics-and-architecture).

Стек: **HTML + CSS + JavaScript ES6+** + **Vite** (только для удобного localhost). По умолчанию работает **Mock API**.

## Быстрый старт

```bash
npm install
npm run dev
```

Открой URL из терминала (обычно `http://localhost:5173`).

### Демо-аккаунты

| Email | Пароль | Роль в демо-данных |
| --- | --- | --- |
| `customer@demo.local` | `password123` | Заказчик |
| `executor@demo.local` | `password123` | Исполнитель |
| `executor2@demo.local` | `password123` | Исполнитель |

## Экраны (как в разделе 4.8)

- `#/login`
- `#/objects` (+ фильтр `?role=CUSTOMER|EXECUTOR`)
- `#/objects/new`
- `#/objects/:id`
- `#/objects/:id/members`
- `#/objects/:id/work-items/new`
- `#/objects/:id/work-items/:id`

На каждом экране есть состояния `loading` / `empty` / `error` / `forbidden` (редирект на login или сообщение).

## Mock → реальный backend

1. Скопируй `.env.example` в `.env`
2. Поставь:

```env
VITE_USE_MOCK=false
VITE_API_BASE_URL=http://localhost:8080
```

3. При необходимости раскомментируй proxy в `vite.config.js`

Клиент API: `src/api/client.js`. Логика mock: `src/mock/`.

## Что уже закрыто по критериям

- Жизненный цикл статусов + ветка возврата
- Обязательная причина возврата
- Отправка на проверку только с 1–10 фото
- Финансовые агрегаты объекта
- RBAC в UI (кнопки по роли/статусу) + проверки в mock
- Seed-аккаунты, без регистрации
- Комментарии и история статусов
