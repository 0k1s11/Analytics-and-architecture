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

## Как запустить в IntelliJ

1. Установи JDK 21 и PostgreSQL 16.
2. Создай базу `repair_control` (пользователь `postgres`, пароль `postgres`)  
   либо запусти Docker:

   `docker compose up -d`

3. В IntelliJ: **File → Open** → эта папка.
4. Дождись импорта Maven.
5. Запусти `RepairControlApplication`.

Сервер: http://localhost:8080  
Swagger: http://localhost:8080/swagger-ui.html  
Health: http://localhost:8080/actuator/health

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
