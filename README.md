# Лабораторна робота 10. Обробка винятків, AOP і тестування у Spring Boot

Каталог книг із лабораторної 9. Додано власні винятки ядра для видалення відгуку, глобальний обробник винятків
для REST, окремий обробник для HTML-сторінок, логування і вимірювання часу сервісів через AOP,
модульні тести ядра на Mockito та інтеграційний тест веб-шару з MockMvc.
Реєстрація з підтвердженням пошти (`/confirm`, міграція V4) прийшла з лабораторної 9 без змін.

## Середовище

- JDK 21 (перевірено на Temurin 21.0.13), Maven 3.9+
- Spring Boot 3.3.4, Spring AOP (AspectJ 1.9.22), Spring Security 6.3.3, Thymeleaf
- Spring Data JPA, Flyway, H2
- JUnit 5, Mockito 5.11, AssertJ, MockMvc, spring-security-test, ArchUnit 1.3.0

## Структура змін

```
core/   exceptions/InvalidCommentDeleteException   некоректні id або немає createdAt -> 400
        exceptions/CommentTooOldException          відгук старший за 24 години -> 400
        exceptions/BookNotFoundException           книги немає -> 404
        exceptions/InvalidCommentTextException     заборонене слово у відгуку -> 400 (+20%)
        service/CommentService                     + delete(bookId, commentId, createdAt), checkWords(text)
web/    error/GlobalApiExceptionHandler            нові винятки ядра -> {"error": "..."}
        error/HtmlExceptionHandler                 сторінки 404 і помилки для браузера (+20%)
        error/ApiExceptionHandler                  невідома адреса: браузеру сторінка 404, API -> JSON (+20%)
        aop/CommentServiceLoggingAspect            лог виклику CommentService.delete
        aop/ServiceTimingAspect                    час усіх методів core.service (+20%)
        controller/CommentsController              POST /comments/delete
        templates/error/404.html, error/error.html
```

## Винятки ядра

Усі нові винятки лежать у пакеті `sumdu.edu.ua.core.exceptions` і успадковують `RuntimeException`:
їх не треба оголошувати в `throws`, вони вільно проходять крізь сервіс, аспект і контролер до обробника.
Ядро не знає про HTTP: воно лише називає причину помилки, а код відповіді обирає веб-шар.

`CommentService.delete(long bookId, long commentId, Instant createdAt)` перевіряє дані в такому порядку:

1. `bookId <= 0` або `commentId <= 0` → запис у лог `Invalid delete request: bookId=..., commentId=...`
   і `InvalidCommentDeleteException("Некоректний ідентифікатор книги або коментаря")`;
2. `createdAt == null` → `InvalidCommentDeleteException("Не вказано час створення коментаря")`;
3. від `createdAt` минуло понад 24 години → `CommentTooOldException("Коментар створено більше ніж 24 години тому і не може бути видалений")`;
4. відгук шукається в базі: якщо книги немає → `BookNotFoundException`;
5. правило 24 годин перевіряється ще раз за часом із бази, бо `createdAt` надсилає клієнт і його можна підробити;
6. лише після цього `repo.delete(bookId, commentId)`.

Ядро не залежить від Spring і SLF4J (це перевіряє ArchUnit), тому для логування в `CommentService`
використано `System.Logger` із самої Java. Spring Boot переспрямовує його в загальний лог застосунку.

Правило 24 годин тепер одне для всіх шляхів: і `DELETE /api/books/{id}/comments/{cid}`, і форма на сторінці
книги відповідають 400 (у ЛР5–ЛР9 тут був 409).

## Обробники винятків

| Виняток | Код | Тіло |
|---|---|---|
| `InvalidCommentDeleteException` | 400 | `{"error": "Некоректний ідентифікатор книги або коментаря"}` |
| `CommentTooOldException` | 400 | `{"error": "Коментар створено більше ніж 24 години тому і не може бути видалений"}` |
| `InvalidCommentTextException` | 400 | `{"error": "Відгук містить заборонене слово: ..."}` |
| `BookNotFoundException` | 404 | `{"error": "Книгу з id=99 не знайдено"}` |

`GlobalApiExceptionHandler` (`@RestControllerAdvice`) пише в лог рядок `POST /comments/delete -> 400 CommentTooOldException: ...`.
У проєкті вже був `ApiExceptionHandler` із ЛР5 з обробником `Exception`. Spring перебирає `@ControllerAdvice`
по черзі, тому новий обробник отримав `@Order(HIGHEST_PRECEDENCE + 1)` і перевіряється раніше.

`HtmlExceptionHandler` (`@ControllerAdvice`, +20%) працює лише для сторінок `BooksController` і `UserController`:

- `GET /books/999` у браузері → власна сторінка «Сторінку не знайдено» з кодом 404;
- `GET /books/abc` → сторінка помилки з кодом 400;
- форма `POST` над книгою, якої вже немає → редирект на `/books` із повідомленням;
- JSON-клієнт на тих самих адресах отримує, як і раніше, JSON `ApiError`.

Для `GET` сторінка показується без редиректу навмисно: після редиректу браузер отримав би 302 і 200,
і код 404 загубився б.

## Видалення відгуку

`POST /comments/delete` з параметрами `bookId`, `commentId`, `createdAt` (ISO-8601, наприклад `2026-12-13T10:15:30Z`).
Успіх → редирект на `/books/{bookId}`. Видаляти відгуки може лише ADMIN (правило в `SecurityConfig` і `@PreAuthorize`).
Кнопка «видалити» на сторінці книги є лише в адміністратора і лише в тих відгуків, яким менше 24 годин.

## AOP

`spring-boot-starter-aop` у `web/pom.xml`. Spring створює проксі навколо бінів сервісів, і кожен виклик спершу
проходить крізь аспекти, а код сервісу про них не знає.

- `CommentServiceLoggingAspect`: `@Around("execution(* sumdu.edu.ua.core.service.CommentService.delete(..))")`
  пише `Calling CommentService.delete(bookId=1, commentId=1)`, потім `... finished in 33 ms` або
  `... failed in 0 ms: <повідомлення>` і передає виняток далі.
- `ServiceTimingAspect` (+20%): `@Around("execution(* sumdu.edu.ua.core.service..*(..))")` пише час кожного методу
  `CatalogService`, `CommentService` і `UserService`; виклики довші за 500 мс позначаються як `warn`.

Приклад логу під час перевірки (запуск `java -jar web/target/web.war`):

```
INFO  CommentServiceLoggingAspect - Calling CommentService.delete(bookId=-1, commentId=0)
WARN  CommentService - Invalid delete request: bookId=-1, commentId=0
INFO  ServiceTimingAspect - CommentService.delete took 0 ms
WARN  CommentServiceLoggingAspect - CommentService.delete(bookId=-1, commentId=0) failed in 0 ms: Некоректний ідентифікатор книги або коментаря
INFO  GlobalApiExceptionHandler - POST /comments/delete -> 400 InvalidCommentDeleteException: Некоректний ідентифікатор книги або коментаря
INFO  CommentServiceLoggingAspect - Calling CommentService.delete(bookId=1, commentId=1)
INFO  ServiceTimingAspect - CommentService.delete took 33 ms
INFO  CommentServiceLoggingAspect - CommentService.delete(bookId=1, commentId=1) finished in 33 ms
```

## Додатково (+20%)

- Ще один сервісний метод із перевіркою: `CommentService.checkWords` шукає заборонені слова (`спам`, `spam`, `казино`, `casino`)
  як цілі слова без урахування регістру і кидає `InvalidCommentTextException`. Форма показує повідомлення на сторінці книги,
  REST відповідає 400.
- Аспект часу для всіх методів `core.service`.
- Окремий `@ControllerAdvice` для HTML: сторінки 404 і помилки, редирект після невдалої форми.
- Сторінка 404 і для будь-якої невідомої адреси: браузер (`Accept: text/html`) бачить шаблон `error/404`,
  запити до `/api/` і клієнти без `text/html` отримують JSON, як раніше.
- Додаткові тести: `AopLoggingTest`, `HtmlErrorPagesTest`, перевірка підробленого `createdAt`, заборонених слів.

## Запуск

```
mvn clean install
mvn -pl web spring-boot:run
```

або `java -jar web/target/web.war`, далі http://localhost:8080, вхід `admin` / `password`.

Перевірка з консолі (потрібна сесія адміністратора і CSRF-токен, тому простіше через сторінку книги або Postman
з Basic Auth для REST):

```
curl -i -u admin:password -X DELETE http://localhost:8080/api/books/1/comments/2      # 400, старий відгук
curl -i -u admin:password -H "Content-Type: application/json" \
     -d '{"text":"казино тут"}' http://localhost:8080/api/books/1/comments            # 400, заборонене слово
```

## Тести

```
mvn test
```

126 тестів:

- core 34:
  - `CommentServiceTest` (6, Mockito): некоректні id і `verifyNoInteractions`, немає `createdAt`, відгук 48 годин,
    валідні дані і `verify(repo).delete(10, 20)`, підроблений `createdAt`
  - `CommentServiceRulesTest` (12), `CatalogServiceTest` (3), `UserServiceTest` (8), `CoreArchitectureTest` (5)
- persistence 16: `JpaRepositoriesTest` (11), `PersistenceArchitectureTest` (5)
- web 76:
  - `CommentDeleteExceptionIT` (7): `@MockBean CommentService` кидає винятки → 400/404 і `$.error`;
    успішне видалення → редирект; USER і запит без CSRF → 403
  - `AopLoggingTest` (5): біни сервісів є проксі, рядки аспектів у лозі, 400 для заборонених слів через REST
  - `HtmlErrorPagesTest` (6): сторінки 404 і 400, 404 для невідомої адреси, JSON для API-клієнта, редирект після форми
  - `EmailConfirmationTest` (4, з лабораторної 9): лист із посиланням, `/confirm`, одноразовий код, унікальна пошта
  - `SecurityTest` (16), `ThymeleafPagesTest` (13), `MvcEndpointsTest` (6), `SpringContextTest` (6),
    `UserPagesTest` (5), `MailNotificationTest` (3), `MailFailureTest` (1), `WebArchitectureTest` (4)

Surefire за замовчуванням запускає лише класи `*Test`, `*Tests`, `*TestCase`, тому у `web/pom.xml` додано шаблон `*IT`.

## Висновки

Власні винятки ядра відокремлюють бізнес-правила від HTTP: сервіс повідомляє, що саме не так, а глобальні обробники
перетворюють це на код і однаковий JSON. AOP прибирає з сервісів наскрізні задачі (логування, вимірювання часу):
вони описані в окремих аспектах і застосовуються до бінів через проксі. Модульні тести на Mockito перевіряють
сервіс без бази, а `verifyNoInteractions` показує, що некоректний запит навіть не дійшов до сховища.
Інтеграційний тест із `@MockBean` перевіряє лише веб-шар: що виняток сервісу перетворюється на правильну відповідь.
