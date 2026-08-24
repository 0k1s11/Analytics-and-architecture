# Ремонт под контролем

Локальный fullstack MVP: **frontend (Vite + vanilla JS)** + **backend (Java 21 / Spring Boot)**.

## Структура

```text
frontend → корень репозитория (этот README)
backend/ → Spring Boot API из repairControl.zip
```

## Как запустить вместе (localhost)

### 1. База данных

Нужен PostgreSQL 16. Самый простой путь — Docker из папки backend:

```bash
cd backend
docker compose up -d
```

База: `repair_control`, пользователь/пароль: `postgres` / `postgres`.

### 2. Backend

В IntelliJ: **Open** → папка `backend` → запустить `RepairControlApplication`.

Или из терминала (нужен JDK 21 + Maven):

```bash
cd backend
mvn spring-boot:run
```

Проверка: http://localhost:8080/actuator/health  
Swagger: http://localhost:8080/swagger-ui.html

### 3. Frontend

```bash
npm install
npm run dev
```

Открой http://localhost:5173  

Vite проксирует `/api` → `http://localhost:8080`.  
В `.env` стоит `VITE_USE_MOCK=false` (живой backend).

### Демо-аккаунты

| Email | Пароль | Роль |
| --- | --- | --- |
| `customer@demo.local` | `Password123` | Заказчик |
| `executor@demo.local` | `Password123` | Исполнитель |

## Важно

- **Не открывай `index.html` / `open.html` двойным кликом**, если нужен живой backend: браузер не пустит запросы на API. Используй `npm run dev`.
- `open.html` — офлайн-сборка (после `npm run build`), удобна только с mock.
- Чтобы снова включить mock без Java: в `.env` поставь `VITE_USE_MOCK=true`.

## Экраны

- `#/login`
- `#/objects`
- `#/objects/new`
- `#/objects/:id`
- `#/objects/:id/members`
- `#/objects/:id/work-items/new`
- `#/objects/:id/work-items/:id`
