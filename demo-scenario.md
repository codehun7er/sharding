# Демонстрационные сценарии

```bash
# Терминалы 1-3: узлы
./gradlew runNode --args='--nodeId A --host 127.0.0.1 --port 9001'
./gradlew runNode --args='--nodeId B --host 127.0.0.1 --port 9002'
./gradlew runNode --args='--nodeId C --host 127.0.0.1 --port 9003'

# Терминал 4: роутер
./gradlew runRouter --args='--port 8080'

# Терминал 5: CLI
./gradlew runCli --args='--host 127.0.0.1 --port 8080'
```

В CLI регистрируем узлы:

```
addNode A 127.0.0.1 9001
addNode B 127.0.0.1 9002
addNode C 127.0.0.1 9003
```

---

## Сценарий 1 — Range-based: неравномерность при плохих границах

### Шаг 1: Установить стратегию range и задать плохие границы

```
setStrategy range
setRanges m z
```

### Шаг 2: Загрузить 100 ключей

```
loadKeys 100 user
```

### Шаг 3: Показать неравномерность

```
stats
```

### Шаг 4: Задать лучшие границы и мигрировать

```
setRanges user:00034 user:00067
migrateData
```

### Шаг 5: Проверить улучшение

```
stats
```

---

## Сценарий 2 — Hash-mod-N: катастрофическая ребалансировка

### Шаг 1: Установить стратегию hash_mod_n и загрузить данные

```
setStrategy hash_mod_n --force
loadKeys 1000
```

### Шаг 2: Проверить равномерность

```
stats
```

### Шаг 3: Добавить 4-й узел

Запустить 4-й узел в новом терминале:

```bash
./gradlew runNode --args='--nodeId D --host 127.0.0.1 --port 9004'
```

В CLI:

```
addNode D 127.0.0.1 9004
migrateData
```

### Шаг 4: Проверить корректность

```
get key:00001
get key:00500
get key:01000
stats
```

---

## Сценарий 3 — Consistent hashing: минимальная миграция

### Шаг 1: Установить стратегию consistent_hashing с V=150

```
setStrategy consistent_hashing --force
setVnodes 150
```

### Шаг 2: Загрузить 1000 ключей

```
loadKeys 1000
```

### Шаг 3: Проверить распределение

```
stats
```

### Шаг 4: Добавить 4-й узел

Запустить 4-й узел:

```bash
./gradlew runNode --args='--nodeId D --host 127.0.0.1 --port 9004'
```

В CLI:

```
addNode D 127.0.0.1 9004
```

### Шаг 5: Проверить корректность

```
get key:00001
get key:00500
get key:01000
stats
```

---

## Сценарий 4 — Влияние числа виртуальных узлов на равномерность

Для этого сценария нужно 5 узлов — запустить ещё 2:

```bash
./gradlew runNode --args='--nodeId D --host 127.0.0.1 --port 9004'
./gradlew runNode --args='--nodeId E --host 127.0.0.1 --port 9005'
```

В CLI:

```
addNode D 127.0.0.1 9004
addNode E 127.0.0.1 9005
```

### Шаг 1: V=1

```
setStrategy consistent_hashing --force
setVnodes 1
loadKeys 10000
stats
```

### Шаг 2: V=5

```
setStrategy consistent_hashing --force
setVnodes 5
loadKeys 10000
stats
```

### Шаг 3: V=150

```
setStrategy consistent_hashing --force
setVnodes 150
loadKeys 10000
stats
```

---

## Сценарий 5 — Отказоустойчивость: падение узла

### Шаг 1: Подготовка

```
setStrategy consistent_hashing --force
setVnodes 150
loadKeys 1000
```

### Шаг 2: Остановить один узел

Завершить процесс узла C (Ctrl+C в его терминале)

Подождать ~5 секунд (health-check период)

### Шаг 3: Проверить что ключи узла C недоступны

```
get key:00001
get key:00050
get key:00100
```

### Шаг 4: Поднять узел обратно

Запустить узел C заново:

```bash
./gradlew runNode --args='--nodeId C --host 127.0.0.1 --port 9003'
```

Подождать ~5 секунд

### Шаг 5: Проверить восстановление

```
get key:00001
get key:00050
```
