# Repair Control — backend MVP

Локальный backend для системы «Ремонт под контролем».
Стек: Java 21, Spring Boot 3.4, PostgreSQL 16, Flyway, JWT.

## Что умеет этот MVP

- вход по email/паролю, JWT
- объекты ремонта и роли CUSTOMER / EXECUTOR
- карточки работ и статусы
- сдача фото, комментарии, история статусов
- финансовые суммы объекта считаются на лету

## Демо-аккаунты

После первого запуска:

- заказчик: `customer@demo.local` / `Password123`
- исполнитель: `executor@demo.local` / `Password123`

Уже создан демо-объект, оба пользователя в нём состоят.

## Как запустить

Полная инструкция для проверяющего: [`../docs/INSTRUKCIYA-PROVERYAYUSHCHEGO.md`](../docs/INSTRUKCIYA-PROVERYAYUSHCHEGO.md).

1. JDK 21 + Maven + PostgreSQL 16 (БД `repair_control`, user/password `postgres`/`postgres`)  
   или `docker compose up -d`.
2. `mvn -DskipTests spring-boot:run`  
   (без Postgres: добавь `"-Dspring-boot.run.profiles=h2"`).
3. Seed поднимается сам при пустой БД (`DemoDataSeeder`).
4. Тесты: `mvn test`.

Сервер: http://localhost:8080  
Swagger: http://localhost:8080/swagger-ui.html  
Health: http://localhost:8080/actuator/health

IntelliJ: **File → Open** → эта папка → `RepairControlApplication`.

## Полезные запросы

Логин:

`POST /api/auth/login`

```json
{ "email": "customer@demo.local", "password": "Password123" }
```

Дальше во все запросы:

`Authorization: Bearer <accessToken>`

Текущий пользователь: `GET /api/users/me`  
Мои объекты: `GET /api/objects`

## Статусы карточки

`PLANNED → IN_PROGRESS → ON_REVIEW → AWAITING_PAYMENT → PAID`

Возврат: `ON_REVIEW → REWORK → IN_PROGRESS`

На проверку карточка уходит через `POST /api/work-cards/{id}/submissions` с 1–10 фото.
Остальные переходы — `POST /api/work-cards/{id}/transitions`.
