# Artwell XML MVP

MVP веб-сервиса для загрузки, XSD-валидации, хранения, версионирования и аудита строительных XML-документов.

## Что внутри

- `backend/` — `Spring Boot 3.5` API на `Java 21`
- `frontend/` — `Angular 21` интерфейс на `PrimeNG + Less`
- `docker-compose.yml` — запуск всего стенда
- `sample-data/` — встроенные XML-примеры для демо
- `docs/xsd/` — каталог офлайн-комплектов XSD-схем
- `plan/README.md` — однодневный план реализации

## Что умеет MVP

- загрузка XML-документов через UI
- XSD-валидация
- определение XSD по `xsi:schemaLocation` или `xmlns`
- поддержка legacy demo-схемы для старых XML без namespace
- парсинг ключевых полей документа
- хранение данных в `PostgreSQL`
- хранение оригинальных XML-файлов
- версионирование по номеру документа
- просмотр карточки документа
- скачивание оригинального XML
- аудит загрузок, просмотров и скачиваний
- выбор встроенных XML-примеров прямо в интерфейсе без ручной загрузки файла

## Архитектура

### Backend

- `Spring Boot 3.5`
- `PostgreSQL 16`
- `Flyway` для миграций
- XSD-валидация через стандартные Java XML API
- выбор схемы по namespace/schemaLocation
- XML-парсинг через `DOM + XPath`
- хранение исходных XML в docker volume
- backend-тесты покрывают:
  - XSD-валидацию
  - парсинг ключевых полей
  - загрузку документа
  - создание новой версии
  - аудит
  - скачивание оригинального XML
  - список встроенных XML-примеров

### Frontend

- `Angular 21`
- `PrimeNG`
- `Less`
- единый dashboard:
  - выбор пользователя и роли
  - загрузка XML с локального компьютера
  - popup со встроенными XML-примерами
  - список документов
  - карточка документа
  - история версий
  - аудит-лента

### Docker

- `postgres` — база данных
- `backend` — API и XSD/XML runtime
- `frontend` — `nginx` + Angular bundle + proxy на backend

## XSD-схемы

Бэкенд ищет схемы в каталоге:

```text
docs/xsd/<schemaDir>/idActs/<schemaDir>.xsd
```

`schemaDir` определяется по корневому `xsi:schemaLocation`, а если его нет — по `xmlns`.

Важно:

- комплект схем нужно класть целиком, а не только один `.xsd`;
- относительные `xs:include` и `xs:import` поддерживаются;
- для старых demo XML без namespace используется встроенная classpath-схема `xsd/construction-document.xsd`.

Подробности по структуре каталога: [docs/xsd/README.md](/c:/Users/ilyaf/OneDrive/Desktop/Учёба/10%20семестр/Хакатон/docs/xsd/README.md)

## Как запустить

Из корня проекта:

```bash
docker compose up --build
```

После старта сервис доступен по адресу:

`http://localhost:8080`

## Как проверить MVP

### Вариант 1. Без своих XML

1. Открыть `http://localhost:8080`
2. В блоке загрузки нажать `Выбрать из имеющихся`
3. В popup выбрать:
   - `Валидный XML, версия 1` для первой загрузки
   - `Валидный XML, версия 2` для проверки версионности
   - `Невалидный XML` для проверки ошибки валидации
4. При необходимости скачать любой пример кнопкой `Скачать XML`

### Вариант 2. Через локальные файлы

Использовать файлы из каталога `sample-data/`:

- `sample-data/valid-document-v1.xml`
- `sample-data/valid-document-v2.xml`
- `sample-data/invalid-document.xml`

Проверочный сценарий:

1. Загрузить `valid-document-v1.xml`
2. Проверить, что документ появился в списке и карточке
3. Загрузить `valid-document-v2.xml`
4. Проверить, что появилась версия `v2`
5. Скачать XML из истории версий
6. Загрузить `invalid-document.xml`
7. Проверить, что пришла ошибка XSD-валидации и событие появилось в аудите

## Конфигурация

Основные runtime-параметры:

- `APP_STORAGE_ROOT` — каталог хранения оригинальных XML
- `APP_VALIDATION_SCHEMA_ROOT` — каталог XSD-схем, по умолчанию `docs/xsd`
- `APP_SAMPLE_DOCUMENTS_ROOT` — каталог встроенных XML-примеров

По умолчанию в Docker используются:

- `/app/storage/xml`
- `/app/docs/xsd`
- `/app/sample-data`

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

Сборка контейнеров:

```bash
docker compose build backend frontend
```
