# Информационная система культурных мероприятий

Серверная часть курсового проекта. Приложение предоставляет REST API для JavaFX-клиента и хранит данные в PostgreSQL.

## Технологии

- Java 21
- Spring Boot 4
- Spring Web и Spring Security
- Spring Data JPA и Hibernate
- PostgreSQL
- Flyway
- Maven

## Быстрый запуск базы данных

```powershell
docker compose up -d db
```

Параметры подключения по умолчанию подходят только для локальной разработки:

- база данных: `cultural_events`
- пользователь: `cultural_events`
- пароль: `cultural_events`
- порт: `5434` на компьютере и `5432` внутри контейнера

Для другой среды задайте переменные `CULTURAL_EVENTS_DB_URL`,
`CULTURAL_EVENTS_DB_USERNAME` и `CULTURAL_EVENTS_DB_PASSWORD`.

Для среды, отличной от локальной разработки, обязательно задайте собственный
секрет подписи токенов длиной не менее 32 байт:

```powershell
$env:CULTURAL_EVENTS_JWT_SECRET = "replace-with-a-long-random-secret-value"
```

## Запуск сервера

```powershell
.\mvnw.cmd spring-boot:run
```

Проверка запуска:

```text
GET http://localhost:8081/api/system/info
```

## Авторизация

Регистрация пользователя:

```text
POST /api/auth/register
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "Strong123",
  "fullName": "Иван Иванов"
}
```

Вход выполняется запросом `POST /api/auth/login` с полями `email` и
`password`. Оба запроса возвращают JWT. Для защищённых методов его нужно
передавать в заголовке `Authorization: Bearer <токен>`.

Проверить текущего пользователя и валидность токена можно запросом
`GET /api/auth/me`.

Публичная регистрация всегда назначает роль `USER`. Роли `ORGANIZER` и
`ADMIN` назначаются только администратором.

## Каталог мероприятий

После авторизации доступны:

- `GET /api/events` — каталог с поиском, фильтрами, сортировкой и пагинацией;
- `GET /api/events/{id}` — карточка опубликованного мероприятия и его сеансы;
- `GET /api/categories` — справочник активных категорий.

Параметры каталога: `q`, `categoryId`, `from`, `to`, `page`, `size`,
`sortBy` (`title`, `createdAt`, `ageLimit`) и `direction` (`asc`, `desc`).

## Кабинет организатора

Эндпоинты `/api/organizer/events/**` доступны только роли `ORGANIZER`.
Организатор может создавать и изменять собственные черновики, управлять их
сеансами и отправлять готовое мероприятие на модерацию. После отправки статус
меняется с `DRAFT` на `SUBMITTED`, дальнейшее редактирование блокируется.

Справочник площадок доступен по адресу `GET /api/venues`.

## Кабинет администратора

Эндпоинты `/api/admin/**` доступны только роли `ADMIN`:

- `GET /api/admin/moderation/events` — очередь отправленных мероприятий;
- `POST /api/admin/moderation/events/{id}/approve` — публикация;
- `POST /api/admin/moderation/events/{id}/reject` — отклонение с причиной;
- `GET /api/admin/users` — поиск и постраничный список пользователей;
- `PATCH /api/admin/users/{id}` — изменение роли и блокировка пользователя.

После смены роли или блокировки ранее выданные пользователю JWT немедленно
перестают действовать. Администратор не может отключить себя или снять с себя
роль `ADMIN`.

## Регистрация на сеансы

Для роли `USER` доступны:

- `POST /api/registrations/sessions/{sessionId}` — запись на будущий сеанс;
- `DELETE /api/registrations/{registrationId}` — отмена записи;
- `GET /api/registrations/me` — история собственных регистраций.

Свободные места проверяются внутри транзакции с блокировкой сеанса. Это не
позволяет параллельным запросам превысить установленную вместимость.

## Статистика и аудит

- `GET /api/organizer/statistics` — показатели и популярные мероприятия организатора;
- `GET /api/admin/statistics` — общая статистика системы;
- `GET /api/admin/audit` — постраничный журнал действий с фильтрами `action`
  и `entityType`.

Журнал заполняется триггерами PostgreSQL для пользователей, мероприятий,
сеансов и регистраций, поэтому изменения фиксируются независимо от точки входа.

Схема базы данных создаётся миграциями Flyway. Hibernate работает в режиме `validate` и не изменяет структуру таблиц самостоятельно.

