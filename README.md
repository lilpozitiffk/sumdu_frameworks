# Лабораторна робота 4. Spring Boot Starter: IoC, DI, автоконфігурація

Каталог книг із лабораторної 2, переведений на Spring Boot 3. Модулі `core`, `persistence`, `web`
залишилися, але об'єкти тепер створює та зв'язує Spring-контейнер, сервер Tomcat вбудований,
а налаштування винесені в `application.properties`.

## Середовище

- JDK 21 (перевірено на Temurin 21.0.13)
- Maven 3.9+
- Spring Boot 3.3.4 (Spring Framework 6.1), вбудований Tomcat 10.1, JSP (tomcat-embed-jasper) + JSTL 3.0
- H2 2.2.224, Jackson (версія від Spring Boot), Logback (через spring-boot-starter-logging)
- JUnit 5, AssertJ, spring-boot-starter-test, ArchUnit 1.3.0

## Структура

```
pom.xml                  parent: spring-boot-starter-parent 3.3.4, модулі core, persistence, web
core/                    domain, port, service, exception (без Spring)
persistence/             @Repository JdbcBookRepository, JdbcCommentRepository; @Component DbInitializer
web/
  sumdu.edu.ua.web.AppInit             @SpringBootApplication, main()
  sumdu.edu.ua.config.CoreConfig       @Configuration: @Bean Clock, CatalogService, CommentService
  sumdu.edu.ua.config.AppProperties    @ConfigurationProperties(prefix = "app")
  sumdu.edu.ua.config.StartupReport    ApplicationRunner: звіт про біни під час старту
  sumdu.edu.ua.web.config.ServletConfig  ServletRegistrationBean / FilterRegistrationBean замість web.xml
  sumdu.edu.ua.web.service.BookDetailsService  @Service: книга + сторінка відгуків
  sumdu.edu.ua.web.http                сервлети з конструкторами
  resources/application.properties
```

Напрямки залежностей не змінилися: `web → core`, `persistence → core`, `core` не залежить ні від кого,
зокрема від Spring. `web` не імпортує класи `persistence`: сервлети отримують сервіси, а репозиторії
потрапляють у сервіси через контейнер.

## Запуск

```
mvn clean install
mvn -pl web spring-boot:run
```

або зібраний архів:

```
java -jar web/target/web.war
```

Відкрити http://localhost:8080/books

Інший порт або параметр без зміни коду:

```
mvn -pl web spring-boot:run -Dspring-boot.run.arguments=--server.port=9090
java -jar web/target/web.war --app.catalog.page-size=10
```

## IoC, DI та автоконфігурація

**IoC (інверсія керування).** У лабораторній 2 об'єкти створював `AppInit` (ServletContextListener)
вручну: `new JdbcBookRepository()`, `new CatalogService(repo)`, потім клав їх у `ServletContext`,
а сервлети діставали їх через `getAttribute`. Тепер створенням, порядком і життєвим циклом
об'єктів керує контейнер Spring (`ApplicationContext`). Код лише описує, що потрібно.

**Біни та стереотипи.**

| Анотація | Клас | Навіщо |
|---|---|---|
| `@SpringBootApplication` | `AppInit` | конфігурація + автоконфігурація + сканування пакета `sumdu.edu.ua` |
| `@Repository` | `JdbcBookRepository`, `JdbcCommentRepository` | доступ до даних |
| `@Component` | `DbInitializer`, `StartupReport` | службові біни |
| `@Service` | `BookDetailsService` | прикладна логіка вебшару |
| `@Configuration` + `@Bean` | `CoreConfig`, `ServletConfig` | біни з класів, які не можна або не варто анотувати |

Класи `core` (`CatalogService`, `CommentService`) свідомо без `@Service`: ядро не має знати про
фреймворк. Їх реєструють `@Bean`-методи в `CoreConfig`. Те саме з `java.time.Clock` – це клас JDK,
анотацію на нього не поставиш, тому власний бін описано методом:

```java
@Bean
public Clock clock(AppProperties props) {
    return Clock.system(ZoneId.of(props.zone()));
}
```

**DI через конструктор** (основний спосіб, поля `final`, легко тестувати):

```java
@Service
public class BookDetailsService {
    private final CatalogService catalog;
    private final CommentService comments;

    public BookDetailsService(CatalogService catalog, CommentService comments) {
        this.catalog = catalog;
        this.comments = comments;
    }
}
```

**DI через поле** (показано в `StartupReport`):

```java
@Autowired
private ApplicationContext context;
```

**DI через параметри `@Bean`-методу**: `ServletConfig.booksServlet(CatalogService, BookDetailsService, int pageSize)`.

**Автоконфігурація.** `spring-boot-starter-web` додає Tomcat, Spring MVC, Jackson і логування.
Spring Boot бачить ці класи в classpath і сам створює `TomcatServletWebServerFactory`,
`DispatcherServlet`, `ObjectMapper`, обробку статичних файлів тощо. Звіт про те, що ввімкнулося:

```
java -jar web/target/web.war --debug
```

(розділ `CONDITIONS EVALUATION REPORT`, групи `Positive matches` і `Negative matches`).

**Життєвий цикл.** `DbInitializer` має `@PostConstruct` (створює схему та демо-дані) і `@PreDestroy`
(пише в лог під час зупинки).

## Налаштування

`web/src/main/resources/application.properties`:

| Ключ | Значення | Хто читає |
|---|---|---|
| `spring.application.name` | `book-catalog` | Spring, `StartupReport` (`@Value`) |
| `server.port` | `8080` | вбудований Tomcat |
| `server.servlet.session.tracking-modes` | `cookie` | сесії без `;jsessionid` в адресі |
| `server.servlet.encoding.*` | UTF-8 | кирилиця у формах |
| `app.zone` | `Europe/Kyiv` | `AppProperties` → бін `Clock` |
| `app.catalog.page-size` | `5` | `AppProperties`, `ServletConfig` (`@Value`) |
| `app.db.url` | `jdbc:h2:file:./data/library;AUTO_SERVER=TRUE` | `DbInitializer` (`@Value`) |

Власні параметри зібрано в типізований record:

```java
@ConfigurationProperties(prefix = "app")
public record AppProperties(@DefaultValue("UTC") String zone, @DefaultValue Catalog catalog) {
    public record Catalog(@DefaultValue("5") int pageSize) {}
}
```

## Перевірка завантаження бінів

Під час старту `StartupReport` пише в консоль:

```
INFO  s.e.u.p.j.DbInitializer - Bean DbInitializer ready, database jdbc:h2:file:./data/library;AUTO_SERVER=TRUE
INFO  s.e.u.c.StartupReport - book-catalog: 168 beans in context, own beans: app-sumdu.edu.ua.config.AppProperties, appInit, bookDetailsService, catalogService, commentService, coreConfig, dbInitializer, jdbcBookRepository, jdbcCommentRepository, servletConfig, startupReport
INFO  s.e.u.c.StartupReport - Settings: zone=Europe/Kyiv, catalog page size=5
INFO  s.e.u.c.StartupReport - Started at http://localhost:8080/books
```

Під час зупинки (Ctrl+C):

```
INFO  s.e.u.p.j.DbInitializer - Bean DbInitializer destroyed, application is stopping
```

Взаємодію бінів показує будь-який запит: сервлет → `CatalogService` → `JdbcBookRepository` → H2.

## Ендпоїнти

HTML:

| Метод | Шлях | Опис |
|---|---|---|
| GET | `/books?q=&page=&size=&sort=` | каталог: пошук за назвою/автором, пагінація, сортування (`id`, `title`, `author`, `pubYear`, напрям `,asc` або `,desc`) |
| GET | `/books/{id}?page=` | сторінка книги з відгуками |
| POST | `/comments` | додати відгук (`bookId`, `author`, `text`) |
| POST | `/comments` з `_method=delete` | видалити відгук (`bookId`, `commentId`) |

JSON API:

| Метод | Шлях | Відповідь |
|---|---|---|
| GET | `/api/books?q=&page=&size=&sort=` | 200, сторінка книг |
| POST | `/api/books` | 201, створена книга |
| GET | `/api/books/{id}` | 200, книга та перша сторінка відгуків |
| GET | `/api/books/{id}/comments?author=&since=&page=&size=` | 200, відгуки |
| POST | `/api/books/{id}/comments` | 201, створений відгук |
| DELETE | `/api/books/{id}/comments/{commentId}` | 204; 409, якщо відгуку більше 24 годин |

Помилки повертаються у єдиному форматі, `Content-Type: application/json;charset=UTF-8`:

```json
{"status":404,"error":"Not Found","message":"book 99 not found","path":"/books/99","timestamp":"2026-12-13T12:00:00Z"}
```

| Код | Коли |
|---|---|
| 400 | невалідні параметри або тіло (порожній автор, `size` поза 1..100, невідоме поле сортування, битий JSON) |
| 404 | книги або відгуку не існує, невідомий шлях |
| 405 | метод не підтримується для шляху |
| 409 | видалення відгуку, старшого за 24 години |
| 500 | внутрішня помилка |

## Приклади

```
curl -i "http://localhost:8080/api/books?q=spring&sort=title,desc&size=3"
curl -i http://localhost:8080/api/books/1
curl -i -X POST -H "Content-Type: application/json" -d "{\"title\":\"Clean Code\",\"author\":\"Robert Martin\",\"pubYear\":2008}" http://localhost:8080/api/books
curl -i -X DELETE http://localhost:8080/api/books/1/comments/2
```

Відгук з id 2 у демо-даних створено два дні тому, тому його видалення повертає 409.

## Тести

```
mvn test
```

- `CommentServiceTest`, `JdbcRepositoriesTest`, ArchUnit-тести – з лабораторної 2
- `WebArchitectureTest`: додано правило «core не залежить від Spring»
- `SpringContextTest` (`@SpringBootTest`, випадковий порт, H2 in-memory):
  - усі власні біни створені, репозиторії мають потрібні реалізації, зареєстровано три сервлети
  - біни є синглтонами, `Clock` налаштовано з властивості `app.zone`
  - сервлети працюють через впроваджені сервіси (200, 404, 409)
  - JSP-сторінка `/books` рендериться

## Що змінилося порівняно з лабораторною 2

| Було (лаб. 2) | Стало (лаб. 4) |
|---|---|
| Jetty через `jetty-maven-plugin` | вбудований Tomcat, `spring-boot:run` або `java -jar` |
| `web.xml`: сервлети, фільтр, сесії | `ServletConfig` (`ServletRegistrationBean`, `FilterRegistrationBean`), `application.properties` |
| `AppInit` (ServletContextListener) створює об'єкти через `new` | контейнер Spring, `@Repository`/`@Component`/`@Service`/`@Bean` |
| сервлети беруть сервіси з `ServletContext` в `init()` | сервлети отримують сервіси через конструктор |
| `logback.xml` | `logging.*` в `application.properties` |
| `-Ddb.url` | `app.db.url` у properties або `--app.db.url=...` |
| JSTL 2.0, `http://java.sun.com/jsp/jstl/core` | JSTL 3.0, `jakarta.tags.core` |
