# Redis в Hosting Provider

PostgreSQL остаётся источником истины. Redis подключён для будущего кеширования и хранения временных данных.

## Подключение

- В `docker-compose.yml` добавлен сервис `redis` с образом `redis:8.2.2-alpine`.
- В `pom.xml` добавлена зависимость `spring-boot-starter-data-redis`.
- В Docker Compose приложение подключается к `redis:6379` через настройку `SPRING_DATA_REDIS_HOST=redis`. С хоста Redis доступен по адресу `127.0.0.1:6379`.
- В `application.yml` отключено автоматическое создание Redis-репозиториев. Существующие JPA-репозитории продолжают работать с PostgreSQL.

## Запуск

Из корня проекта выполните команду

```bash
docker compose up -d
```

Приложение стартует после успешных проверок готовности PostgreSQL и Redis. Для проверки Redis Compose выполняет `redis-cli ping`.

## Проверка Redis

```bash
docker compose exec redis redis-cli ping
```

Ожидаемый ответ — `PONG`.
