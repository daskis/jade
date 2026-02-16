# Инструкция по запуску лабораторных работ JADE

## Предварительные требования

- Java JDK 11+ (установлена: OpenJDK 21)
- Gradle (включен в проект как wrapper)

## Структура проекта

```
/home/daskis/jade/
├── src/
│   ├── A/
│   │   └── AMain.java           # Агент A (Ping)
│   ├── B/
│   │   └── BClass.java          # Агент B (Pong)
│   └── bookTrading/
│       ├── BookBuyerAgent.java  # Агент-покупатель
│       ├── BookSellerAgent.java # Агент-продавец
│       └── BookSellerGui.java   # GUI продавца
├── lib/
│   └── jade.jar                 # Библиотека JADE 4.6.0
├── build.gradle                 # Конфигурация сборки
├── gradlew                      # Gradle wrapper
└── README.md
```

---

## Лабораторная работа №1 (часть 1): Ping-Pong агенты

### Описание
Два агента обмениваются сообщениями:
- **Агент A** отправляет "Ping" всем агентам на платформе
- **Агент B** отвечает "Pong" на полученные сообщения

### Запуск

```bash
cd /home/daskis/jade
./gradlew runPingPong
```

### Ожидаемый результат

```
Привет! Агент agentA@... готов.
Привет! Агент agentB@... готов.
agentA отправил 'Ping' агенту agentB
 – agentB received: Ping
agentB отправил 'Pong' агенту agentA
 – agentA received: Pong
```

### Что проверить
1. Откроется GUI платформы JADE (Remote Management Agent)
2. В консоли появятся сообщения об обмене Ping-Pong
3. В GUI видны агенты: ams, df, rma, agentA, agentB

### Завершение
Закройте окно GUI JADE или нажмите `Ctrl+C` в терминале.

---

## Лабораторная работа №1 (часть 2): Изучение платформы JADE

### Описание
Запуск только GUI платформы для изучения её структуры и инструментов.

### Запуск

```bash
cd /home/daskis/jade
./gradlew runJadeGui
```

### Что изучить в GUI

1. **Структура платформы:**
   - Разверните `Agent Platforms` → `<имя платформы>` → `Main-Container`
   - Увидите системных агентов: `ams`, `df`, `rma`

2. **Создание агента вручную:**
   - Правый клик на `Main-Container` → `Start New Agent`
   - Agent Name: `testAgent`
   - Class Name: `A.AMain` или `B.BClass`
   - Нажмите `OK`

3. **Инструменты JADE:**
   - **Sniffer Agent**: Tools → Start Sniffer (просмотр сообщений)
   - **Dummy Agent**: Tools → Start DummyAgent (отправка сообщений вручную)
   - **Introspector**: Tools → Start Introspector (состояние агента)
   - **DF GUI**: Двойной клик на агенте `df` (желтые страницы)

4. **Отправка сообщения через Dummy Agent:**
   - Запустите Dummy Agent
   - Нажмите кнопку создания сообщения (конверт)
   - Укажите получателя (например, `agentB`)
   - Введите содержимое: `ping`
   - Нажмите `Send`

---

## Лабораторная работа №2: Торговля книгами (BookTrading)

### Описание
Мультиагентная система купли-продажи книг:
- **BookSellerAgent** — агенты-продавцы с GUI для добавления книг
- **BookBuyerAgent** — агент-покупатель, ищущий конкретную книгу

### Запуск

```bash
cd /home/daskis/jade
./gradlew runBookTrading
```

### Пошаговая инструкция

#### Шаг 1: После запуска откроются окна
- GUI платформы JADE
- 2 окна продавцов: `seller1` и `seller2`

#### Шаг 2: Добавьте книги в каталоги продавцов

**В окне seller1:**
- Название книги: `Java_Programming`
- Цена: `100`
- Нажмите `Добавить в каталог`

**В окне seller2:**
- Название книги: `Java_Programming`
- Цена: `150`
- Нажмите `Добавить в каталог`

> **ВАЖНО:** Название книги должно быть `Java_Programming` (без пробелов), так как покупатель ищет именно эту книгу.

#### Шаг 3: Наблюдайте за процессом

В консоли через ~60 секунд появится:

```
buyer: ищу продавцов книги 'Java_Programming'...
buyer: найдено 2 продавцов.
seller1: предлагаю книгу 'Java_Programming' за 100
seller2: предлагаю книгу 'Java_Programming' за 150
buyer: отправлен заказ агенту seller1 на книгу 'Java_Programming'
seller1: книга 'Java_Programming' продана агенту buyer за 100
===========================================
buyer: книга 'Java_Programming' успешно куплена!
Цена: 100
Продавец: seller1
===========================================
```

#### Шаг 4: Просмотр обмена сообщениями (Sniffer)

1. В GUI JADE: `Tools` → `Start Sniffer`
2. В окне Sniffer добавьте агентов для наблюдения:
   - Нажмите `Add Agent` и выберите `buyer`, `seller1`, `seller2`
3. Добавьте новую книгу в каталог продавца
4. Наблюдайте диаграмму последовательности сообщений

### Типы сообщений в BookTrading

| Сообщение | Направление | Описание |
|-----------|-------------|----------|
| CFP | Buyer → Sellers | Запрос цены на книгу |
| PROPOSE | Seller → Buyer | Предложение с ценой |
| REFUSE | Seller → Buyer | Книги нет в каталоге |
| ACCEPT_PROPOSAL | Buyer → Seller | Заказ на покупку |
| INFORM | Seller → Buyer | Подтверждение продажи |
| FAILURE | Seller → Buyer | Книга уже продана |

---

## Альтернативный запуск (без Gradle tasks)

### Компиляция
```bash
cd /home/daskis/jade
./gradlew build
```

### Запуск вручную

**Ping-Pong:**
```bash
java -cp "build/classes/java/main:lib/jade.jar" jade.Boot -gui \
  -agents "agentA:A.AMain;agentB:B.BClass"
```

**BookTrading:**
```bash
java -cp "build/classes/java/main:lib/jade.jar" jade.Boot -gui \
  -agents "seller1:bookTrading.BookSellerAgent;seller2:bookTrading.BookSellerAgent;buyer:bookTrading.BookBuyerAgent(Java_Programming)"
```

**Только GUI:**
```bash
java -cp "build/classes/java/main:lib/jade.jar" jade.Boot -gui
```

### Создание агентов с другими параметрами

**Покупатель другой книги:**
```bash
java -cp "build/classes/java/main:lib/jade.jar" jade.Boot -gui \
  -agents "buyer:bookTrading.BookBuyerAgent(Python_Basics)"
```

**Несколько покупателей:**
```bash
java -cp "build/classes/java/main:lib/jade.jar" jade.Boot -gui \
  -agents "seller:bookTrading.BookSellerAgent;buyer1:bookTrading.BookBuyerAgent(Book1);buyer2:bookTrading.BookBuyerAgent(Book2)"
```

---

## Быстрый справочник команд

| Команда | Описание |
|---------|----------|
| `./gradlew build` | Компиляция проекта |
| `./gradlew runPingPong` | Запуск ЛР №1.1 |
| `./gradlew runJadeGui` | Запуск GUI JADE |
| `./gradlew runBookTrading` | Запуск ЛР №2 |
| `./gradlew clean` | Очистка сборки |

---

## Решение проблем

### GUI не открывается
Убедитесь, что запущен графический сервер X11.

### Ошибка "Address already in use"
```bash
pkill -f jade.Boot
```
Затем запустите снова.

### Покупатель не находит продавцов
- Убедитесь, что окна продавцов открыты (не закрывайте их!)
- Продавцы регистрируются в DF при запуске

### Книга не покупается
- Название книги должно точно совпадать (регистр важен)
- Покупатель ищет книгу каждые 60 секунд
