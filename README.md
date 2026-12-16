# Redis в Hosting Provider

PostgreSQL остаётся источником истины. Redis хранит копию справочника дата-центров.

## 1. Подключение

- В `docker-compose.yml` добавлен сервис `redis` с образом `redis:8.2.2-alpine`.
- В `pom.xml` добавлена зависимость `spring-boot-starter-data-redis`.
- В Docker Compose приложение подключается к `redis:6379` через настройку `SPRING_DATA_REDIS_HOST=redis`. С хоста Redis доступен по адресу `127.0.0.1:6379`.
- В `application.yml` отключено автоматическое создание Redis-репозиториев. Существующие JPA-репозитории продолжают работать с PostgreSQL.

### Запуск

Из корня проекта выполните команду

```bash
docker compose up -d
```

Если приложение уже собиралось до добавления кэша, выполните `docker compose up -d --build`.

Приложение стартует после успешных проверок готовности PostgreSQL и Redis. Для проверки Redis Compose выполняет `redis-cli ping`.

### Проверка Redis

```bash
docker compose exec redis redis-cli ping
```

Ожидаемый ответ — `PONG`.

## 2. Кэш справочника дата-центров

При размещении серверов пользователи выбирают дата-центр из общего списка. Новые площадки открывают редко, поэтому список удобно кэшировать целиком.

- `@Cacheable` на `DataCenterService.list()` сохраняет список DTO `List<Views.DataCenterView>` в JSON по ключу `dataCenters::all`.
- `CacheConfig` задаёт TTL 60 секунд. Чтение из кэша не продлевает этот срок.
- `@CacheEvict` на `DataCenterService.create()` удаляет ключ после успешного создания дата-центра. Следующий GET заново читает справочник из PostgreSQL.

### Как повторить проверку

Откройте логи командой `docker compose logs -f app`. Если ключ уже есть, подождите 60 секунд без запросов. Затем выполните шаги в течение минуты. Для POST выберите уникальное имя.

1. Дважды отправьте `GET http://localhost:8080/api/data-centers`. Только первый запрос выполняет SELECT.
2. Проверьте ключ и оставшееся время жизни. Ниже приведён вывод тестового запуска. Значение TTL зависит от времени проверки.

```text
$ docker compose exec redis redis-cli --scan --pattern "dataCenters:*"
dataCenters::all
$ docker compose exec redis redis-cli TTL dataCenters::all
60
```

3. Отправьте `POST http://localhost:8080/api/data-centers` с заголовком `Content-Type: application/json` и телом `{"name":"Cache DC","location":"Perm"}`. До следующего GET команда TTL возвращает `-2` — ключ удалён.
4. Повторите GET дважды. Первый запрос читает обновлённый список из PostgreSQL, второй получает его из Redis. В тесте на пустой базе Redis вернул следующие данные.

```text
$ docker compose exec redis redis-cli --raw GET dataCenters::all
[{"id":1,"name":"Cache DC","location":"Perm"}]
$ docker compose exec redis redis-cli TTL dataCenters::all
60
```
