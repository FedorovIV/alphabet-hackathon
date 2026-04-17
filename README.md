# Artwell XML MVP

MVP веб-сервиса для загрузки, XSD-валидации, хранения и версионирования строительных XML-документов.

## Что внутри

- `backend/` — `Spring Boot` API на Java 21
- `frontend/` — `Angular 21` UI
- `docker-compose.yml` — запуск всего стенда
- `sample-data/` — тестовые XML для демо
- `plan/README.md` — план реализации за 1 день

## Архитектура

### Backend

- `Spring Boot 3.5`
- `PostgreSQL 16`
- `Flyway` для миграций
- XSD-валидация через стандартные Java XML API
- XML-парсинг через DOM + XPath
- хранение исходных XML в docker volume
- backend-тесты написаны через TDD-подход и покрывают:
  - XSD-валидацию
  - парсинг ключевых полей
  - загрузку документа
  - создание новой версии
  - аудит
  - скачивание оригинального XML

### Frontend

- `Angular 21`
- единый dashboard:
  - выбор пользователя и роли
  - загрузка XML
  - список документов
  - карточка документа
  - история версий
  - аудит-лента

### Docker

- `postgres` — БД
- `backend` — API
- `frontend` — `nginx` + Angular bundle + proxy на backend

## Как запустить

Из корня проекта:

```bash
docker compose up --build
```

После старта сервис доступен по адресу:

`http://localhost:8080`

## Как проверить MVP

1. Открыть `http://localhost:8080`
2. В блоке загрузки выбрать `sample-data/valid-document-v1.xml`
3. Загрузить документ
4. Проверить, что документ появился в списке и карточке
5. Загрузить `sample-data/valid-document-v2.xml`
6. Проверить, что появилась версия `v2`
7. Скачать XML из истории версий
8. Для негативного сценария загрузить `sample-data/invalid-document.xml`

## Поддерживаемый сценарий MVP

Текущая версия специально сфокусирована на одном демонстрационном XML-профиле:

- загрузка XML
- XSD-валидация
- парсинг ключевых полей
- сохранение в PostgreSQL
- сохранение оригинального файла
- список документов
- карточка документа
- история версий
- аудит действий

Архитектура подготовлена к добавлению новых XSD и новых XML-парсеров.

## Полезные команды

Backend тесты:

```bash
docker run --rm -v "${PWD}:/workspace" -w /workspace/backend maven:3.9.9-eclipse-temurin-21 mvn test
```

Frontend build:

```bash
cd frontend
npm run build
```
