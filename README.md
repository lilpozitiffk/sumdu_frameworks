# Комплексна лабораторна робота. Розгортання багатомодульного Spring Boot-застосунку на Render

Каталог книг із лабораторних 5–10, підготовлений до роботи в хмарі: база PostgreSQL, налаштування зі змінних
середовища, Docker-образ, автоматична збірка й тести в GitHub Actions, моніторинг через Spring Boot Actuator,
листи через HTTP API Resend. Цільовий рівень оцінювання: 30 балів (ЛР9–10 + Actuator).

## Середовище

- JDK 21 (перевірено на Temurin 21.0.13), Maven 3.9+, Docker
- Spring Boot 3.5.16 (Spring MVC, Thymeleaf, FreeMarker, Security, Data JPA, AOP, Actuator)
- PostgreSQL 16+ (локально та на Render), Flyway 11 з модулем `flyway-database-postgresql`
- Тести: JUnit 5, Mockito, MockMvc, spring-security-test, ArchUnit, H2 в пам'яті

## Структура модулів

```
mpf-labs-parent (pom.xml, packaging pom)
├── core          домен, порти, сервіси; без Spring і без бази
├── persistence   JPA-сутності, репозиторії Spring Data, адаптери портів, міграції Flyway (db/migration)
└── web           Spring Boot: контролери, шаблони, безпека, листи, Actuator; збирається у web/target/web.jar
Dockerfile        двоетапна збірка образу
.github/workflows/ci.yml   GitHub Actions
```

Залежності модулів: `web → persistence → core`, `web → core`. Команда `mvn -pl web -am package` збирає `web`
і все, від чого він залежить (`-am`, also make).

## Що змінено порівняно з лабораторною 10

| Файл | Зміна |
|---|---|
| `pom.xml` | Spring Boot 3.3.4 → 3.5.16 (гілка 3.3 більше не отримує виправлень безпеки) |
| `persistence/pom.xml` | драйвер `postgresql` (runtime), `flyway-database-postgresql`; H2 лише для тестів |
| `web/pom.xml` | `jar` замість `war`; `spring-boot-starter-actuator`; ціль `build-info`; прибрано `spring-boot-starter-mail` і GreenMail |
| `application.properties` | база, порт, адреса сайту, пошта й пароль адміністратора зі змінних середовища; `ddl-auto=validate`; без SQL у лозі; Actuator |
| `V3__demo_data.sql` | `dateadd(...)` (лише H2) → `current_timestamp - interval '2' day` (стандартний SQL) |
| `CommentRepository` | фільтри пошуку відгуків без `:param is null` — PostgreSQL не визначав тип параметра |
| `MailService` | листи через HTTP API Resend замість SMTP |
| `SecurityConfig` | `/actuator/health` і `/actuator/info` відкриті, решта Actuator лише ADMIN; прибрано H2 Console |
| `AdminPasswordInitializer` | пароль `admin` зі змінної `APP_ADMIN_PASSWORD` |
| `StartupReport` | у лозі адреса з `APP_BASE_URL`, а не `localhost` |
| `Dockerfile`, `.dockerignore`, `.github/workflows/ci.yml` | нові |

## Конфігурація (змінні середовища)

| Змінна | Властивість | За замовчуванням (локально) | На Render |
|---|---|---|---|
| `PORT` | `server.port` | `8080` | задає сам Render |
| `SPRING_DATASOURCE_URL` | `spring.datasource.url` | `jdbc:postgresql://localhost:5432/mpf_labs` | Internal URL у форматі JDBC |
| `SPRING_DATASOURCE_USERNAME` | `spring.datasource.username` | `mpf_user` | користувач бази Render |
| `SPRING_DATASOURCE_PASSWORD` | `spring.datasource.password` | `mpf_pass` | пароль бази Render |
| `APP_BASE_URL` | `app.base-url` | `http://localhost:8080` | `https://<сервіс>.onrender.com` |
| `APP_ADMIN_PASSWORD` | `app.admin.password` | порожньо (пароль з V3) | новий пароль адміністратора |
| `RESEND_API_KEY` | `mail.resend.api-key` | порожньо (листи не надсилаються) | ключ Resend |
| `MAIL_FROM` | `mail.resend.from` | `Book App <onboarding@resend.dev>` | можна не задавати |
| `APP_MAIL_ADMIN` | `app.mail.admin` | порожньо | пошта для листа про нову книгу |
| `JAVA_OPTS` | параметри JVM | `-XX:MaxRAMPercentage=75 -XX:+UseSerialGC` | можна не задавати |

Запис `${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/mpf_labs}` означає: значення змінної середовища,
а якщо її немає, то значення після двокрапки. Паролів і ключів у репозиторії немає.

Render видає адресу бази у вигляді `postgresql://user:password@host/database`. Для Spring її треба переписати:
`SPRING_DATASOURCE_URL=jdbc:postgresql://host:5432/database`, а користувача й пароль задати окремими змінними.

## Локальний запуск

Одноразово створити базу (PostgreSQL на порту 5432):

```
psql -U postgres -c "create role mpf_user login password 'mpf_pass'" -c "create database mpf_labs owner mpf_user"
```

Збірка і запуск:

```
mvn clean package -pl web -am
java -jar web/target/web.jar
```

Відкрити http://localhost:8080. Користувачі з міграції V3: `admin`, `olena`, `taras`, пароль `password`.
Під час першого запуску Flyway застосовує V1–V4, Hibernate перевіряє (`validate`), що сутності відповідають таблицям.

## Docker

```
docker build -t mpf-labs-web .
docker run -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/mpf_labs \
  -e SPRING_DATASOURCE_USERNAME=mpf_user -e SPRING_DATASOURCE_PASSWORD=mpf_pass \
  mpf-labs-web
```

`host.docker.internal` — адреса комп'ютера з контейнера в Docker Desktop: `localhost` усередині контейнера
означав би сам контейнер.

Образ двоетапний: у першому етапі `maven:3.9-eclipse-temurin-21` виконує `mvn -B -pl web -am package -DskipTests`,
у другому `eclipse-temurin:21-jre` отримує лише `web.jar`. Застосунок працює від користувача `app`, не від root.

## Render

1. PostgreSQL (Free), назва бази `mpf_labs`. Застосунок використовує Internal Database URL.
2. Web Service: репозиторій GitHub, гілка `deploy`, Language `Docker`, Dockerfile Path `./Dockerfile`,
   Health Check Path `/actuator/health`, змінні з таблиці вище.
3. У лозі запуску: `Successfully applied 4 migrations`, `Started AppInit`, без помилок Hibernate.

## GitHub Actions

`.github/workflows/ci.yml`:

- `build` — на кожен push у `main` і `predeploy` та на Pull Request у `main`: JDK 21, `mvn -B clean verify`
  (усі тести всіх модулів і збірка `web.jar`), jar зберігається як артефакт запуску;
- `promote` — лише після успішного `build` на гілці `predeploy`: гілка `deploy` переводиться на той самий коміт.
  Render стежить за `deploy`, тож на сервер потрапляє лише код, що пройшов тести.

Тести використовують H2 в пам'яті (`web/src/test/resources/config/application.properties`), тому PostgreSQL у CI не потрібна.

## Actuator

| Адреса | Доступ | Відповідь |
|---|---|---|
| `/actuator/health` | усі | `{"status":"UP"}`, деталі приховано (`show-details=never`) |
| `/actuator/info` | усі | назва застосунку, версія й час збірки, версія Java |
| `/actuator/metrics` | ADMIN | список метрик: `http.server.requests`, `hikaricp.connections`, `jvm.memory.used`, `process.uptime`… |
| інші (`env`, `beans`…) | — | не відкриті (404) |

Гість отримує 401 на `/actuator/metrics`, USER — 403.

## Тести

```
mvn test
```

135 тестів (126 з лабораторної 10 і 9 нових):

- core 35: `UserServiceTest` + зміна пароля
- persistence 16
- web 84: `ActuatorTest` (6), `AdminPasswordTest` (2); `EmailConfirmationTest`, `MailNotificationTest`, `MailFailureTest`
  переписано на `FakeResend` — HTTP-сервер у тесті, що приймає запити замість API Resend

Крім тестів, застосунок перевірено на справжній PostgreSQL 16 і в Docker-контейнері з обмеженням пам'яті 512 МБ.

## Висновки

Застосунок, що працює в хмарі, відрізняється від локального насамперед конфігурацією: адреса бази, порт, паролі й ключі
приходять зі змінних середовища, тож один і той самий образ запускається і на ноутбуці, і на Render.
Flyway створює однакову схему на будь-якій порожній базі, а `ddl-auto=validate` зупиняє запуск, якщо код і схема розійшлися.
Запуск на справжній PostgreSQL виявив дві помилки, яких H2 у тестах не помічав, тому перевірка на цільовій СУБД перед деплоєм обов'язкова.
