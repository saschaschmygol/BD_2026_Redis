# Redis в Hosting Provider

PostgreSQL остаётся источником истины. Redis хранит копию справочника дата-центров, временные счётчики просмотров и рейтинг серверов по числу аренд.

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
    $r = Invoke-WebRequest -UseBasicParsing -Uri "$api/servers/$($server.id)"
    "$($r.StatusCode) X-View-Count: $($r.Headers['X-View-Count'])"
    Start-Sleep -Seconds 1
}
# 200 X-View-Count: 1
# 200 X-View-Count: 2
# 200 X-View-Count: 3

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
```
