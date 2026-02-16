# Лабораторные работы по мультиагентным системам (JADE)

## Требования

- Java JDK 11 или выше
- Gradle (будет автоматически загружен через wrapper)

## Установка Java (Ubuntu/Debian)

```bash
sudo apt-get update
sudo apt-get install -y default-jdk
```

## Структура проекта

```
jade/
├── src/
│   ├── A/
│   │   └── AMain.java          # Агент A (Ping-Pong)
│   ├── B/
│   │   └── BClass.java         # Агент B (Ping-Pong)
│   └── bookTrading/
│       ├── BookBuyerAgent.java  # Агент-покупатель
│       ├── BookSellerAgent.java # Агент-продавец
│       └── BookSellerGui.java   # GUI для продавца
├── build.gradle                 # Конфигурация сборки
└── README.md
```

## Сборка проекта

```bash
cd /home/daskis/jade
./gradlew build
```

## Запуск лабораторных работ

### ЛР №1 (часть 1) - Ping-Pong агенты

Запуск агентов A и B:

```bash
./gradlew runPingPong
```

Или вручную:
```bash
./gradlew build
java -cp build/classes/java/main:build/libs/* jade.Boot -gui -agents "agentA:A.AMain;agentB:B.BClass"
```

### ЛР №1 (часть 2) - Изучение платформы JADE

Запуск только GUI платформы:
```bash
./gradlew runJadeGui
```

В GUI можно:
1. Создавать новых агентов (правый клик на контейнере)
2. Запускать Dummy Agent для отправки сообщений
3. Запускать Sniffer Agent для наблюдения за сообщениями
4. Изучать структуру платформы

### ЛР №2 - Торговля книгами

Запуск приложения BookTrading:

```bash
./gradlew runBookTrading
```

Или вручную:
```bash
java -cp build/classes/java/main:build/libs/* jade.Boot -gui \
  -agents "seller1:bookTrading.BookSellerAgent;seller2:bookTrading.BookSellerAgent;buyer:bookTrading.BookBuyerAgent(Java_Programming)"
```

#### Порядок работы:

1. Запустите приложение
2. В появившихся окнах продавцов добавьте книги:
   - Название: `Java_Programming` (без пробелов!)
   - Цена: например, `100`
3. Агент-покупатель автоматически найдет продавцов и попытается купить книгу
4. Используйте Sniffer Agent в GUI JADE для наблюдения за обменом сообщениями

## Создание дополнительных агентов через GUI

1. Откройте Remote Management Agent (главное окно JADE)
2. Правый клик на `Main-Container`
3. Выберите `Start New Agent`
4. Укажите:
   - Agent Name: имя агента
   - Class Name: класс (например, `bookTrading.BookBuyerAgent`)
   - Arguments: аргументы (например, название книги)

## Типы поведений агентов JADE

1. **OneShotBehaviour** - выполняется один раз
2. **CyclicBehaviour** - выполняется циклически
3. **TickerBehaviour** - выполняется периодически через интервал
4. **WakerBehaviour** - выполняется один раз после задержки

## Типы ACL сообщений

- `CFP` (Call For Proposal) - запрос предложения
- `PROPOSE` - предложение
- `ACCEPT_PROPOSAL` - принятие предложения
- `REJECT_PROPOSAL` - отклонение предложения
- `INFORM` - информирование
- `REQUEST` - запрос
- `REFUSE` - отказ

## Утилиты JADE

- **Sniffer Agent** - просмотр обмена сообщениями
- **Introspector Agent** - просмотр состояния агента
- **Dummy Agent** - ручная отправка сообщений
- **DF GUI** - управление "желтыми страницами"

## Автор методических указаний

к.т.н. доцент Приходько Т.А.
Кубанский государственный университет, 2023
