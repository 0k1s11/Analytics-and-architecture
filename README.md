# Ремонт под контролем

Документация проекта разложена по назначению из исходного файла `Аналитика и архитектура.docx`.

Репозиторий: https://github.com/Ciomant/Analytics-and-architecture

---

## Код MVP (3 варианта)

| Папка | Что внутри |
| --- | --- |
| `frontend/` | Фронтенд (Vite + vanilla JS) с mock API — исходный вариант UI |
| `backend/` | Бэкенд (Java 21 / Spring Boot) из `repairControl` |
| `final/` | Финальная сборка: фронт + бэкенд вместе (localhost) |

Для проверки fullstack используйте папку **`final/`**.

---

## Как скачать и запустить (для проверяющих)

**Важно:** все команды ниже — в **CMD**, из папки, куда вы скачали/клонировали этот репозиторий.  
Не запускайте `npm` из `C:\Users\Имя` — там нет `package.json`.

### 1. Скачать проект

**ZIP (без Git):**

1. Откройте: https://github.com/Ciomant/Analytics-and-architecture  
2. **Code** → **Download ZIP**  
3. Распакуйте, например в: `C:\Users\Имя\Projects\Analytics-and-architecture`  
4. Дальше в CMD заходите **в эту папку**.

**Через Git** (скачать Git: https://git-scm.com/download/win):

```bat
cd /d C:\Users\Имя\Projects
git clone https://github.com/Ciomant/Analytics-and-architecture.git
cd Analytics-and-architecture
```

### 2. Что установить один раз

| Программа | Откуда скачать | Зачем |
| --- | --- | --- |
| **Node.js LTS** | https://nodejs.org/ | frontend |
| **JDK 21** | https://adoptium.net/temurin/releases/?version=21 | backend |
| **Apache Maven** | https://maven.apache.org/download.cgi (Binary zip) | сборка backend |
| **PostgreSQL 16** | https://www.enterprisedb.com/downloads/postgres-postgresql-downloads | база (рекомендуется) |

После установки закройте и снова откройте CMD:

```bat
node -v
java -version
mvn -v
```

Если `mvn` не находится — вызывайте полным путём, например:

```bat
C:\Users\Имя\tools\apache-maven-3.9.9\bin\mvn.cmd -v
```

**PostgreSQL (один раз):** при установке пароль лучше `postgres`, затем:

```bat
"C:\Program Files\PostgreSQL\16\bin\psql.exe" -U postgres -h localhost -c "CREATE DATABASE repair_control;"
```

Логин/пароль в проекте: `postgres` / `postgres`, порт `5432`, БД `repair_control`.

### 3. Подготовка (из папки скачанного репозитория)

Подставьте **свой** путь вместо примера:

```bat
cd /d C:\Users\Имя\Projects\Analytics-and-architecture\final
npm install
```

Файл `.env` в папке `final` (рядом с `package.json`):

```env
VITE_USE_MOCK=false
VITE_API_BASE_URL=
```

Если файла нет — скопируйте `.env.example` в `.env`.

Таблицы и демо-данные создаются **сами** при первом запуске backend (Flyway + seed).

### 4. Запуск (каждый раз — два окна CMD)

**Окно 1 — Backend**

```bat
cd /d C:\Users\Имя\Projects\Analytics-and-architecture\final\backend
mvn -DskipTests spring-boot:run
```

Дождитесь: `Started RepairControlApplication`.

- Health: http://localhost:8080/actuator/health  
- Swagger: http://localhost:8080/swagger-ui.html  

Если порт 8080 занят — backend уже запущен, второе окно не нужно.

**Окно 2 — Frontend**

```bat
cd /d C:\Users\Имя\Projects\Analytics-and-architecture\final
npm run dev
```

Откройте в браузере: **http://localhost:5173/**

Не открывайте `index.html` двойным кликом.

### 5. Без PostgreSQL (профиль H2)

```bat
cd /d C:\Users\Имя\Projects\Analytics-and-architecture\final\backend
mvn -DskipTests spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Frontend — так же из `final`: `npm run dev`.

### 6. Демо-аккаунты

| Email | Пароль |
| --- | --- |
| `customer@demo.local` | `Password123` |
| `executor@demo.local` | `Password123` |

1. Войти заказчиком → создать объект → добавить исполнителя `executor@demo.local`  
2. Войти исполнителем → создать карточку → начать работу → сдать с фото  
3. Заказчиком принять / вернуть на доработку → отметить оплату по карточке  

### 7. Тесты

```bat
cd /d C:\Users\Имя\Projects\Analytics-and-architecture\final\backend
mvn test
```

### 8. Частые ошибки

| Ошибка | Что сделать |
| --- | --- |
| `Could not read package.json` | Вы не в папке `final`. Сделайте `cd /d` в папку скачанного репозитория, затем в `final` |
| `Port 8080 was already in use` | Backend уже запущен |
| `Failed to fetch` / не логинится | Сначала backend, потом frontend |
| `mvn` / `java` / `node` не найдены | Не установлены или CMD не перезапущен |

---

## Структура репозитория

```text
docs/          — аналитика и архитектура
openapi/       — API-контракт
frontend/      — вариант 1: фронт с mock
backend/       — вариант 2: бэкенд
final/         — вариант 3: финальный fullstack ← запуск отсюда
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

## Экраны

- `#/login`
- `#/objects`
- `#/objects/new`
- `#/objects/:id`
- `#/objects/:id/members`
- `#/objects/:id/work-items/new`
- `#/objects/:id/work-items/:id`
