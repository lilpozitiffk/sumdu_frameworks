# Лабораторна робота 9. Автентифікація та авторизація у Spring Boot зі Spring Security

Каталог книг із лабораторної 8. Додано вхід за логіном і паролем, реєстрацію, ролі USER і ADMIN,
захист сторінок і REST API, хешування паролів BCrypt, власні сторінки входу та 403, аудит подій безпеки,
підтвердження email за посиланням з листа. Користувачі зберігаються в таблиці `users`, яку створила міграція V2 у ЛР8;
для підтвердження email додано міграцію `V4__email_verification.sql` (колонки `email`, `enabled`, `verification_token`).

## Середовище

- JDK 21 (перевірено на Temurin 21.0.13), Maven 3.9+
- Spring Boot 3.3.4, Spring Security 6.3.3, thymeleaf-extras-springsecurity6 3.1.2
- Spring Data JPA, Hibernate 6.5, Flyway 10.10, H2 2.2.224
- JUnit 5, AssertJ, MockMvc, spring-security-test, `@DataJpaTest`, GreenMail 2.1, ArchUnit 1.3.0

## Структура змін

```
core/   domain/UserCredentials          ім'я, хеш пароля, роль (для входу)
        port/PasswordHasher             порт хешування: ядро не залежить від Spring Security
        port/VerificationMailPort       порт листа підтвердження email
        port/UserRepositoryPort         + findCredentials, existsByEmail, create, activateByToken
        port/CatalogRepositoryPort      + update, delete
        service/UserService             + credentials, register (роль USER)
        service/CatalogService          + update, delete
persistence/ jpa/adapter/JpaUserRepositoryAdapter     + findCredentials, create
             jpa/adapter/JpaCatalogRepositoryAdapter  + update, delete
web/   security/SecurityConfig          правила доступу, форма входу, logout, Basic, CSRF, 401/403
       security/AppUserDetailsService   користувач для Spring Security з бази
       security/BCryptPasswordHasher    реалізація порту PasswordHasher через BCrypt
       security/SecurityAuditListener   журнал входів, виходів і відмов
       controller/AuthController        GET /login, GET/POST /register, /403
       templates/auth/login.html, auth/register.html, error/403.html
```

## Користувачі та ролі

| Користувач | Пароль | Роль |
|---|---|---|
| admin | password | ADMIN |
| olena | password | USER |
| taras | password | USER |

Паролі в базі зберігаються лише як хеш BCrypt (`$2a$10$...`, міграція `V3__demo_data.sql`).
Нові користувачі реєструються на `/register` і отримують роль USER. Обрати собі ADMIN через форму не можна.

## Правила доступу

| Адреса | Гість | USER | ADMIN |
|---|---|---|---|
| `/login`, `/register`, `/403`, стилі | так | так | так |
| `GET /books`, `/books/{id}`, `/users/**` | вхід | так | так |
| `POST /comments` (новий відгук) | вхід | так | так |
| `/books/add`, `/books/{id}/edit`, `/books/{id}/delete` | вхід | 403 | так |
| видалення відгуку на сторінці книги | вхід | 403 | так |
| `GET /api/**` | 401 | так | так |
| `POST /api/books/{id}/comments` | 401 | так | так |
| `POST /api/books`, `PUT /api/**`, `DELETE /api/**` | 401 | 403 | так |
| `/h2-console/**` | вхід | 403 | так |

Браузер без входу перенаправляється на `/login`. Запити до API (адреса `/api/**` або JSON) отримують 401 без
перенаправлення, як у Postman. Вошедшому користувачу без прав браузер показує сторінку `/403`, API — код 403.

Правила задані двічі: у `SecurityConfig` за адресами і анотацією `@PreAuthorize("hasRole('ADMIN')")` на методах
контролерів. Якщо правило з конфігурації випадково видалити, метод однаково лишиться закритим.

## Вхід, вихід, реєстрація

- `GET /login` — власна форма (`auth/login.html`) з полями `username` і `password`. `POST /login` обробляє Spring Security.
- Після входу — `/books` (або сторінка, яку користувач відкривав до входу); після невдалого входу — `/login?error`.
- Вихід — кнопка «Вийти» у шапці (`POST /logout` з CSRF-токеном) → `/login?logout`.
- Реєстрація перевіряє ім'я (3–64 символи: латиниця, цифри, `.`, `_`, `-`), пароль (не менше 6 символів),
  повтор пароля і зайняте ім'я; помилки показуються біля полів.
- Для Postman і тестів увімкнено Basic-автентифікацію: заголовок `Authorization: Basic ...` (вкладка Authorization → Basic Auth).

## Інтерфейс

- У шапці: ім'я поточного користувача (`sec:authentication="name"`) і «Вийти»; для гостя — «Увійти» і «Реєстрація».
- «Додати книгу», «Редагувати», «Видалити книгу» і кнопки видалення відгуків бачить лише ADMIN (`sec:authorize`).
- Автор нового відгуку — поточний користувач («Ви пишете як olena»). Поле «Ваше ім'я» прибрано, і поле `author`
  у JSON теж не читається: від чужого імені відгук не написати.

## CSRF

Форми з `th:action` автоматично отримують приховане поле `_csrf`. POST без токена → 403.
Без токена приймаються лише запити до `/api/**` і запити з тілом JSON: браузер не надішле JSON на чужий сайт
без дозволу CORS. Звільняти від CSRF за заголовком `Accept` не можна: його чужа сторінка може виставити сама.

## Додатково (+20%)

- Сторінка `/403` з поясненням і посиланням на каталог.
- `@PreAuthorize` (`@EnableMethodSecurity`) на методах додавання, редагування, видалення.
- Аудит у лог `security.audit`: `LOGIN ok`, `LOGIN failed`, `LOGOUT`, `ACCESS denied` з ім'ям користувача.
- Підтвердження email: після реєстрації `UserService` створює користувача з `enabled = false` і кодом UUID,
  порт `VerificationMailPort` (реалізація — `MailService` з ЛР7, шаблон `verify_email.ftl`) надсилає лист
  з посиланням `/confirm?token=...`. До підтвердження вхід веде на `/login?unconfirmed`.
  `GET /confirm?token=...` або `?code=...` вмикає користувача і стирає код (`auth/confirm-success`),
  невідомий чи використаний код — `auth/confirm-error`, статус 400.
  Без налаштованої пошти (`MAIL_USERNAME`) посилання друкується в лог: `Confirm link: http://localhost:8080/confirm?token=...`.

Сторінка `/404` для браузера буде в ЛР10, де завдання вимагає окремий HTML-обробник помилок (`@ControllerAdvice`).

## Запуск

```
mvn clean install
mvn -pl web spring-boot:run
```

або `java -jar web/target/web.war`, далі http://localhost:8080 → форма входу.

Перевірка API з консолі:

```
curl -i http://localhost:8080/api/books                       # 401
curl -i -u olena:password http://localhost:8080/api/books     # 200
curl -i -u olena:password -H "Content-Type: application/json" \
     -d '{"title":"T","author":"A","pubYear":2020}' http://localhost:8080/api/books   # 403
curl -i -u admin:password -H "Content-Type: application/json" \
     -d '{"title":"T","author":"A","pubYear":2020}' http://localhost:8080/api/books   # 201
```

## Тести

```
mvn test
```

96 тестів:

- core 23: `CatalogServiceTest` (3, редагування і видалення), `UserServiceTest` (8, реєстрація, хешування, лист і підтвердження),
  `CommentServiceTest` (7), `CoreArchitectureTest` (5)
- persistence 16: `JpaRepositoriesTest` (11, зокрема облікові дані, реєстрація, код підтвердження, зміна і видалення книги),
  `PersistenceArchitectureTest` (5)
- web 57:
  - `SecurityTest` (16): гість → `/login` і 401; вхід правильним і неправильним паролем; вихід; USER читає, але
    отримує 403 на додавання, редагування, видалення; сторінка 403; кнопки за ролями; Basic для API;
    CSRF; реєстрація і повторне ім'я; ADMIN редагує і видаляє книги
  - `EmailConfirmationTest` (4): лист у GreenMail, посилання з листа, вхід до і після підтвердження,
    повторне посилання, параметр `code`, зайнятий email
  - `SpringContextTest` (6), `ThymeleafPagesTest` (12), `MvcEndpointsTest` (6), `UserPagesTest` (5),
    `MailNotificationTest` (3), `MailFailureTest` (1), `WebArchitectureTest` (4)

## Висновки

Spring Security працює як ланцюжок фільтрів перед контролерами: спочатку визначає, хто прийшов
(форма входу, Basic, сесія), потім перевіряє правила доступу. Паролі зберігаються лише як хеш BCrypt із сіллю,
тож витік бази не розкриває їх. Ролі перевіряються на сервері (правила і `@PreAuthorize`), а `sec:authorize`
у шаблонах лише ховає недоступні кнопки. Ядро, як і раніше, не залежить від фреймворків:
хешування пароля і лист підтвердження приходять через порти `PasswordHasher` і `VerificationMailPort`,
а `UserDetailsService` живе у веб-модулі.
