# Redis в Hosting Provider

PostgreSQL остаётся источником истины. Redis хранит копию справочника дата-центров, временные счётчики просмотров и рейтинг серверов по числу аренд.

| Сценарий | REST | Ключ Redis |
|---|---|---|
| Кэш дата-центров | `GET`, `POST /api/data-centers` | `dataCenters::all` |
| Просмотры сервера | `GET /api/servers/{id}` | `server:views:{id}` |
| Рейтинг по арендам | `GET /api/servers/ranking?limit=2`, `GET /api/servers/ranking/{id}` | `ranking:server-rentals` |

## 1. Подключение

- В `docker-compose.yml` добавлен сервис `redis` с образом `redis:8.2.2-alpine`.
- В `pom.xml` добавлена зависимость `spring-boot-starter-data-redis`.
- В Docker Compose приложение подключается к `redis:6379` через настройку `SPRING_DATA_REDIS_HOST=redis`. С хоста Redis доступен по адресу `127.0.0.1:6379`.
- В `application.yml` отключено автоматическое создание Redis-репозиториев. Существующие JPA-репозитории продолжают работать с PostgreSQL.

### 🚀 Запуск

Запустите Docker Desktop и выполните команду из корня проекта.

```bash
docker compose up -d
```

Если образ приложения собран из старой версии кода, выполните `docker compose up -d --build`.

Приложение стартует после успешных проверок готовности PostgreSQL и Redis. Для проверки Redis Compose выполняет `redis-cli ping`.

### Проверка приложения и Redis

```powershell
docker compose ps
# app запущен, postgres и redis имеют статус healthy

docker compose exec -T redis redis-cli ping
# PONG

curl.exe -fsS -w "\nHTTP %{http_code}\n" http://localhost:8080/api/data-centers
# []
# HTTP 200
```

На пустой базе API возвращает `[]`. Если приложение ещё запускается, дождитесь строки `Started HostingApplication` в `docker compose logs app` и повторите запрос.

## 2. Кэш справочника дата-центров

При размещении серверов пользователи выбирают дата-центр из общего списка. Новые площадки открывают редко, поэтому список удобно кэшировать целиком.

- `@Cacheable` на `DataCenterService.list()` сохраняет список DTO `List<Views.DataCenterView>` в JSON по ключу `dataCenters::all`.
- `CacheConfig` задаёт TTL 60 секунд. Чтение из кэша не продлевает этот срок.
- `@CacheEvict` на `DataCenterService.create()` удаляет ключ после успешного создания дата-центра. Следующий GET заново читает справочник из PostgreSQL.

### Как повторить проверку

Скопируйте весь блок в PowerShell. Он создаёт два дата-центра с уникальными именами. Первый POST сбрасывает кэш перед проверкой.

```powershell
$url = 'http://localhost:8080/api/data-centers'
$key = 'dataCenters::all'
$tag = [guid]::NewGuid().ToString('N').Substring(0, 8)

@{name="Cache Start $tag"; location='Perm'} | ConvertTo-Json -Compress |
    curl.exe -fsS -H 'Content-Type: application/json' --data-binary '@-' -w "\n" $url

$since = [DateTime]::UtcNow.ToString('o')
curl.exe -fsS -w "\n" $url
curl.exe -fsS -w "\n" $url

docker compose exec -T redis redis-cli --scan --pattern 'dataCenters:*'
# dataCenters::all
docker compose exec -T redis redis-cli TTL $key
# около 60

@{name="Cache Refresh $tag"; location='Perm'} | ConvertTo-Json -Compress |
    curl.exe -fsS -H 'Content-Type: application/json' --data-binary '@-' -w "\n" $url
docker compose exec -T redis redis-cli TTL $key
# -2

curl.exe -fsS -w "\n" $url
curl.exe -fsS -w "\n" $url
docker compose exec -T redis redis-cli --raw GET $key
# JSON-массив DTO, включая Cache Refresh с текущим суффиксом
docker compose exec -T redis redis-cli TTL $key
# около 60

docker compose logs --since $since app |
    Select-String 'from data_centers|No cache entry|Cache entry for|Invalidating cache' |
    ForEach-Object { $_.Line -replace '^.*? : ', '' -replace '(Invalidating cache key \[all\]).*', '$1' }
```

| Шаг | Что видно в логах |
|---|---|
| Первый GET | `No cache entry` и `select ... from data_centers` |
| Второй GET | `Cache entry for key 'all' found` |
| POST | `Invalidating cache key [all]`, затем команда TTL возвращает `-2` |
| Следующий GET | `No cache entry` и новый `select ... from data_centers` |
| Повторный GET | `Cache entry for key 'all' found` |

## 3. Счётчик просмотров карточки сервера

Каждый успешный `GET /api/servers/{id}` увеличивает счётчик `server:views:{id}` на единицу. Заголовок ответа `X-View-Count` показывает новое значение. Просмотр списка серверов и запросы с ответом 404 не учитываются.

`ServerViewCounter` через `StringRedisTemplate` выполняет `INCR` и `EXPIRE ... 86400 NX` в одном атомарном Lua-скрипте. Срок жизни ключа составляет 24 часа с первого просмотра. Следующие просмотры не продлевают срок. После истечения TTL отсчёт начинается с единицы. При ошибке Redis приложение возвращает карточку без заголовка счётчика.

### Проверка через REST и redis-cli

Скопируйте весь блок в PowerShell из корня проекта при запущенном приложении. Каждый запуск создаёт новый дата-центр и сервер в PostgreSQL. ID подставляются автоматически. Строки с `#` показывают пример вывода. ID и оставшееся время могут отличаться.

```powershell
$api = 'http://localhost:8080/api'
$tag = [guid]::NewGuid().ToString('N').Substring(0, 8)

$dcBody = @{ name = "View DC $tag"; location = 'Perm' } | ConvertTo-Json
$dc = Invoke-RestMethod -Method Post -Uri "$api/data-centers" -ContentType 'application/json' -Body $dcBody
$dc.id
# 1

$serverBody = @{
    hostname = "view-$tag.example.net"
    cpuCores = 4
    ramGb = 16
    status = 'AVAILABLE'
    dataCenterId = $dc.id
    warrantySerial = "V-$tag"
    warrantyValidUntil = '2029-01-01'
} | ConvertTo-Json
$server = Invoke-RestMethod -Method Post -Uri "$api/servers" -ContentType 'application/json' -Body $serverBody
$server.id
# 1

1..3 | ForEach-Object {
    curl.exe -fsS -D - -o NUL "$api/servers/$($server.id)" |
        Select-String -Pattern '^HTTP/', '^X-View-Count:'
    Start-Sleep -Seconds 1
}
# HTTP/1.1 200 и X-View-Count: 1
# HTTP/1.1 200 и X-View-Count: 2
# HTTP/1.1 200 и X-View-Count: 3

$key = "server:views:$($server.id)"
docker compose exec -T redis redis-cli --raw --scan --pattern $key
# server:views:1

docker compose exec -T redis redis-cli --raw GET $key
# 3

docker compose exec -T redis redis-cli --raw TTL $key
# 86397

curl.exe -s -o NUL -w "%{http_code}\n" "$api/servers/-1"
# 404

docker compose exec -T redis redis-cli --raw EXISTS server:views:-1
# 0
```

## 4. Рейтинг серверов по количеству аренд

В Sorted Set `ranking:server-rentals` участник — ID сервера, балл — число всех его аренд, включая завершённые. Имена серверов приложение получает из PostgreSQL. Новый сервер начинает с нуля. После фиксации транзакции создания сервера или аренды приложение записывает актуальный балл через `ZADD`.

- `GET /api/servers/ranking?limit=2` возвращает топ-2 через `ZREVRANGE ... WITHSCORES`. По умолчанию выводятся 10 серверов.
- `GET /api/servers/ranking/{id}` возвращает место сервера через `ZREVRANK`. В Redis нумерация начинается с 0, в REST — с 1. При одинаковых баллах Redis сортирует строковые ID в обратном лексикографическом порядке.

При старте приложения и при обращении к отсутствующему ключу рейтинг пересобирается из PostgreSQL через `ServerRepository.countRentalsByServer()`.

### Проверка в PowerShell

Скопируйте блок целиком в PowerShell из корня проекта при запущенном приложении. Скрипт создаёт дата-центр, клиента, два сервера и три аренды. В конце он удаляет только ключ рейтинга и проверяет его восстановление. В комментариях приведён пример для пустой базы. Имена генерируются при каждом запуске, а ID и места зависят от данных в базе.

```powershell
$api = 'http://localhost:8080/api'
$tag = [guid]::NewGuid().ToString('N').Substring(0, 8)
function New-HostingRecord($path, $data) {
    Invoke-RestMethod -Method Post -Uri "$api/$path" -ContentType 'application/json' -Body ($data | ConvertTo-Json)
}

$dc = New-HostingRecord 'data-centers' @{name="DC-$tag"; location='Perm'}
$client = New-HostingRecord 'clients' @{name="Client-$tag"; email="$tag@example.net"}
$a, $b = foreach ($prefix in 'alpha','beta') {
    New-HostingRecord 'servers' @{
        hostname="$prefix-$tag.example.net"; cpuCores=4; ramGb=16; status='AVAILABLE'
        dataCenterId=$dc.id; warrantySerial="$prefix-$tag"; warrantyValidUntil='2029-01-01'
    }
}
$key = 'ranking:server-rentals'
docker compose exec -T redis redis-cli --raw ZSCORE $key $a.id
# 0

$day = 0
foreach ($server in $a,$b,$a) {
    $day++
    $null = New-HostingRecord 'rentals' @{
        clientId=$client.id; serverId=$server.id; monthlyPrice=5000
        startDate="2026-01-0$day"; endDate="2026-01-0$day"
    }
}

curl.exe -sS -w "\n" "$api/servers/ranking?limit=2"
# [{"rank":1,"serverId":1,"hostname":"alpha-2cfbe55f.example.net","rentalCount":2},{"rank":2,"serverId":2,"hostname":"beta-2cfbe55f.example.net","rentalCount":1}]
curl.exe -sS -w "\n" "$api/servers/ranking/$($b.id)"
# {"rank":2,"serverId":2,"hostname":"beta-2cfbe55f.example.net","rentalCount":1}

docker compose exec -T redis redis-cli --raw ZREVRANGE $key 0 1 WITHSCORES
# 1
# 2
# 2
# 1
docker compose exec -T redis redis-cli --raw ZREVRANK $key $b.id
# 1

docker compose exec -T redis redis-cli --raw DEL $key
# 1
curl.exe -sS -w "\n" "$api/servers/ranking?limit=2"
# [{"rank":1,"serverId":1,"hostname":"alpha-2cfbe55f.example.net","rentalCount":2},{"rank":2,"serverId":2,"hostname":"beta-2cfbe55f.example.net","rentalCount":1}]
docker compose exec -T redis redis-cli --raw ZSCORE $key $a.id
# 2
docker compose exec -T redis redis-cli --raw ZSCORE $key $b.id
# 1
```

## 5. ✅ Демонстрация и самопроверка

Запустите проект по инструкции из пункта 1. Выполните блоки PowerShell из пунктов 2–4. Каждый блок сам создаёт нужные записи и подставляет их ID. Строки с `#` показывают ожидаемый вывод.

| Пункт задания | Класс / метод или файл |
|---|---|
| **1. Подключение Redis** | [docker-compose.yml](docker-compose.yml) — сервис `redis`, образ и проверка готовности. [pom.xml](pom.xml) — `spring-boot-starter-data-redis`. [application.yml](src/main/resources/application.yml) — настройки Spring Data Redis. |
| **2. Кэш с TTL 60 секунд** | `CacheConfig.dataCenterCache()` — TTL и сериализация DTO. `DataCenterService.list()` — `@Cacheable`. `DataCenterService.create()` — `@CacheEvict`. |
| **3. Счётчик просмотров** | `ServerController.get()` — заголовок `X-View-Count`. `ServerViewCounter.recordView()` — `INCR` и TTL. |
| **4. Рейтинг на Sorted Set** | `ServerService.create()`, `RentalService.create()` и `ServerRanking.update()` — обновление баллов после записи. `ServerRanking.top()`, `place()` и `rebuild()` — топ, место и восстановление из PostgreSQL. |
| **5. Демонстрация** | `DataCenterController.list()/create()`, `ServerController.get()`, `ServerRankingController.top()/place()` — REST. Команды запуска, `curl.exe`, `redis-cli` и примеры вывода приведены в пунктах 1–4 этого README. |
