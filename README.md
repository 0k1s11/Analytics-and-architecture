# Ремонт под контролем

Локальный fullstack MVP: сайт (frontend) + API (backend) + база PostgreSQL.

Репозиторий: https://github.com/Ciomant/remont-pod-kontrolem

**Важно:** все команды ниже запускаются в **CMD** из папки, куда вы скачали/клонировали проект.  
Если проект лежит, например, в `C:\Users\Имя\Downloads\remont-pod-kontrolem`, сначала всегда делайте:

```bat
cd /d C:\Users\Имя\Downloads\remont-pod-kontrolem
```

Подставьте **свой** путь. Не запускайте `npm` из `C:\Users\...` — там нет `package.json`.

---

## 1. Скачать проект

### Вариант A — ZIP с GitHub (без Git)

1. Откройте: https://github.com/Ciomant/remont-pod-kontrolem  
2. Кнопка зелёная **Code** → **Download ZIP**  
3. Распакуйте архив в удобную папку, например:  
   `C:\Users\Имя\Projects\remont-pod-kontrolem`  
4. Дальше в CMD заходите **именно в эту папку**.

### Вариант B — через Git

Скачать Git: https://git-scm.com/download/win  

```bat
cd /d C:\Users\Имя\Projects
git clone https://github.com/Ciomant/remont-pod-kontrolem.git
cd remont-pod-kontrolem
```

---

## 2. Что установить на компьютер (один раз)

| Программа | Откуда скачать | Зачем |
| --- | --- | --- |
| **Node.js LTS** | https://nodejs.org/ | запуск frontend |
| **JDK 21** | https://adoptium.net/temurin/releases/?version=21 | запуск backend |
| **Apache Maven** | https://maven.apache.org/download.cgi (Binary zip) | сборка backend |
| **PostgreSQL 16** | https://www.enterprisedb.com/downloads/postgres-postgresql-downloads | база данных |

После установки **закройте и снова откройте CMD**, затем проверьте:

```bat
node -v
java -version
mvn -v
```

Если `mvn` не находится — добавьте папку `bin` Maven в PATH  
или вызывайте Maven полным путём, например:

```bat
C:\Users\Имя\tools\apache-maven-3.9.9\bin\mvn.cmd -v
```

### PostgreSQL (один раз)

1. Установите PostgreSQL 16. Пароль суперпользователя лучше поставить: `postgres`  
2. Создайте базу (в CMD, путь к `psql` может отличаться):

```bat
"C:\Program Files\PostgreSQL\16\bin\psql.exe" -U postgres -h localhost -c "CREATE DATABASE repair_control;"
```

Логин/пароль по умолчанию в проекте: `postgres` / `postgres`, порт `5432`, БД `repair_control`.

---

## 3. Подготовка проекта (из папки проекта)

Откройте **CMD** и перейдите в папку скачанного проекта:

```bat
cd /d C:\путь\к\remont-pod-kontrolem
```

Установите зависимости frontend:

```bat
npm install
```

Проверьте файл `.env` в корне проекта (рядом с `package.json`). Должно быть:

```env
VITE_USE_MOCK=false
VITE_API_BASE_URL=
```

Если файла нет — скопируйте `.env.example` в `.env`.

Зависимости backend подтянутся сами при первом `mvn … spring-boot:run`.

Таблицы и демо-данные создаются **автоматически** при первом запуске backend (Flyway + seed).  
Отдельный SQL seed руками запускать не нужно.

---

## 4. Запуск (каждый раз — два окна CMD)

### Окно 1 — Backend

```bat
cd /d C:\путь\к\remont-pod-kontrolem\backend
mvn -DskipTests spring-boot:run
```

Дождитесь строки: `Started RepairControlApplication`.

Проверка:

- http://localhost:8080/actuator/health  
- Swagger: http://localhost:8080/swagger-ui.html  

Если порт 8080 занят — уже запущен старый backend. Закройте то окно или завершите процесс, не поднимайте второй.

### Окно 2 — Frontend

```bat
cd /d C:\путь\к\remont-pod-kontrolem
npm run dev
```

Откройте в браузере: **http://localhost:5173/**

Не открывайте `index.html` двойным кликом.

---

## 5. Демо-аккаунты

| Email | Пароль |
| --- | --- |
| `customer@demo.local` | `Password123` |
| `executor@demo.local` | `Password123` |

Короткий сценарий:

1. Войти заказчиком → создать объект → добавить исполнителя `executor@demo.local`  
2. Войти исполнителем → создать карточку → начать работу → сдать с фото  
3. Заказчиком принять / вернуть на доработку → отметить оплату по карточке  

---

## 6. Запуск тестов

Из папки проекта:

```bat
cd /d C:\путь\к\remont-pod-kontrolem\backend
mvn test
```

---

## 7. Если нет PostgreSQL — режим H2

Backend без установки Postgres (данные в файле `backend\data\`):

```bat
cd /d C:\путь\к\remont-pod-kontrolem\backend
mvn -DskipTests spring-boot:run "-Dspring-boot.run.profiles=h2"
```

Frontend — так же из корня проекта: `npm run dev`.

---

## 8. Частые ошибки

| Ошибка | Что сделать |
| --- | --- |
| `Could not read package.json` | Вы не в папке проекта. Сделайте `cd /d` в папку, куда скачали репозиторий |
| `Port 8080 was already in use` | Backend уже запущен — второе окно не нужно |
| `Failed to fetch` / не логинится | Сначала запустите backend (окно 1), потом frontend |
| `docker` не является командой | Docker не нужен, если PostgreSQL установлен локально |
| `mvn` / `java` / `node` не найдены | Программа не установлена или CMD не перезапущен после установки |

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
