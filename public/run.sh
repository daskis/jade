#!/bin/bash

# Скрипт для запуска лабораторных работ JADE
# Использование: ./run.sh [pingpong|book|gui]

JADE_DIR="/home/daskis/jade"
cd "$JADE_DIR"

# Проверка Java
if ! command -v java &> /dev/null; then
    echo "ОШИБКА: Java не установлена!"
    echo "Установите Java: sudo apt-get install default-jdk"
    exit 1
fi

# Проверка наличия Gradle
if [ -f "./gradlew" ]; then
    GRADLE="./gradlew"
elif command -v gradle &> /dev/null; then
    GRADLE="gradle"
else
    echo "Gradle не найден. Скачиваю Gradle Wrapper..."
    mkdir -p gradle/wrapper
    wget -q "https://services.gradle.org/distributions/gradle-8.5-bin.zip" -O /tmp/gradle.zip
    unzip -q /tmp/gradle.zip -d /tmp
    /tmp/gradle-8.5/bin/gradle wrapper --gradle-version 8.5
    GRADLE="./gradlew"
fi

case "$1" in
    "pingpong"|"ping"|"1")
        echo "Запуск ЛР №1.1 - Ping-Pong агенты..."
        $GRADLE runPingPong
        ;;
    "book"|"trading"|"2")
        echo "Запуск ЛР №2 - Торговля книгами..."
        $GRADLE runBookTrading
        ;;
    "gui"|"jade")
        echo "Запуск GUI платформы JADE..."
        $GRADLE runJadeGui
        ;;
    "build"|"compile")
        echo "Компиляция проекта..."
        $GRADLE build
        ;;
    *)
        echo "Лабораторные работы по JADE"
        echo ""
        echo "Использование: ./run.sh [команда]"
        echo ""
        echo "Команды:"
        echo "  pingpong, ping, 1  - Запуск ЛР №1.1 (Ping-Pong агенты)"
        echo "  book, trading, 2   - Запуск ЛР №2 (Торговля книгами)"
        echo "  gui, jade          - Запуск только GUI платформы JADE"
        echo "  build, compile     - Компиляция проекта"
        echo ""
        echo "Примеры:"
        echo "  ./run.sh pingpong"
        echo "  ./run.sh book"
        echo "  ./run.sh gui"
        ;;
esac
