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
  controllers/CatController.java   — вся веб-логика
  services/                        — CatService, UserService (+Impl)
  repositories/                    — Spring Data JPA
  entities/                        — Cat, User
  config/                          — SecurityConfig, AppConfig
src/main/resources/
  templates/                       — mimimimetr.html, top10cats.html, registration.html
  db/migration/                    — V1__init.sql, V2__addUsers.sql
```

## Текущее состояние

- Критичные баги исправлены в ветке `fix/critical-bugs`: пароль БД, Flyway, Spring Security, `findById`, NPE, регистрация, шаблоны.
- Тесты переведены на JUnit 5, surefire 3.2.5, 19 тестов проходят.
- Flyway применяет миграции при старте. Нужен **PostgreSQL 13** (Flyway 7.5.4 не поддерживает 17+).

## Осталось сделать

1. `create.sql` в корне — дубликаты `CREATE TABLE`, удалить или почистить.
2. `Dockerfile` использует устаревший образ `adoptopenjdk/openjdk11`.
3. Нет `README.md` и CI (GitHub Actions).
4. Обновление до Spring Boot 3.x / Java 21 — отдельная задача.
5. В `CatController` логика всё ещё живёт в контроллере — кандидат на вынос в сервисы.

## Правила работы

- Не коммитить `target/`, `.idea/`, `*.iml`.
- Секреты и пароли не хардкодить — только переменные окружения.
- После изменений в Java: `.\mvnw.cmd -B -DskipTests package`, затем `.\mvnw.cmd -B test`.
- Крупные изменения (схема БД, зависимости, обновление Spring Boot) — сначала план, потом код.
