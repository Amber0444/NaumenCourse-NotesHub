# NotesHub — приложение для заметок с поддержкой тегов

Веб-приложение для ведения личных заметок. Пользователь регистрируется, создаёт, редактирует и
удаляет заметки, помечает их тегами, закрепляет заметки, ищет по заголовку и тексту и фильтрует
по тегу. Администратор управляет пользователями и видит все заметки системы.

Проект реализован по трёхслойной архитектуре: **Thymeleaf + Bootstrap (представление) →
сервисы и DTO (бизнес-логика) → JPA-сущности и Spring Data репозитории (данные)**.
Интерфейс на Thymeleaf + Bootstrap и REST API (`/api/**`) входят в один проект NotesHub.
Отдельный SPA-фронтенд не используется. Приложение собирается в исполняемый jar и упаковано
в Docker; для совместного запуска с PostgreSQL есть `docker-compose.yml`.

## Стек технологий

| Технология | Версия / назначение |
|---|---|
| Java | 17 |
| Spring Boot | 3.5.16 |
| Spring MVC, Spring Security | веб-слой, аутентификация/авторизация, CSRF |
| Spring Data JPA / Hibernate | работа с БД, Hibernate 6.6 |
| Thymeleaf + Bootstrap | серверные шаблоны и оформление (Bootstrap 5.3.3 CSS подключается с CDN jsDelivr) |
| H2 | файловая БД в режиме разработки/запуска по умолчанию |
| PostgreSQL | профиль `postgres` |
| Maven | сборка, Maven Wrapper в комплекте |
| Docker / Docker Compose | сборка образа и запуск с PostgreSQL |
| Lombok | сокращение boilerplate в DTO, сущностях, сервисах |
| SLF4J / Logback | логирование |
| JUnit 5 + Mockito + AssertJ + MockMvc | юнит- и интеграционные тесты |

## Возможности

**Пользователь (`USER`)**

- регистрация, вход по логину/паролю, выход;
- список своих заметок с пагинацией;
- создание, редактирование, удаление заметки;
- закрепление/открепление заметки (`pinned`);
- создание и удаление тегов, привязка/отвязка тегов к заметке;
- фильтрация заметок по тегу, поиск по заголовку и тексту (без учёта регистра);
- смена своего пароля с проверкой текущего.

**Администратор (`ADMIN`)**

- просмотр списка пользователей с пагинацией;
- блокировка/разблокировка пользователя (`enabled`);
- просмотр всех заметок системы с поиском и фильтрацией по тегу;
- администратор не может заблокировать собственную учётную запись.

**Технические особенности**

- пароли в БД хранятся только в виде BCrypt-хэша;
- ролевая модель `USER`/`ADMIN`, ограничения на уровне URL и методов сервисов (`@PreAuthorize`);
- проверка владения заметкой/тегом в сервисах — чужой ресурс недоступен даже при прямом обращении к API;
- CSRF-защита форм и REST-запросов;
- Bean Validation для всех входных данных;
- единый JSON-формат ошибок REST API;
- методы сервисов покрыты юнит-тестами, дополнительно есть интеграционные тесты MVC/REST/безопасности.

## Запуск

Для запуска понадобятся Docker.

1. Запустите Docker.
2. Из корня проекта выполните:

```bash
docker compose up --build -d
```

Приложение будет доступно по адресу <http://localhost:8080>. Для входа откройте
<http://localhost:8080/login>.

### Первичный администратор

При первом запуске создаётся администратор:

- имя пользователя — `admin`;
- пароль — `admin12345`.

Логин и пароль можно переопределить переменными окружения `ADMIN_USERNAME` и `ADMIN_PASSWORD`.
Отключить создание администратора: `ADMIN_SEED_ENABLED=false`. **В рабочем окружении обязательно
смените пароль администратора** (страница «Сменить пароль»).

Обычного пользователя можно создать через форму регистрации или `POST /api/auth/register`.

## Архитектура

```mermaid
flowchart TB
    subgraph P["Слой представления"]
        TV["Thymeleaf-шаблоны<br/>Bootstrap"]
        MVC["MVC-контроллеры<br/>controller.web"]
        API["REST-контроллеры<br/>controller.api"]
    end

    subgraph B["Слой бизнес-логики"]
        SEC["Spring Security<br/>аутентификация, CSRF, роли"]
        SVC["Сервисы<br/>NoteService, TagService, UserService"]
        DTO["DTO, мапперы, Bean Validation"]
        SECV["@PreAuthorize + проверка владения"]
    end

    subgraph D["Слой данных"]
        REPO["Spring Data JPA<br/>UserRepository, NoteRepository, TagRepository"]
        ENT["JPA-сущности<br/>User, Note, Tag"]
        DB[("H2 / PostgreSQL")]
    end

    TV --> MVC
    MVC --> SVC
    API --> SVC
    MVC --> SEC
    API --> SEC
    SEC --> SECV
    SVC --> DTO
    SVC --> REPO
    REPO --> ENT
    ENT --> DB
```

**Поток запроса:** контроллер принимает валидированный DTO или параметры, вызывает сервис;
сервис проверяет права, выполняет бизнес-операцию в транзакции через репозитории и возвращает DTO;
контроллер отдаёт JSON (REST) либо модель для Thymeleaf-шаблона. Сущности наружу не
сериализуются — только DTO.

## Модель данных и ER-диаграмма

```mermaid
erDiagram
    USERS ||--o{ NOTES : "владеет (1:N)"
    USERS ||--o{ TAGS : "владеет (1:N)"
    NOTES ||--o{ NOTE_TAGS : "помечена"
    TAGS ||--o{ NOTE_TAGS : "используется"

    USERS {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar role
        boolean enabled
        timestamp created_at
    }
    NOTES {
        bigint id PK
        varchar title
        varchar content
        bigint owner_id FK
        boolean pinned
        timestamp created_at
        timestamp updated_at
    }
    TAGS {
        bigint id PK
        varchar name
        bigint owner_id FK
        unique owner_id_name
    }
    NOTE_TAGS {
        bigint note_id FK
        bigint tag_id FK
        unique note_id_tag_id
    }
```

- `Note_Tag` из ТЗ реализован как join-таблица `note_tags` связи `@ManyToMany` между `Note` и `Tag`
  (с ограничением уникальности пары `note_id`, `tag_id`).
- У заметки один владелец (`owner_id`), у тега — тоже; пользователь видит только свои заметки и теги.
- Имена пользователей уникальны. Название тега уникально в пределах владельца без учёта регистра
  (проверяется в `TagService`, в БД — ограничение `owner_id, name`).
- Удаление заметки удаляет её связи с тегами. Удаление тега убирает его из всех заметок
  (`TagService.deleteTag`).
- Время создания/обновления заметки и создания пользователя заполняется через JPA-хуки
  `@PrePersist`/`@PreUpdate`.

## Безопасность

- **Аутентификация:** Spring Security, форма `/login` (username/password). Для REST-клиентов —
  `POST /api/auth/login` с JSON; после входа создаётся HTTP-сессия (`JSESSIONID`).
- **Пароли:** `BCryptPasswordEncoder`, в БД хранится только хэш. Длина пароля 8–72 символа.
- **Роли:** `USER`, `ADMIN`. `AppUserPrincipal` реализует `UserDetails`; заблокированный пользователь
  (`enabled=false`) не может войти.
- **CSRF:** включена для всех небезопасных методов (`POST`, `PUT`, `PATCH`, `DELETE`), в том числе
  для `/api/**`. Для MVC-форм скрытое поле `_csrf` добавляется Thymeleaf/Spring Security.
  Для REST используется cookie `XSRF-TOKEN` и заголовок `X-XSRF-TOKEN`. После успешного входа
  токен ротируется — клиент должен взять новое значение из cookie/ответа `/api/auth/login`.
- **Валидация:** Jakarta Bean Validation на DTO и формах; для REST ошибки возвращаются в едином
  формате с перечнем полей (`fieldErrors`).

## REST API

Базовый путь — `/api`. Все ответы в формате JSON. Аутентификация — сессионная (cookie
`JSESSIONID`), поэтому для небезопасных методов нужен CSRF-токен. Токен берётся из
`GET /api/auth/csrf` и/или из cookie `XSRF-TOKEN`, передаётся в заголовке `X-XSRF-TOKEN`.

### Аутентификация

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| `GET` | `/api/auth/csrf` | публичный | Возвращает `token`, `headerName` (`X-XSRF-TOKEN`), `parameterName` (`_csrf`) и ставит cookie `XSRF-TOKEN` |
| `POST` | `/api/auth/register` | публичный | Регистрация: `{ "username", "password" }` → `201 UserDto` |
| `POST` | `/api/auth/login` | публичный | Вход: `{ "username", "password" }` → `200 UserDto`, ставит `JSESSIONID` и новый `XSRF-TOKEN` |
| `POST` | `/api/auth/logout` | аутентификация | Выход → `204` |
| `GET` | `/api/auth/me` | аутентификация | Текущий пользователь → `UserDto` |
| `PUT` | `/api/auth/password` | аутентификация | Смена пароля: `{ "currentPassword", "newPassword" }` → `204` |

### Заметки (только свои)

| Метод | Путь | Описание |
|---|---|---|
| `GET` | `/api/notes?page=0&size=20&tagId=&q=` | Страница заметок; сортировка: закреплённые, затем по дате изменения |
| `GET` | `/api/notes/{id}` | Заметка по id |
| `POST` | `/api/notes` | Создать: `{ "title", "content", "tagIds": [] }` → `201 NoteDto` |
| `PUT` | `/api/notes/{id}` | Полностью заменить заголовок, текст и набор тегов |
| `DELETE` | `/api/notes/{id}` | Удалить → `204` |
| `PATCH` | `/api/notes/{id}/pinned` | `{ "pinned": true|false }` → `NoteDto` |
| `POST` | `/api/notes/{id}/tags/{tagId}` | Привязать тег → `NoteDto` |
| `DELETE` | `/api/notes/{id}/tags/{tagId}` | Отвязать тег → `NoteDto` |

Пример `NoteDto`:

```json
{
  "id": 1,
  "title": "Купить продукты",
  "content": "Молоко, хлеб, яйца",
  "pinned": true,
  "createdAt": "2026-01-15T10:30:00",
  "updatedAt": "2026-01-15T10:35:00",
  "ownerId": 2,
  "ownerUsername": "admin",
  "tags": [
    { "id": 1, "name": "дом" },
    { "id": 2, "name": "покупки" }
  ]
}
```

`GET /api/notes` и `GET /api/admin/notes` возвращают `PageResponse`:
`content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`.
`page` начинается с `0`; `size` ограничивается диапазоном `1..100`. Поиск `q` не учитывает
регистр и ищет подстроку в заголовке и тексте. `tagId` — фильтр по тегу владельца.

### Теги

| Метод | Путь | Описание |
|---|---|---|
| `GET` | `/api/tags` | Список тегов владельца (по алфавиту) |
| `POST` | `/api/tags` | Создать: `{ "name": "дом" }` → `201 TagDto` |
| `DELETE` | `/api/tags/{id}` | Удалить тег и убрать его из всех заметок → `204` |

### Администрирование (только `ADMIN`)

| Метод | Путь | Описание |
|---|---|---|
| `GET` | `/api/admin/users?page=0&size=20` | Страница пользователей |
| `PATCH` | `/api/admin/users/{id}/enabled` | `{ "enabled": false }` — блокировка/разблокировка → `UserDto` |
| `GET` | `/api/admin/notes?page=0&size=20&tagId=&q=` | Страница всех заметок системы |

## Веб-интерфейс

Thymeleaf-шаблоны находятся в `src/main/resources/templates`. Bootstrap 5.3.3 CSS
подключается с CDN jsDelivr
(`https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css`, с SRI-проверкой),
поэтому для отображения страниц в браузере нужен доступ в интернет.

Страницы:

| Путь | Описание |
|---|---|
| `/login` | форма входа (обрабатывается Spring Security) |
| `/register` | регистрация |
| `/notes` | список заметок: поиск, фильтр по тегу, пагинация, закрепление, редактирование, удаление |
| `/notes/new`, `/notes/{id}/edit` | форма создания/редактирования с выбором тегов |
| `/tags` | управление тегами |
| `/account/password` | смена пароля |
| `/admin/users` | пользователи, блокировка/разблокировка (только администратор) |
| `/admin/notes` | все заметки системы с поиском (только администратор) |

### Скриншоты

![Страница входа](docs/screenshots/login.png)

![Список заметок](docs/screenshots/notes.png)

![Форма заметки с тегами](docs/screenshots/note-form.png)

![Управление тегами](docs/screenshots/tags.png)

![Пользователи в админ-панели](docs/screenshots/admin-users.png)

![Все заметки в админ-панели](docs/screenshots/admin-notes.png)

## Тестирование

```bash
./mvnw test
```

В проекте 50 тестов:

- `NoteServiceTest` — CRUD заметок, привязка/отвязка тегов, закрепление, фильтрация/поиск,
  нормализация пагинации, проверка владения (18 тестов);
- `TagServiceTest` — список/создание/удаление тегов, дубликаты, права доступа (7);
- `UserServiceTest` — регистрация, BCrypt-хэширование, смена пароля, блокировка пользователей,
  защита администратора от самоблокировки (9);
- `ApplicationIntegrationTest` — MockMvc-проверки MVC/REST, ролей, CSRF, валидации, входа,
  отображения шаблонов, создание заметки через форму, блокировка пользователя (14);
- `CsrfCookieFlowIntegrationTest` — реальный сценарий с cookie `XSRF-TOKEN`: получение токена,
  вход, изменяющий запрос, отказ без CSRF-заголовка, выход (1);
- `NotesHubApplicationTests` — загрузка контекста Spring Boot (1).