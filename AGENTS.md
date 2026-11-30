# AGENTS.md

## Что это за проект

**Mimimimetr** — учебное Spring Boot-приложение: пользователь регистрируется, видит пары котов, голосует за более милого, в конце получает топ-10. Данные — PostgreSQL, миграции — Flyway, UI — Thymeleaf.

## Стек

- Java **11**, Spring Boot **2.4.5**
- Maven (wrapper `mvnw`, глобальный Maven не нужен)
- Spring Web / WebFlux, Spring Security, Spring Data JPA, Thymeleaf
- PostgreSQL, Flyway, Lombok
- Docker (`Dockerfile`, `docker-compose.yml`) — опционально

## Окружение (Windows)

- JDK 11: `C:\Program Files\Eclipse Adoptium\jdk-11.0.33.10001-hotspot`
- PowerShell; Git: `C:\Program Files\Git\cmd\git.exe`
- Перед сборкой выставлять `JAVA_HOME`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-11.0.33.10001-hotspot"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
```

## Команды

```powershell
# сборка без тестов
.\mvnw.cmd -B -DskipTests package

# тесты
.\mvnw.cmd -B test

# запуск приложения на встроенной H2 (PostgreSQL не нужен)
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev

# запуск с PostgreSQL (когда поднят docker compose)
.\mvnw.cmd spring-boot:run
```

Приложение: <http://localhost:8080/mimimimetr>

## База данных

- **dev-профиль**: встроенная H2, файл `./data/mimimimetr` (в `.gitignore`), Flyway применяет миграции.
- **PostgreSQL**: через `docker compose up -d postgres` (порт `5433`, база `mimimimetr`, пользователь/пароль `postgres`). Переменные окружения: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`.
- Миграции используют `bigserial` — ID в сущностях `long`.

## Структура

```
src/main/java/com/example/mimimimetr/
  controllers/CatController.java   — веб-логика Thymeleaf-версии
  controllers/ApiAuthController.java — REST: login/register/me/logout
  controllers/ApiCatController.java  — REST: pair/votes/top/restart
  services/                        — CatService, UserService (+Impl), VotingService
  dto/                             — CatDto, PairDto, UserDto, запросы
  repositories/                    — Spring Data JPA
  entities/                        — Cat, User
  config/                          — SecurityConfig, AppConfig
src/main/resources/
  templates/                       — mimimimetr.html, top10cats.html, registration.html
  db/migration/                    — V1__init.sql, V2__addUsers.sql
```

## REST API (для SPA)

Базовый путь `/mimimimetr/api`, авторизация — сессия, CSRF — cookie `XSRF-TOKEN`
(заголовок `X-XSRF-TOKEN` для POST).

| Метод | Путь | Описание |
|---|---|---|
| POST | `/api/auth/register` | регистрация + автоматический вход, 201 |
| POST | `/api/auth/login` | вход, 200 |
| GET | `/api/auth/me` | текущий пользователь или 401 |
| POST | `/api/auth/logout` | выход, 204 |
| GET | `/api/pair` | текущая пара котов + прогресс |
| POST | `/api/votes` | голос `{ "catId": 1 }` → следующая пара |
| GET | `/api/top` | топ-10 |
| POST | `/api/restart` | сброс прогресса и новая очередь, 204 |

## Фронтенд (SPA)

Отдельный проект в соседней папке `..\mimimimetr-frontend`:
React 18 + TypeScript + Vite 5 + Tailwind 3, роутинг `react-router-dom`.

```powershell
cd ..\mimimimetr-frontend
$env:Path = "$env:LOCALAPPDATA\nodejs;" + $env:Path   # портативный Node 26
npm.cmd install
npm.cmd run dev      # http://localhost:5173, проксирует /mimimimetr на :8080
npm.cmd run build    # tsc --noEmit && vite build
```

В dev-режиме бэкенд должен быть запущен на `localhost:8080` с профилем `dev`.
Если `npm` ругается на политику выполнения — использовать `npm.cmd`.

## Текущее состояние

- Критичные баги исправлены в ветке `fix/critical-bugs`: пароль БД, Flyway, Spring Security, `findById`, NPE, регистрация, шаблоны.
- Тесты переведены на JUnit 5, surefire 3.2.5, 19 тестов проходят.
- Flyway применяет миграции при старте. Нужен **PostgreSQL 13** (Flyway 7.5.4 не поддерживает 17+).

## Осталось сделать

1. `create.sql` в корне — дубликаты `CREATE TABLE`, удалить или почистить.
2. `Dockerfile` использует устаревший образ `adoptopenjdk/openjdk11`.
3. Нет `README.md` и CI (GitHub Actions).
4. Обновление до Spring Boot 3.x / Java 21 — отдельная задача.
5. В `CatController` логика всё ещё живёт в контроллере — кандидат на вынос в сервисы (в REST-версии уже вынесено в `VotingService`).
6. SPA: собрать production-бандл и отдавать его из Spring Boot (сейчас только dev через Vite).

## Правила работы

- Не коммитить `target/`, `.idea/`, `*.iml`.
- Секреты и пароли не хардкодить — только переменные окружения.
- После изменений в Java: `.\mvnw.cmd -B -DskipTests package`, затем `.\mvnw.cmd -B test`.
- Крупные изменения (схема БД, зависимости, обновление Spring Boot) — сначала план, потом код.
