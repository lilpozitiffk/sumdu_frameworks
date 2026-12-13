# Лабораторна робота 5. Spring MVC: контролери замість сервлетів

Каталог книг із лабораторної 4 (Spring Boot), у якому сервлети `BooksServlet`, `BooksApiServlet`,
`CommentsServlet` замінено контролерами Spring MVC. Модулі `core`, `persistence`, `web` збережено,
усі запити проходять через `DispatcherServlet`.

## Середовище

- JDK 21 (перевірено на Temurin 21.0.13)
- Maven 3.9+
- Spring Boot 3.3.4 (Spring Framework 6.1, Spring MVC), вбудований Tomcat 10.1, JSP + JSTL 3.0
- H2 2.2.224, Jackson (від Spring Boot)
- JUnit 5, AssertJ, spring-boot-starter-test, ArchUnit 1.3.0

## Структура

```
core/          domain, port, service (тепер також перевірка ідентифікаторів), exception
persistence/   @Repository JdbcBookRepository, JdbcCommentRepository; @Component DbInitializer
web/
  sumdu.edu.ua.web.AppInit                      @SpringBootApplication, main()
  sumdu.edu.ua.config                           CoreConfig, AppProperties, StartupReport (з ЛР4)
  sumdu.edu.ua.web.config.WebConfig             @Configuration @EnableWebMvc, WebMvcConfigurer
  sumdu.edu.ua.web.controller.BooksApiController   @RestController /api/books
  sumdu.edu.ua.web.controller.BooksController      @Controller /books (JSON або JSP)
  sumdu.edu.ua.web.controller.CommentsController   @Controller /comments
  sumdu.edu.ua.web.error.ApiExceptionHandler    @RestControllerAdvice: винятки → HTTP-статус + JSON
  sumdu.edu.ua.web.dto                          BookForm, CommentForm, NewCommentRequest
  sumdu.edu.ua.web.service.BookDetailsService   книга + сторінка відгуків
```

Залежності: `web → core`, `persistence → core`. Контролери працюють лише із сервісами `core`;
репозиторії `persistence` потрапляють у сервіси через контейнер Spring.

## Запуск

```
mvn clean install
mvn -pl web spring-boot:run
```

або `java -jar web/target/web.war`. Адреса: http://localhost:8080/books

## Роль DispatcherServlet

`DispatcherServlet` – єдиний сервлет застосунку (front controller). Spring Boot реєструє його
автоматично на шлях `/` (`DispatcherServletAutoConfiguration`), це перевіряє тест
`SpringContextTest.dispatcherServletIsRegisteredByBootOnRoot`.

Шлях запиту:

1. Tomcat передає запит у `DispatcherServlet`.
2. `HandlerMapping` (`RequestMappingHandlerMapping`) шукає метод контролера за шляхом, HTTP-методом
   і умовами `produces`/`consumes`/`params`.
3. `HandlerAdapter` готує аргументи: `@PathVariable`, `@RequestParam` (з перетворенням типу),
   `@RequestBody` (JSON → об'єкт через `HttpMessageConverter`/Jackson), `Model`.
4. Метод контролера викликає сервіс `core`, сервіс – репозиторій `persistence`.
5. Результат:
   - `@ResponseBody`/`@RestController` → об'єкт серіалізується в JSON;
   - рядок `"books"` → `ViewResolver` з `WebConfig` знаходить `/WEB-INF/views/books.jsp`;
   - `"redirect:/books/1"` → відповідь 302.
6. Виняток будь-де на цьому шляху перехоплює `ApiExceptionHandler` і повертає статус та JSON.

## Сервлети та Spring MVC

| Було (сервлет, ЛР4) | Стало (Spring MVC, ЛР5) |
|---|---|
| `class BooksApiServlet extends HttpServlet` | `@RestController @RequestMapping("/api/books")` |
| `doGet` + розбір `req.getPathInfo()` | `@GetMapping("/{id}")` + `@PathVariable long id` |
| `Integer.parseInt(req.getParameter("size"))` | `@RequestParam(defaultValue = "10") int size` |
| `Json.read(req, BookForm.class)` | `@RequestBody BookForm form` |
| `Json.write(resp, 201, book)` + `setHeader("Location")` | `ResponseEntity.created(uri).body(book)` |
| `req.setAttribute` + `getRequestDispatcher(...).forward` | `Model.addAttribute` + `return "books"` |
| `resp.sendRedirect(...)` | `return "redirect:/books/" + id` |
| `ErrorFilter` з `try/catch` навколо ланцюга | `@RestControllerAdvice` + `@ExceptionHandler` |
| `ServletRegistrationBean` на кожен сервлет | один `DispatcherServlet`, маршрути в анотаціях |

## Конфігурація MVC

```java
@Configuration
@EnableWebMvc
public class WebConfig implements WebMvcConfigurer {
    public void configureViewResolvers(ViewResolverRegistry registry) {
        registry.jsp("/WEB-INF/views/", ".jsp");
    }
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**").addResourceLocations("/");
    }
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) { ... }
}
```

`@EnableWebMvc` вмикає базову конфігурацію Spring MVC і вимикає автоконфігурацію MVC від Spring Boot.
Тому статичні файли, стартова сторінка, JSP-резолвер і `ObjectMapper` для JSON налаштовані тут явно.

## Ендпоїнти

Вимоги завдання (п. 6):

| Метод | Шлях | Результат |
|---|---|---|
| GET | `/books?q=&page=&size=&sort=` | 200, список книг у JSON |
| GET | `/books/{id}?page=` | 200, книга з відгуками в JSON |
| POST | `/comments`, тіло JSON `{"bookId":1,"author":"...","text":"..."}` | 201, створений відгук |

Той самий `/books` у браузері (заголовок `Accept: text/html`) повертає JSP-сторінку: контролер має два
методи з `produces = application/json` і `produces = text/html`. HTML-форми:

| Метод | Шлях | Опис |
|---|---|---|
| POST | `/comments` (форма) | додати відгук, 302 на `/books/{bookId}` |
| POST | `/comments` з `_method=delete` | видалити відгук (`bookId`, `commentId`), 302 |

REST API (`BooksApiController`):

| Метод | Шлях | Відповідь |
|---|---|---|
| GET | `/api/books?q=&page=&size=&sort=` | 200, сторінка книг |
| POST | `/api/books` | 201 + `Location`, створена книга |
| GET | `/api/books/{id}` | 200, книга та перша сторінка відгуків |
| GET | `/api/books/{id}/comments?author=&since=&page=&size=` | 200, відгуки |
| POST | `/api/books/{id}/comments` | 201, створений відгук |
| DELETE | `/api/books/{id}/comments/{commentId}` | 204; 409, якщо відгуку більше 24 годин |

## Обробка помилок

Усі помилки мають однаковий JSON:

```json
{"status":400,"error":"Bad Request","message":"id has invalid value: abc","path":"/books/abc","timestamp":"2026-12-13T16:39:03.799Z"}
```

| Код | Звідки |
|---|---|
| 400 | `ValidationException` з core (порожні поля, id ≤ 0, невідоме сортування), `abc` замість числа, відсутній параметр, битий JSON |
| 404 | `NotFoundException` (немає книги або відгуку), невідомий шлях |
| 405 | метод не підтримується (`PUT /api/books/1`) |
| 409 | `BusinessRuleException`: відгук старший за 24 години |
| 415 | тіло не JSON там, де очікується JSON |
| 500 | будь-що інше; деталі лише в лозі |

## Приклади (curl)

```
curl -i http://localhost:8080/books
curl -i http://localhost:8080/books/1
curl -i -X POST -H "Content-Type: application/json" -d "{\"bookId\":1,\"author\":\"Dima\",\"text\":\"Nice\"}" http://localhost:8080/comments
curl -i http://localhost:8080/books/abc
curl -i -X DELETE http://localhost:8080/api/books/1/comments/2
curl -i -X PUT http://localhost:8080/api/books/1
```

У Windows `cmd` лапки всередині JSON екрануються як `\"`, у PowerShell зручніше `curl.exe` або Postman.

## CRUD через сервіси

| Дія | Контролер | Сервіс core | Репозиторій persistence |
|---|---|---|---|
| список книг | `BooksController.listJson` | `CatalogService.search` | `JdbcBookRepository.search` |
| книга з відгуками | `BooksController.bookJson` | `BookDetailsService` → `CatalogService.get`, `CommentService.list` | `findById`, `JdbcCommentRepository.list` |
| нова книга | `BooksApiController.add` | `CatalogService.add` | `JdbcBookRepository.add` |
| новий відгук | `CommentsController.addJson` | `CommentService.add` | `JdbcCommentRepository.add` |
| видалення відгуку | `BooksApiController.deleteComment` | `CommentService.delete` | `JdbcCommentRepository.delete` |

## Тести

```
mvn test
```

28 тестів:

- core 11: правило 24 годин, валідація полів і ідентифікаторів, ArchUnit
- persistence 5: JDBC-репозиторії на H2, ArchUnit
- web 12:
  - `SpringContextTest`: усі біни створено, `DispatcherServlet` зареєстровано на `/`, налаштування з properties
  - `MvcEndpointsTest` (справжній Tomcat на випадковому порту): `/books` у JSON і JSP, `/books/{id}`, `POST /comments` (JSON і форма), статуси 400/404/405/409, статичні файли
  - `WebArchitectureTest`: web не залежить від persistence, контролери лише в `web.controller`, власних сервлетів немає, core без Spring
