# Ремонт под контролем — final (fullstack)

Финальная сборка: frontend + backend в одной папке.

**Все команды — в CMD из этой папки** (или `backend` внутри неё), куда вы скачали репозиторий.

Репозиторий: https://github.com/Ciomant/Analytics-and-architecture  
Полная инструкция: корневой [`README.md`](../README.md)

---

## Установка один раз

Скачать:

- Node.js LTS — https://nodejs.org/
- JDK 21 — https://adoptium.net/temurin/releases/?version=21
- Maven — https://maven.apache.org/download.cgi
- PostgreSQL 16 — https://www.enterprisedb.com/downloads/postgres-postgresql-downloads

Создать БД:

```bat
"C:\Program Files\PostgreSQL\16\bin\psql.exe" -U postgres -h localhost -c "CREATE DATABASE repair_control;"
```

Из папки `final`:

```bat
cd /d C:\путь\к\Analytics-and-architecture\final
npm install
```

В `.env`: `VITE_USE_MOCK=false`

---

## Запуск (два окна CMD)

### Backend

```bat
cd /d C:\путь\к\Analytics-and-architecture\final\backend
mvn -DskipTests spring-boot:run
```

Без Postgres:

```bat
mvn -DskipTests spring-boot:run "-Dspring-boot.run.profiles=h2"
```

### Frontend

```bat
cd /d C:\путь\к\Analytics-and-architecture\final
npm run dev
```

Сайт: **http://localhost:5173/**

---

## Демо-аккаунты

| Email | Пароль |
| --- | --- |
| `customer@demo.local` | `Password123` |
| `executor@demo.local` | `Password123` |
