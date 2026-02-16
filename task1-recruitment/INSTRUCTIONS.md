# Инструкция по запуску — Задача №1: Кадры предприятия

## Предварительные требования

- Java JDK 11+ (рекомендуется OpenJDK 17)
- Gradle (включён как wrapper)

## Быстрый запуск

```bash
# Перейти в директорию проекта
cd task1-recruitment

# Установить JAVA_HOME (если Java установлена вручную)
export JAVA_HOME=~/.local/jdk/jdk-17.0.18+8
export PATH=$JAVA_HOME/bin:$PATH

# Собрать проект
./gradlew build

# Запустить систему подбора кадров
./gradlew runRecruitment
```

## Что происходит при запуске

1. Запускается платформа JADE с GUI
2. Создаются 5 агентов-должностей с требованиями из таблицы
3. Создаются 6 агентов-претендентов с характеристиками из таблицы
4. Создаётся агент HR-менеджер для мониторинга

### Процесс подбора

1. HR-менеджер выводит исходные данные задачи
2. Через 3 секунды претенденты начинают поиск вакансий
3. Каждый претендент отправляет CFP всем должностям
4. Должности проверяют соответствие и отвечают PROPOSE или REFUSE
5. Претенденты выбирают лучшее предложение (максимальный оклад)
6. Процесс повторяется каждые 5 секунд для ненайденных претендентов

### Пример вывода в консоли

```
==============================================
HR-менеджер [hr] запущен.
Начинаю мониторинг процесса подбора кадров...
==============================================

Должность 1 [position1] готова. Требования: рейтинг>=850, возраст<=35, оклад=10000
Претендент 1 [applicant1] готов. Характеристики: рейтинг=800, возраст=33
...
applicant3: получено предложение от position3 — оклад 15000
***********************************************
applicant3: НАЗНАЧЕН на position3 с окладом 15000!
***********************************************
```

## Наблюдение через JADE GUI

1. Откройте Sniffer Agent: `Tools` → `Start Sniffer`
2. Добавьте всех агентов для наблюдения
3. Наблюдайте диаграмму обмена CFP/PROPOSE/ACCEPT_PROPOSAL/INFORM

## Справочник команд

| Команда | Описание |
|---------|----------|
| `./gradlew build` | Компиляция проекта |
| `./gradlew runRecruitment` | Запуск системы подбора кадров |
| `./gradlew runJadeGui` | Запуск только GUI JADE |
| `./gradlew clean` | Очистка сборки |

## Ручной запуск

```bash
./gradlew build
java -cp "build/classes/java/main:lib/jade.jar" jade.Boot -gui \
  -agents "position1:recruitment.PositionAgent(1,850,35,10000);position2:recruitment.PositionAgent(2,900,40,12000);position3:recruitment.PositionAgent(3,1000,40,15000);position4:recruitment.PositionAgent(4,700,45,7500);position5:recruitment.PositionAgent(5,770,50,8000);applicant1:recruitment.ApplicantAgent(1,800,33);applicant2:recruitment.ApplicantAgent(2,720,42);applicant3:recruitment.ApplicantAgent(3,1100,38);applicant4:recruitment.ApplicantAgent(4,850,46);applicant5:recruitment.ApplicantAgent(5,920,35);applicant6:recruitment.ApplicantAgent(6,800,44);hr:recruitment.HRManagerAgent"
```

## Завершение

Закройте окно GUI JADE или нажмите `Ctrl+C` в терминале.
