# FleetFlow

FleetFlow — учебная микросервисная платформа управления заказами и доставкой. `order-service` предназначен для заказов, `payment-service` — для платежей. Каждый сервис собирается в собственный исполняемый JAR, запускается отдельным процессом и использует свою базу PostgreSQL.

## Стек

| Компонент | Версия |
| --- | --- |
| Java | 21 LTS |
| Gradle Wrapper | 9.9.3 |
| Spring Boot, Web MVC, JPA, Validation, Actuator | 4.2.0 |
| PostgreSQL / JDBC | 18.6 / 42.7.14 |
| Kafka KRaft / Kafbat UI | 4.4.0 / 1.5.1 |
| Redis | 8.10.3 |
| Flyway | 12.11.0 |
| Lombok / MapStruct | 1.18.48 / 1.6.3 |
| SpringDoc OpenAPI | 3.2.1 |
| JUnit / Mockito / Testcontainers | 5.14.5 / 5.24.0 / 2.0.5 |

## Запуск

Нужны JDK 21, Docker с Compose и IntelliJ IDEA для запуска из IDE.

```bash
cp .env.example .env
docker compose up -d --wait
docker compose ps
```

Команды запускаются из корня проекта. `.env` можно опустить, когда подходят локальные значения по умолчанию. Если меняете файл, используйте строки `КЛЮЧ=значение` без кавычек, чтобы Docker Compose и Spring Boot прочитали их одинаково. Для подключения к своей инфраструктуре задайте переменные в окружении запуска, например `ORDER_DB_HOST`, `PAYMENT_DB_HOST`, `KAFKA_BOOTSTRAP_SERVERS` или `REDIS_HOST`.

Откройте корневую папку в IntelliJ IDEA как Gradle-проект. В настройках Gradle выберите Wrapper и Gradle JVM 21. Запустите `OrderServiceApplication` и `PaymentServiceApplication` как отдельные конфигурации с JDK 21 и рабочей папкой `$PROJECT_DIR$`.

Из терминала запустите любой модуль своей командой. Для одновременного запуска откройте два терминала.

```bash
./gradlew :order-service:bootRun
./gradlew :payment-service:bootRun
```

| Сервис | Actuator | Swagger UI |
| --- | --- | --- |
| Order Service | [Health](http://127.0.0.1:8081/actuator/health) | [Swagger UI](http://127.0.0.1:8081/swagger-ui.html) |
| Payment Service | [Health](http://127.0.0.1:8082/actuator/health) | [Swagger UI](http://127.0.0.1:8082/swagger-ui.html) |

OpenAPI JSON доступен по `/v3/api-docs` на порту каждого приложения. Список операций пуст до появления контроллеров.

| Инфраструктура | Адрес с хоста |
| --- | --- |
| PostgreSQL для заказов | `127.0.0.1:5433` |
| PostgreSQL для платежей | `127.0.0.1:5434` |
| Kafka | `127.0.0.1:9092` |
| Kafka UI | [127.0.0.1:8090](http://127.0.0.1:8090) |
| Redis | `127.0.0.1:6379` |

Kafka UI подключается к внутреннему адресу брокера `kafka:29092`. Compose публикует порты только на loopback. `docker compose down` останавливает инфраструктуру и сохраняет именованные тома. PostgreSQL применяет настройки базы и пользователя при первом запуске с пустым томом.

## Сборка и тесты

```bash
./gradlew build
./gradlew :order-service:bootJar
./gradlew :payment-service:bootJar
```

Тесты запускают временный PostgreSQL для каждого приложения и Redis для Order Service через Testcontainers. Для `build` нужен работающий Docker. Стек Compose для тестов не требуется. Тесты на JUnit 5 запускают приложения напрямую через `SpringApplication`, поскольку `SpringExtension` в Spring Framework 7.1 требует JUnit 6. На Windows используйте `gradlew.bat`. GitHub Actions выполняет `build` при push и открытии или обновлении PR.

## Структура

```text
fleetflow/
├── order-service/               # заказы, PostgreSQL и Redis
├── payment-service/             # платежи и отдельный PostgreSQL
├── docker-compose.yml            # локальная инфраструктура
├── .env.example                  # параметры локального запуска
├── .github/workflows/build.yml   # сборка и тесты
├── docs/architecture/
├── docs/adr/
└── infrastructure/
```

Одноимённые пакеты `controller`, `service`, `repository`, `entity`, `dto/request`, `dto/response`, `mapper`, `config`, `exception`, `event`, `producer`, `consumer` и `enums` подготовлены в `src/main/java` и `src/test/java` обоих модулей. Flyway читает миграции из `src/main/resources/db/migration` соответствующего сервиса, а Hibernate проверяет схему при запуске.
