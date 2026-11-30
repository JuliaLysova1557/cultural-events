# Информационно-справочная система культурных мероприятий

Курсовой проект: каталог мероприятий, расписание сеансов, запись посетителей,
модерация и администрирование. Система состоит из трёх частей:

- **PostgreSQL 16** — хранение данных, ограничения целостности, триггеры аудита;
- **REST API на Spring Boot 4** — бизнес-правила, JWT-аутентификация, роли;
- **настольный клиент на JavaFX 21** — интерфейс для посетителя, организатора
  и администратора.

Подробности по частям: [сервер](cultural-events-server/README.md) и
[клиент](cultural-events-client/README.md).

## Что нужно установить

| Что | Версия | Зачем |
|---|---|---|
| JDK | 21 или новее | сборка и запуск сервера и клиента |
| Docker Desktop | любая актуальная | контейнер с PostgreSQL |
| Git | любая актуальная | получение исходного кода |
| PowerShell | 5.1 (входит в Windows) | скрипты запуска |

Maven ставить не нужно — в каждом проекте есть `mvnw.cmd`, который скачает
нужную версию сам.

Должны быть свободны порты **5434** (PostgreSQL) и **8081** (сервер).

## Запуск с нуля

```powershell
git clone https://github.com/JuliaLysova1557/cultural-events.git
```

```powershell
cd cultural-events
```

```powershell
.\start-system.ps1 -DemoData
```

Скрипт выполняет всё сам: поднимает контейнер с PostgreSQL, ждёт готовности
базы, при необходимости собирает сервер и клиент, применяет миграции Flyway,
создаёт демонстрационные данные и открывает окно приложения. Первый запуск
занимает несколько минут — Maven скачивает зависимости.

Без ключа `-DemoData` система запустится с пустой базой. Ключ `-Rebuild`
заставляет пересобрать оба проекта заново.

Остановка — контейнер и процессы:

```powershell
.\stop-system.ps1
```

## Демонстрационные учётные записи

Пароль для всех: `Demo2026`.

| Роль | Логин |
|---|---|
| Посетитель | `demo.user@cultural.local` |
| Организатор | `demo.organizer@cultural.local` |
| Администратор | `demo.admin@cultural.local` |

Демонстрационный набор — три пользователя и четыре мероприятия: по одному в
статусах «черновик», «на модерации», «возвращено» и «опубликовано», плюс
активная регистрация. Повторный запуск `prepare-demo-data.ps1` удаляет только
записи с адресами `demo.*@cultural.local` и создаёт набор заново.

Пароли предназначены только для локального показа.

## Запуск по шагам, без скрипта

Пригодится, если скрипт недоступен — например, на macOS или Linux.

1. База данных:

```powershell
docker compose -f cultural-events-server/compose.yaml up -d db
```

2. Сервер (из каталога `cultural-events-server`):

```powershell
.\mvnw.cmd spring-boot:run
```

3. Клиент (из каталога `cultural-events-client`, в отдельном окне):

```powershell
.\mvnw.cmd javafx:run
```

Проверить, что сервер поднялся: `GET http://localhost:8081/api/system/info`.

## Настройки через переменные окружения

| Переменная | Назначение | По умолчанию |
|---|---|---|
| `CULTURAL_EVENTS_DB_URL` | адрес базы | `jdbc:postgresql://localhost:5434/cultural_events` |
| `CULTURAL_EVENTS_DB_USERNAME` | пользователь базы | `cultural_events` |
| `CULTURAL_EVENTS_DB_PASSWORD` | пароль базы | `cultural_events` |
| `CULTURAL_EVENTS_JWT_SECRET` | секрет подписи токенов, от 32 байт | значение для разработки |
| `CULTURAL_EVENTS_API_URL` | адрес API для клиента | `http://127.0.0.1:8081` |

Для любой среды, кроме локальной, секрет JWT обязательно задаётся своим
значением.

## Тесты

Серверные тесты:

```powershell
cd cultural-events-server; .\mvnw.cmd test
```

Клиентские тесты:

```powershell
cd cultural-events-client; .\mvnw.cmd test
```

Проверка запущенной системы по HTTP:

```powershell
.\system-smoke-test.ps1
```

## Сборка комплекта для передачи

```powershell
.\build-distribution.ps1
```

В каталоге `distribution` появятся серверный JAR с `compose.yaml` и клиент с
собственной средой выполнения — запуск через `client\bin\cultural-events.bat`,
отдельная установка Java не требуется.

## Структура проекта

```text
cultural-events-server/     сервер: REST API, бизнес-логика, миграции
  src/main/java/ru/fa/culturalevents/
    auth/ catalog/ organizer/ registration/ admin/ reporting/
    domain/ repository/ config/ common/
  src/main/resources/db/migration/   миграции Flyway V1–V5
cultural-events-client/     клиент: JavaFX, FXML, CSS
  src/main/java/ru/fa/culturalevents/client/
    api/ auth/ catalog/ organizer/ registration/ admin/ ui/ navigation/
start-system.ps1            запуск всей системы
stop-system.ps1             остановка
prepare-demo-data.ps1       демонстрационные данные
build-distribution.ps1      сборка комплекта
system-smoke-test.ps1       проверка запущенной системы
```

## Если что-то не запускается

- **Docker не отвечает.** Откройте Docker Desktop и дождитесь состояния
  «Engine running», затем повторите запуск.
- **Порт занят.** Освободите 5434 и 8081 либо измените порт базы в
  `cultural-events-server/compose.yaml` и адрес в `CULTURAL_EVENTS_DB_URL`.
- **Сервер не находит Java.** Проверьте `java -version` — нужна версия 21 или
  новее; при нескольких JDK задайте `JAVA_HOME`.
- **В консоли вместо русского текста кракозябры.** Выполните `chcp 65001`
  перед запуском скрипта.
- **База осталась от прошлого запуска.** Удалите контейнер и том:
  `docker compose -f cultural-events-server/compose.yaml down -v`, после чего
  запустите систему заново — миграции создадут схему с нуля.
