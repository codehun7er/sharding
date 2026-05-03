# Распределённое in-memory key-value хранилище с шардированием

## Сборка

```bash
./gradlew build
```

## Запуск

Система состоит из трёх процессов: ShardNode, Router и CLI

### 1 Запуск узлов хранения (ShardNode)

Каждый узел запускается в отдельном терминале:

```bash
./gradlew runNode --args='--nodeId A --host 127.0.0.1 --port 9001'
./gradlew runNode --args='--nodeId B --host 127.0.0.1 --port 9002'
./gradlew runNode --args='--nodeId C --host 127.0.0.1 --port 9003'
```

### 2 Запуск маршрутизатора (Router)

```bash
./gradlew runRouter --args='--port 8080'
```

### 3 Запуск CLI

```bash
./gradlew runCli --args='--host 127.0.0.1 --port 8080'
```

### 4 Запуск бенчмарков

Бенчмарк запускает узлы и роутер самостоятельно:

```bash
./gradlew runBenchmarks
```

Результаты сохраняются в `benchmarks/results.csv` и `benchmarks/*.png`

## Архитектура

```
CLI ──TCP/JSON──► Router ──TCP/JSON──► ShardNode A
                    │                  ShardNode B
                    │                  ShardNode C
                    │
                    ├── ClusterState (узлы, стратегия)
                    ├── ShardingStrategy (интерфейс)
                    │     ├── RangeBasedStrategy
                    │     ├── HashModNStrategy
                    │     └── ConsistentHashingStrategy
                    ├── MigrationService (перемещение ключей)
                    └── HealthCheckService (пинг каждые 5 сек)
```

### ShardNode

Хранит часть ключей в `ConcurrentHashMap<String, String>`, принимает TCP-соединения и обрабатывает команды: PUT, GET, DELETE, GET_KEYS, DUMP

### Router

Прокси-маршрутизатор, определяет нужный шард по ключу и стратегии, перенаправляет запрос на нужный узел, собирает ответ

Поддерживает три стратегии шардирования, переключаемые через CLI

### CLI

Консольное приложение для управления кластером и отправки пользовательских запросов

## Стратегии шардирования

### Range-based

Ключевое пространство разбивается на непрерывные диапазоны по лексикографическому порядку

Границы задаются вручную через `setRanges`, миграция — через `migrateData`

### Hash-mod-N

Номер шарда = `SHA-256(key) mod N`, где N — количество узлов

При изменении N почти все ключи меняют принадлежность (~(N-1)/N)

### Consistent hashing с виртуальными узлами

Хэш-кольцо на `TreeMap<Long, String>`, каждый узел размещается V раз

При добавлении/удалении узла перемещается только ~1/N данных

## Сетевой протокол

Формат: **JSON Lines** (один JSON-объект на строку, завершается `\n`)

Транспорт: **TCP-сокеты**

### Клиентские запросы (CLI → Router)

```json
{"requestId":"uuid","type":"CLIENT_PUT","key":"user:1","value":"Alice"}
{"requestId":"uuid","type":"CLIENT_GET","key":"user:1"}
{"requestId":"uuid","type":"CLIENT_DELETE","key":"user:1"}
```

### Router → ShardNode

```json
{"requestId":"uuid","type":"SHARD_PUT","key":"user:1","value":"Alice"}
{"requestId":"uuid","type":"SHARD_GET","key":"user:1"}
{"requestId":"uuid","type":"SHARD_DELETE","key":"user:1"}
{"requestId":"uuid","type":"SHARD_GET_KEYS"}
{"requestId":"uuid","type":"SHARD_DUMP"}
```

### Ответы ShardNode → Router

```json
{"requestId":"uuid","status":"OK","value":"Alice"}
{"requestId":"uuid","status":"ERROR","errorCode":"KEY_NOT_FOUND"}
```

### Управляющие (CLI → Router)

```json
{"type":"ADD_NODE","nodeId":"A","host":"localhost","port":9001}
{"type":"REMOVE_NODE","nodeId":"A"}
{"type":"SET_STRATEGY","strategy":"consistent_hashing"}
{"type":"SET_VNODES","count":150}
{"type":"SET_RANGES","boundaries":["f","n"]}
{"type":"MIGRATE_DATA"}
{"type":"CLUSTER_INFO"}
```

### Коды ошибок

- `KEY_NOT_FOUND` — ключ не найден
- `NO_AVAILABLE_NODES` — нет живых узлов
- `INVALID_CONFIG` — невалидная конфигурация
- `BAD_REQUEST` — некорректный запрос
- `NODE_UNAVAILABLE` — целевой узел недоступен

## CLI-команды

### Управление кластером

- `addNode <nodeId> <host> <port>` — добавить узел
- `removeNode <nodeId>` — удалить узел
- `listNodes` — показать состав кластера
- `setStrategy range|hash_mod_n|consistent_hashing [--force]` — переключить стратегию

### Настройка стратегий

- `setRanges <boundary1> <boundary2> ...` — задать границы для range-based
- `setVnodes <count>` — задать число виртуальных узлов

### Миграция

- `migrateData` — ручной запуск миграции для range и hash_mod_n

### Пользовательские команды

- `put <key> <value>` — записать значение
- `get <key>` — прочитать
- `delete <key>` — удалить

### Отладочные команды

- `dump --target <nodeId>` — состояние одного узла
- `clusterDump` — состояние всех узлов
- `stats` — статистика распределения ключей по узлам
- `ringInfo` — позиции узлов на кольце (только consistent_hashing)

## Структура проекта

```
src/main/kotlin/com/codehun7er/
├── common/
│   ├── ArgsParser.kt              — парсинг аргументов командной строки
│   ├── json/ObjectMapperFactory.kt — настройка Jackson
│   ├── net/
│   │   ├── MessageHandler.kt      — интерфейс обработчика сообщений
│   │   ├── MessageDispatcher.kt   — диспетчер по типу сообщения
│   │   ├── TcpServer.kt           — TCP-сервер с пулом потоков
│   │   ├── TcpRequestClient.kt    — TCP-клиент запрос-ответ
│   │   └── JsonLineConnection.kt  — чтение/запись JSON по TCP
│   └── protocol/
│       ├── Envelope.kt            — единый формат сообщения
│       ├── MessageType.kt         — типы сообщений
│       ├── StatusCode.kt          — OK / ERROR
│       ├── ErrorCode.kt           — коды ошибок
│       └── NodeEndpoint.kt        — адрес узла
├── node/
│   ├── ShardNodeMain.kt           — точка входа ShardNode
│   ├── ShardNodeApplication.kt    — сборка компонентов узла
│   ├── storage/KeyValueStore.kt   — ConcurrentHashMap-хранилище
│   └── handlers/                  — обработчики SHARD_*
├── router/
│   ├── RouterMain.kt              — точка входа Router
│   ├── RouterApplication.kt       — сборка компонентов роутера
│   ├── state/ClusterState.kt      — состояние кластера
│   ├── health/HealthCheckService.kt — пинг узлов
│   ├── migration/MigrationService.kt — перемещение ключей
│   ├── strategy/
│   │   ├── ShardingStrategy.kt    — интерфейс стратегии
│   │   ├── RangeBasedStrategy.kt
│   │   ├── HashModNStrategy.kt
│   │   ├── ConsistentHashingStrategy.kt
│   │   └── HashUtils.kt           — SHA-256 → Long
│   └── handlers/                  — обработчики CLIENT_*, ADD_NODE, и тд
├── cli/
│   ├── CliMain.kt                 — точка входа CLI
│   ├── CommandParser.kt           — парсер команд
│   ├── CommandExecutor.kt         — выполнение команд
│   └── ParsedCommand.kt           — модель команды
└── benchmark/
    ├── BenchmarkRunner.kt         — оркестрация 13+ прогонов
    ├── WorkloadGenerator.kt       — генерация нагрузки
    ├── LatencyRecorder.kt         — запись задержек
    ├── ChartGenerator.kt          — генерация графиков
    └── CsvResultWriter.kt         — запись CSV
```
