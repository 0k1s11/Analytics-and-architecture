# Ремонт под контролем

Локальный fullstack MVP: **frontend (Vite + vanilla JS)** + **backend (Java 21 / Spring Boot)**.

- Frontend: корень репозитория
- Backend: папка `backend/`

---

## Что нужно установить один раз

| Программа | Зачем | Как проверить |
| --- | --- | --- |
| **Node.js LTS** | запуск сайта | `node -v` |
| **JDK 21** | запуск API | `java -version` |
| **Maven** | сборка backend | `mvn -v` |

PostgreSQL **не обязателен** для локального демо: используем профиль **h2** (встроенная БД).

Если Maven не в PATH, можно вызывать так (подставь свой путь):

```text
C:\Users\...\tools\apache-maven-3.9.9\bin\mvn.cmd
```

---

## Как запустить (каждый раз)

Нужны **два терминала**. Сначала backend, потом frontend.

### Терминал 1 — Backend

```powershell
cd путь\к\проекту\backend
mvn -DskipTests spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Жди строку вроде: `Started RepairControlApplication`.

Проверка: http://localhost:8080/actuator/health  
Swagger: http://localhost:8080/swagger-ui.html

### Терминал 2 — Frontend

```powershell
cd путь\к\проекту
npm install
npm run dev
```

Открой в браузере: **http://127.0.0.1:5173/**

Vite проксирует `/api` → `http://localhost:8080`.  
В `.env` должно быть `VITE_USE_MOCK=false`.

---

## Демо-аккаунты

| Email | Пароль | Роль |
| --- | --- | --- |
| `customer@demo.local` | `Password123` | Заказчик |
| `executor@demo.local` | `Password123` | Исполнитель |

1. Войди заказчиком → создай объект с датами плана.
2. На объекте добавь исполнителя (email `executor@demo.local`).
3. Выйди → войди исполнителем → создай карточку работ, приложи фото/видео, отправь.

---

## Важно

- **Не открывай `index.html` / `open.html` двойным кликом**, если нужен живой backend — используй `npm run dev`.
- `open.html` — офлайн-сборка (после `npm run build`), удобна только с mock.
- Mock без Java: в `.env` поставь `VITE_USE_MOCK=true`.
- Если вчера всё работало, а сегодня логин не идёт — почти всегда **не запущен backend**. Запусти Терминал 1 снова.

---

## Вариант с PostgreSQL (не обязательно)

```powershell
cd backend
docker compose up -d
mvn -DskipTests spring-boot:run
```

База: `repair_control`, пользователь/пароль: `postgres` / `postgres`.

---

## Частые ошибки

| Симптом | Что сделать |
| --- | --- |
| `Failed to fetch` / «Не удалось выполнить вход» | Запущен ли backend на 8080? |
| Белый экран | Открывай через `npm run dev`, не `file://` |
| Порт 5173 занят | Vite подскажет другой порт (например 5174) |
| Порт 8080 занят | Закрой старый Java-процесс или смени порт |
| `mvn` / `java` не найдена | Установи JDK 21 + Maven, переоткрой терминал |

---

## Экраны

- `#/login`
- `#/objects`
- `#/objects/new`
- `#/objects/:id`
- `#/objects/:id/members`
- `#/objects/:id/work-items/new`
- `#/objects/:id/work-items/:id`

## Исходный документ

Проект: «Ремонт под контролем». Версия БА 1.1 от 18.08.2026. Ответственные: Максим, Никита. Исходный статус: «Согласовано к проектированию».

## Быстрая навигация

- Scope и решения → `docs/00-scope-and-decisions.md`
- Системные требования и безопасность → `docs/01-system-requirements.md`
- Архитектура → `docs/02-architecture.md`
- Модель данных → `docs/03-data-model.md`
- RBAC и статусы → `docs/04-rbac-and-statuses.md`
- UI → `docs/05-ui-flows.md`
- Трассировка и тесты → `docs/06-traceability-and-tests.md`
- Архитектурные решения → `docs/adr/`
- API → `openapi/openapi.yaml`
- Фронт (mock) → `frontend/`
- Бэкенд → `backend/`
- Финальный fullstack → `final/`

## Основной стек

Frontend: HTML5/CSS3/JavaScript ES6+.  
Backend: Java 21/Spring Boot 3.4.  
DB: PostgreSQL 16 (локально также доступен профиль H2).  
ORM: Hibernate 6/Spring Data JPA.  
API: REST/JSON.  
Tests: JUnit 5/Mockito.  
Migrations: Flyway.  
Files: `./uploads`.

## Основной жизненный цикл

`PLANNED → IN_PROGRESS → ON_REVIEW → AWAITING_PAYMENT → PAID`

Ветка возврата:

`ON_REVIEW → REWORK → IN_PROGRESS → ON_REVIEW`

## MVP

В MVP входят объекты, участники, карточки работ, сдача фотографиями, комментарии, история статусов, финансовые агрегаты, авторизация, RBAC, миграции, seed и localhost-развёртывание.

Не входят самостоятельная регистрация, сброс пароля, удаление/архивирование/восстановление, обязательное видео, realtime-чат и production-ready масштабирование.
