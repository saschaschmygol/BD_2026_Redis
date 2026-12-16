# Hosting Provider 

## Требования

- •	Java 17+, Spring Boot 3.x, Spring Data JPA (Hibernate), PostgreSQL в Docker Compose.

## Запуск

Из корня проекта соберите и запустите приложение и PostgreSQL:

```bash
docker compose up --build -d
```

С хоста API доступно по `http://localhost:8080`. Compose пробрасывает порт `127.0.0.1:8080` на порт `8080` контейнера приложения. Для проверки отправьте в Postman `GET http://localhost:8080/api/data-centers`. После запуска ожидается `200 OK` и JSON-массив.


## Проверка API в Postman

### Создание данных

#### 1. Создать дата-центр

**`POST`** `http://localhost:8080/api/data-centers`

```json
{
  "name": "Moscow DC-1",
  "location": "Москва"
}
```

Скопируйте `id` из ответа в переменную `dataCenterId`.

#### 2. Создать клиента

**`POST`** `http://localhost:8080}/api/clients`

```json
{
  "name": "ООО Ромашка",
  "email": "ops@example.com"
}
```

Скопируйте `id` из ответа в переменную `clientId`.

#### 3. Создать сервер с гарантийным талоном

**`POST`** `http://localhost:8080/api/servers`

```json
{
  "hostname": "srv-01.example.net",
  "cpuCores": 16,
  "ramGb": 64,
  "status": "AVAILABLE",
  "dataCenterId": {{dataCenterId}},
  "warrantySerial": "W-2026-001",
  "warrantyValidUntil": "2028-12-31"
}
```

Скопируйте `id` из ответа в переменную `serverId`.

#### 4. Создать аренду

**`POST`** `http://localhost:8080/api/rentals`

```json
{
  "clientId": {{clientId}},
  "serverId": {{serverId}},
  "startDate": "2026-12-01",
  "endDate": null,
  "monthlyPrice": 14999.00
}
```

### Проверка выборок

Отправьте запросы `GET` без тела. Ожидаемый статус — `200 OK`.

| Что проверяем | Метод | URL | Параметры |
|---|---|---|---|
| Фильтрация серверов (Criteria API) | `GET` | `http://localhost:8080/api/servers` | Во вкладке **Params** задайте `status` = `AVAILABLE`, `dataCenterId` = `{{dataCenterId}}`, `minRamGb` = `32` |
| Серверы по статусу (`findByStatus`) | `GET` | `http://localhost:8080/api/servers/by-status/AVAILABLE` | `status` = `AVAILABLE` в пути |
| Детали сервера (JPQL + `EntityGraph`) | `GET` | `http://localhost:8080/api/servers/{{serverId}}` | `id` = `{{serverId}}` в пути |
| Аренды клиента с данными клиента и сервера (JPQL + `EntityGraph`) | `GET` | `http://localhost:8080/api/rentals/by-client/{{clientId}}` | `clientId` = `{{clientId}}` в пути |
| Количество аренд по серверам (Native SQL) | `GET` | `http://localhost:8080/api/servers/rental-counts` | — |

Эндпоинты создания возвращают DTO, а не JPA-сущности. Для демонстрации двусторонней связи дата-центр добавляет сервер вспомогательным методом `addServer`; при создании аренды сервис синхронно добавляет её со стороны клиента и сервера.

## Самопроверка требований

### Задание 1. Предметная область «хостинг-провайдер»

| Требование | Класс/метод |
|---|---|
| Дата-центр и сервер, связь 1:N | `model/DataCenter`, `model/Server` |
| Сервер и гарантийный талон, связь 1:1 | `model/Server.warrantyCard`, `model/WarrantyCard.server` |
| Клиент и сервер связаны арендой N:M | `model/Client`, `model/Server`, связующая сущность `model/Rental` |
| У аренды есть даты и стоимость | `Rental.startDate`, `Rental.endDate`, `Rental.monthlyPrice` |

### Задание 2. Сущности и связи

| Требование | Класс/метод |
|---|---|
| 3–5 сущностей предметной области | `model/DataCenter`, `Server`, `WarrantyCard`, `Client`, `Rental` |
| Двусторонняя 1:N; владеющая сторона `@ManyToOne`, обратная `@OneToMany(mappedBy = ...)` | `Server.dataCenter`, `DataCenter.servers`; `DataCenter.addServer/removeServer` |
| N:M через сущность-связку с собственными атрибутами и двумя `@ManyToOne` | `Rental` (даты, `monthlyPrice`), `Rental.client`, `Rental.server` |
| Осмысленная связь 1:1 | `Server.warrantyCard`, `WarrantyCard.server` |

### Задание 3. Repository

| Требование | Класс/метод |
|---|---|
| Собственный `JpaRepository` для каждой сущности | `repository/DataCenterRepository`, `ClientRepository`, `ServerRepository`, `WarrantyCardRepository`, `RentalRepository` |
| Запрос, построенный из имени метода | `ServerRepository.findByStatus` |
| JPQL-запрос с `@Query` и загрузкой нужных LAZY-связей | `ServerRepository.findDetailedById`, `RentalRepository.findDetailedByClientId` с `@EntityGraph` |
| Чистый SQL с `@Query(nativeQuery = true)` | `ServerRepository.countRentalsByServer` |

### Задание 4. Service и Criteria API

| Требование | Класс/метод |
|---|---|
| Транзакции на сервисном уровне | `service/DataCenterService`, `ClientService`, `ServerService`, `RentalService`; контроллеры и репозитории транзакции не открывают |
| Методы чтения с `readOnly = true` | `service/*Service` |
| Criteria API с динамическими необязательными фильтрами | `ServerService.list(status, dataCenterId, minRamGb)`; добавляет условия только для переданных параметров |

### Задание 5. Демонстрация и README

| Требование | Класс/метод |
|---|---|
| Проверка функций через REST | `web/DataCenterController`, `ClientController`, `ServerController`, `RentalController`, примеры запросов в разделе «Проверка API в Postman» |
| Инструкция по запуску и проверке | Этот README: `docker compose up --build -d` и сценарий API в Postman |

### Задание со звёздочкой

| Требование | Класс/метод |
|---|---|
| Все связи явно `LAZY` | Все ассоциации в пяти сущностях `model/*` |
| Точечные каскады `PERSIST`/`MERGE`, без `CascadeType.ALL` | `DataCenter.servers`, `Server.warrantyCard` |
| `orphanRemoval = true` для композиции | `DataCenter.servers`, `Server.warrantyCard` |
| Вспомогательные методы синхронизируют обе стороны связей | `DataCenter.addServer/removeServer`, `Server.setWarrantyCard`, `Client.addRental/removeRental`, `Server.addRental/removeRental` |
| Генерация идентификаторов через `SEQUENCE` | Все сущности: `@SequenceGenerator`; определения последовательностей в Flyway-миграции |
| `@Version` для конкурентно изменяемой сущности | `Server.version` |
| `equals/hashCode` не используют коллекции | Все сущности: равенство по типу и ненулевому id, `hashCode` по типу |
| Наружу отдаются DTO, OSIV выключен | `dto/Requests`, `dto/Views`; `spring.jpa.open-in-view: false` в `application.yml` |
| Flyway управляет схемой БД | `src/main/resources/db/migration/V1__init.sql`; `ddl-auto: validate` |
