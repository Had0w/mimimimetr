# AGENTS.md — память проекта Mimimimetr

Этот файл читается агентом автоматически. Здесь — что за проект, как он устроен,
какой стиль кода принят и чего делать нельзя. Обновляй его после крупных изменений.

---

## 1. Что это

**Mimimimetr** — учебное приложение: регистрация, пары котиков, голосование за более
милого, топ-10 в конце. Два репозитория:

| Репозиторий | Что внутри |
|---|---|
| https://github.com/Had0w/mimimimetr | Spring Boot: REST API + старая Thymeleaf-версия |
| https://github.com/Had0w/mimimimetr-frontend | React SPA, отдельный проект |

Основной UI нового поколения — SPA. Thymeleaf-шаблоны остаются рабочими и не должны ломаться.

## 2. Стек

**Бэкенд**
- Java **11**, Spring Boot **2.4.5** (обновление до 3.x — отдельная большая задача)
- Maven Wrapper (`mvnw.cmd`), глобальный Maven не нужен
- Spring Web, Spring Security, Spring Data JPA, Thymeleaf, Lombok
- PostgreSQL + Flyway; для разработки — встроенная H2 (профиль `dev`)
- Docker (`Dockerfile`, `docker-compose.yml`) — опционально

**Фронтенд**
- React 18, TypeScript (strict), Vite 5, Tailwind CSS 3, react-router-dom 6
- Без UI-китов, без стейт-менеджеров: контекст + хуки

## 3. Окружение (Windows)

- JDK 11: `C:\Program Files\Eclipse Adoptium\jdk-11.0.33.10001-hotspot`
- Git: `C:\Program Files\Git\cmd\git.exe`, GitHub CLI: `C:\Program Files\GitHub CLI\gh.exe`
- Node.js 26 (LTS) установлен **портативно**: `%LOCALAPPDATA%\nodejs`
- PowerShell; перед Maven-командами выставлять `JAVA_HOME`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-11.0.33.10001-hotspot"
$env:Path = "$env:JAVA_HOME\bin;" + $env:Path
```

- Для npm добавлять Node в PATH и вызывать **`npm.cmd`** (политика выполнения PowerShell
  блокирует `npm.ps1`):

```powershell
$env:Path = "$env:LOCALAPPDATA\nodejs;" + $env:Path
npm.cmd install
```

## 4. Команды

**Бэкенд** (`C:\Users\serge\Documents\Projects\mimimimetr`)

```powershell
.\mvnw.cmd -B -DskipTests package        # сборка
.\mvnw.cmd -B test                       # 19 тестов, JUnit 5
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev   # H2, без PostgreSQL
.\mvnw.cmd spring-boot:run               # PostgreSQL из docker compose
```

Приложение: <http://localhost:8080/mimimimetr>, API: `/mimimimetr/api`.

**Фронтенд** (`C:\Users\serge\Documents\Projects\mimimimetr-frontend`)

```powershell
npm.cmd install
npm.cmd run dev      # http://localhost:5173, проксирует /mimimimetr → :8080
npm.cmd run build    # tsc --noEmit && vite build
```

Перед работой с SPA бэкенд должен быть запущен на `:8080` с профилем `dev`.

## 5. Структура

```
mimimimetr/
  src/main/java/com/example/mimimimetr/
    controllers/CatController.java      — Thymeleaf-страницы (legacy)
    controllers/ApiAuthController.java  — REST: register/login/me/logout
    controllers/ApiCatController.java   — REST: pair/votes/top/restart
    services/                           — CatService, UserService, VotingService (+Impl)
    repositories/                       — Spring Data JPA
    entities/                           — Cat, User (только внутри приложения)
    dto/                                — CatDto, PairDto, UserDto, *Request
    config/                             — SecurityConfig, AppConfig
  src/main/resources/
    templates/                          — mimimimetr.html, top10cats.html, registration.html
    db/migration/                       — V1__init.sql, V2__addUsers.sql
    application.properties              — PostgreSQL (по умолчанию)
    application-dev.properties          — H2

mimimimetr-frontend/
  src/api/client.ts        — единая fetch-обёртка: CSRF, ошибки, эндпоинты
  src/api/types.ts         — Cat, Pair, User
  src/auth/AuthContext.tsx — пользователь, login/register/logout
  src/components/          — Layout, CatCard, ProgressBar, TopList
  src/pages/               — LoginPage, RegisterPage, VotePage, TopPage
  src/App.tsx              — роутинг + RequireAuth
  src/index.css            — Tailwind + базовые классы (.btn, .field)
```

## 6. Данные и БД

- Миграции Flyway: `bigserial` для ID, в сущностях — `long`. Не менять на `serial`:
  Hibernate (`ddl-auto=validate`) это ловит.
- Менять схему — только новой миграцией `V3__...sql`, старые не редактировать.
- Flyway 7.5.4 (из Boot 2.4.5) не поддерживает PostgreSQL 17+. Нужен **PostgreSQL 13**.
- **PostgreSQL локально не устанавливать** — только Docker: `docker compose up -d postgres`
  (порт `5433`, база/пользователь/пароль `mimimimetr`/`postgres`).
- Переменные окружения: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`.
- dev-профиль: H2-файл `./data/mimimimetr`, режим `MODE=PostgreSQL`, данные в `.gitignore`.

## 7. REST API

Базовый путь `/mimimimetr/api`. Авторизация — HTTP-сессия. CSRF — cookie `XSRF-TOKEN`
(заголовок `X-XSRF-TOKEN` для POST). Cookie сессии и CSRF имеют `path=/` — из-за context-path
и прокси Vite.

| Метод | Путь | Ответ |
|---|---|---|
| POST | `/api/auth/register` | `201` + сессия (авто-вход) |
| POST | `/api/auth/login` | `200`, `401` при ошибке |
| GET | `/api/auth/me` | `200` / `401` |
| POST | `/api/auth/logout` | `204` |
| GET | `/api/pair` | текущая пара + `progress`, `finished` |
| POST | `/api/votes` | `{ "catId": 1 }` → следующая пара |
| GET | `/api/top` | топ-10 |
| POST | `/api/restart` | `204`, новая очередь |

Правила API:
- наружу отдаём только DTO, сущности — никогда;
- ошибки — `ResponseStatusException` с понятным русским текстом;
- неавторизованный `/api/**` → `401` JSON, а не редирект на форму логина.

## 8. Стиль кода

### Java
- Идентификаторы и код — по-английски; тексты для пользователя (ошибки, UI) — по-русски.
- Пакеты по слоям: `controllers`, `services`, `repositories`, `entities`, `dto`, `config`.
- Новый код — **constructor injection**; setter/field injection остаётся только в legacy
  `CatController` и `UserServiceImpl` (переписывать без задачи не нужно).
- Бизнес-логика — в сервисах, контроллеры тонкие. Пример для подражания — `VotingService`.
- Lombok: `@Data`, `@NoArgsConstructor`, `@AllArgsConstructor` для DTO/сущностей.
- Транзакции — `@Transactional` на методах сервиса, не на контроллере.
- Комментарии — по делу; в legacy уже есть русские комментарии, новый код — без «шума».
- Тесты — JUnit 5, MockMvc standalone, H2 в `src/test/resources/application.properties`.

### React / TypeScript
- Только функциональные компоненты и хуки. `strict: true`, `any` не использовать.
- Все запросы — через `src/api/client.ts`; URL и типы не размазывать по компонентам.
- Страницы — в `src/pages`, переиспользуемые блоки — в `src/components`.
- Приватные страницы оборачиваются в `<RequireAuth>`; сессия — в `AuthContext`.
- Токены не хранить в `localStorage`; авторизация только на session-cookie + CSRF.
- Ошибки показывать текстом в форме, без `alert`.

### Визуальный язык SPA
- Светлая «кремовая» тема, крупные скругления, мягкие тени, много воздуха.
- Палитра Tailwind: `cream #FFF9F2`, `ink #201A17`, `coral #FF6B5E`, `peach #FFB59E`,
  `mint #7BD3B6`, `butter #FFE08A`; тени `shadow-card` / `shadow-soft`.
- Базовые классы в `index.css`: `.btn`, `.btn-primary`, `.btn-ghost`, `.field`.
- Карточки котов — фото 4:5, бейдж-цифра, сердечко с популярностью, hover-подъём.
- Тон текстов — дружелюбный, с кошачьими эмодзи (🐾 😻 🏆), но без перебора.
- Обязательны `focus-visible`-кольца, адаптивность и горячие клавиши `1`/`2`.

## 9. Git и процесс

- Ветки: `fix/...`, `feat/...`, `docs/...`; в `master` — только через PR.
- Коммиты — по-английски, conventional-префикс: `fix:`, `feat:`, `docs:`, `refactor:`.
  Тело — маркеры `-`, по одному изменению на строку.
- Почта в коммитах — только noreply: `67383806+Had0w@users.noreply.github.com`
  (Git настроен глобально, не менять).
- Не коммитить: `target/`, `.idea/`, `*.iml`, `node_modules/`, `dist/`, `data/`, `*.local`.
- Секреты и пароли — только через переменные окружения, никогда в код и в чат.
- Перед PR: `mvnw.cmd test` + `npm.cmd run build`, вручную пройти
  регистрация → голосование → топ-10.

## 10. Грабли, на которые уже наступали

1. **npm 11 блокирует install-скрипты.** Для `esbuild` разрешение лежит в `package.json` →
   `allowScripts`. Если сборка падает на esbuild — `npm.cmd install-scripts approve esbuild`.
2. **`npm` в PowerShell** падает на политике выполнения — использовать `npm.cmd`.
3. **`changeSessionId()` после регистрации** требует существующей сессии: сначала
   `getSession(true)`, потом менять ID и сохранять контекст.
4. **Выход удаляет CSRF-cookie.** Клиент перед POST сам получает токен через GET `/auth/me`,
   иначе первый запрос после logout получает `403`.
5. **Proxy Vite** работает, только если `server.servlet.session.cookie.path=/`.
6. **Hibernate validate** падает при расхождении типов миграций и сущностей (`serial` vs `long`).
7. **PowerShell-запросы** — `Invoke-WebRequest -UseBasicParsing`; `curl` — это алиас.
8. **GitHub CLI** требует Git в PATH: `$env:Path = "C:\Program Files\Git\cmd;" + $env:Path`.
9. **Портативный Node** не в PATH по умолчанию — добавлять `%LOCALAPPDATA%\nodejs`.
10. **`docker-compose.yml` тянет `postgres` без тега** (это уже 17+), а Flyway 7.5.4 её не понимает.
    Перед запуском зафиксировать `postgres:13`. Заодно убрать лишний `privileged: true` у приложения.

## 11. Текущее состояние

- `master` содержит: критичные багфиксы, H2 dev-профиль, REST API, `VotingService`, DTO.
- 19 тестов зелёные, SPA собирается, сценарий проверен в браузере.
- SPA опубликован отдельным репозиторием, PR #1 и #2 смержены.
- Thymeleaf-версия работает параллельно с REST API.

## 12. Ближайшие задачи

1. Отдавать production-сборку SPA из Spring Boot (или отдельным nginx) — сейчас только Vite dev.
2. `README.md` в обоих репозиториях + CI (GitHub Actions: `mvnw test`, `npm run build`).
3. `Dockerfile`: заменить устаревший `adoptopenjdk/openjdk11`; в compose — `postgres:13` вместо `postgres`, убрать `privileged`.
4. Удалить/почистить дублирующий `create.sql` в корне.
5. Поднять PostgreSQL 13 в Docker и проверить продовый профиль с Flyway.
6. Постепенно вынести остатки логики из `CatController`, затем обновление до Boot 3 / Java 21.

## 13. Чего не делать

- Не устанавливать PostgreSQL локально на компьютер.
- Не менять `pom.xml`-зависимости и схему БД без плана.
- Не ломать Thymeleaf-страницы, если задача про SPA (и наоборот).
- Не отдавать JPA-сущности в JSON и не добавлять `@JsonIgnore`-костыли вместо DTO.
- Не переписывать весь legacy-код «заодно» — только то, что нужно задаче.
- Не пушить секреты, реальные почты и пароли.
