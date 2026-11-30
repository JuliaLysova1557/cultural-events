# Информационная система культурных мероприятий

Проект состоит из Spring Boot REST API, PostgreSQL и JavaFX-клиента.

## Быстрый запуск

Требуются Docker Desktop и JDK 21 или новее.

```powershell
.\start-system.ps1 -DemoData
```

Сценарий запускает PostgreSQL и сервер, при необходимости собирает проекты,
заполняет демонстрационные данные и открывает JavaFX-клиент.

Остановка системы:

```powershell
.\stop-system.ps1
```

## Демонстрационные учётные записи

Пароль для всех записей: `Demo2026`.

- пользователь: `demo.user@cultural.local`;
- организатор: `demo.organizer@cultural.local`;
- администратор: `demo.admin@cultural.local`.

Повторное выполнение `prepare-demo-data.ps1` удаляет только прежние записи с
адресами `demo.*@cultural.local`, после чего создаёт чистый демонстрационный набор.

## Сборка комплекта

```powershell
.\build-distribution.ps1
```

Готовый серверный JAR и автономный JavaFX runtime-образ создаются в каталоге
`distribution`. Клиентский образ включает собственную Java Runtime Environment.

