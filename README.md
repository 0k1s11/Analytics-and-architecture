# Ремонт под контролем

Документация проекта разложена по назначению из исходного файла `Аналитика и архитектура.docx`.

## Код MVP (3 варианта)

| Папка | Что внутри |
| --- | --- |
| `frontend/` | Фронтенд (Vite + vanilla JS) с mock API — исходный вариант UI |
| `backend/` | Бэкенд (Java 21 / Spring Boot) из `repairControl` |
| `final/` | Финальная сборка: фронт + бэкенд вместе (localhost) |

### Быстрый старт финального варианта

```bash
cd final
npm install
npm run dev
```

Backend (из `final/backend` или `backend/`):

```bash
cd backend
# нужен JDK 21+ ; для быстрого старта без PostgreSQL:
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

Сайт: http://localhost:5173  

Демо-аккаунты:

- `customer@demo.local` / `Password123`
- `executor@demo.local` / `Password123`

## Структура репозитория

```text
docs/          — аналитика и архитектура
openapi/       — API-контракт
frontend/      — вариант 1: фронт с mock
backend/       — вариант 2: бэкенд
final/         — вариант 3: финальный fullstack
README.md
```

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
