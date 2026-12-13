# Лабораторна робота 6. Шаблонізація у Spring MVC з Thymeleaf

Каталог книг із лабораторної 5 (Spring MVC), у якому JSP-сторінки замінено шаблонами Thymeleaf.
Модулі `core` і `persistence` не змінювалися: бізнес-логіка й доступ до даних ті самі, усі зміни в `web`.

## Середовище

- JDK 21 (перевірено на Temurin 21.0.13)
- Maven 3.9+
- Spring Boot 3.3.4 (Spring Framework 6.1), вбудований Tomcat 10.1
- Thymeleaf 3.1 (`spring-boot-starter-thymeleaf`), H2 2.2.224
- JUnit 5, AssertJ, MockMvc, ArchUnit 1.3.0

## Структура

```
web/src/main/java/sumdu/edu/ua/web/
  config/WebConfig                 "/" → redirect:/books
  config/LanguageConfig            CookieLocaleResolver, LocaleChangeInterceptor (?lang=)
  controller/BooksController       /books, /books/{id}, /books/add (HTML або JSON)
  controller/CommentsController    /comments (форми зі сторінки книги та JSON)
  controller/GlobalModelAdvice     currentUrl для перемикача мов
  dto/AddBookForm                  об'єкт форми з геттерами й сеттерами
web/src/main/resources/
  application.properties           spring.thymeleaf.*, spring.messages.*
  messages.properties              українська (мова за замовчуванням)
  messages_en.properties           англійська
  static/style.css
  templates/books.html             список книг, пошук, сортування, сторінки
  templates/book-form.html         форма нової книги
  templates/book.html              книга з відгуками
  templates/fragments/header.html  фрагменти head, header, footer
```

## Запуск

```
mvn clean install
mvn -pl web spring-boot:run
```

або `java -jar web/target/web.war`. Адреси: http://localhost:8080/books, http://localhost:8080/books/add

## Thymeleaf і його роль у Spring MVC

Thymeleaf — серверний шаблонізатор. Контролер повертає ім'я представлення (`"books"`), `ThymeleafViewResolver`
знаходить файл `templates/books.html`, підставляє дані з `Model` і віддає браузеру готовий HTML.
Шаблон — звичайний HTML з атрибутами `th:*`, тому відкривається в браузері й без сервера.

| Вираз | Значення | Приклад |
|---|---|---|
| `${...}` | дані моделі | `th:text="${b.title}"` |
| `*{...}` | поле об'єкта з `th:object` | `th:field="*{title}"` |
| `#{...}` | текст з `messages*.properties` | `th:text="#{books.title}"` |
| `@{...}` | посилання з кодуванням параметрів | `@{/books/{id}(id=${b.id})}` |
| `~{...}` | фрагмент іншого шаблону | `th:replace="~{fragments/header :: header}"` |

## Шаблони

- **books.html** — `th:each` по `books.items`, пошук і сортування (`th:selected`), сторінки (`@{/books(q=...,page=...)}`).
  Якщо список порожній, `th:if` показує «Немає книг», а таблицю ховає `th:unless`.
- **book-form.html** — форма з `th:object="${bookForm}"`, поля `th:field="*{title}"`, помилки `th:errors`.
  Після помилки форма показується знову з введеними значеннями; після збереження — redirect на `/books`.
- **book.html** — книга і відгуки, додавання й видалення відгуку; повідомлення про помилку з flash-атрибута.
- **fragments/header.html** — `head(title)` з параметром, шапка з навігацією та перемикачем UA | EN, підвал.

## Form binding

`@ModelAttribute("bookForm") AddBookForm form` збирає об'єкт з полів запиту. Якщо в поле «Рік» ввести текст,
Spring сам записує помилку `typeMismatch` у `BindingResult`; порожні поля та рік поза межами перевіряє контролер
(`rejectValue("title", "error.required")`). Тексти помилок беруться з `messages*.properties` мовою запиту.

`AddBookForm` — клас із геттерами й сеттерами, а не record: `th:field` читає властивості через `getTitle()`.

## Мультимовність

- `messages.properties` (uk) і `messages_en.properties`, кодування UTF-8 (`spring.messages.encoding`).
- `CookieLocaleResolver`: мова з cookie `lang`; якщо cookie немає — із заголовка `Accept-Language`;
  якщо й заголовка немає — українська.
- `LocaleChangeInterceptor`: `?lang=en` перемикає мову й записує cookie на 30 днів.
- Для мови без власного файлу (наприклад `ru`) береться `messages.properties`
  (`spring.messages.fallback-to-system-locale=false`).

Перевірка:

```
curl -H "Accept: text/html" -H "Accept-Language: en" http://localhost:8080/books
```

## Що змінилося порівняно з ЛР5

| ЛР5 | ЛР6 |
|---|---|
| `tomcat-embed-jasper`, JSTL | `spring-boot-starter-thymeleaf` |
| `WEB-INF/views/*.jsp` | `resources/templates/*.html` |
| `<c:forEach>`, `<c:if>`, `<c:out>` | `th:each`, `th:if`/`th:unless`, `th:text` |
| `WebConfig` з `@EnableWebMvc` і `registry.jsp(...)` | `@EnableWebMvc` прибрано, MVC налаштовує Spring Boot |
| `index.html` | `"/"` → `redirect:/books` |
| помилка форми відгуку — JSON 400/409 | повідомлення на сторінці книги |
| лише українська | українська та англійська |

`@EnableWebMvc` прибрано, бо з ним Spring сам створює бін `localeResolver` (`AcceptHeaderLocaleResolver`),
і `CookieLocaleResolver` з `LanguageConfig` не може його замінити: застосунок не стартує.

## Thymeleaf і JSP

| | JSP | Thymeleaf |
|---|---|---|
| Де працює | компілюється в сервлет, потрібен Jasper | бібліотека, будь-який контейнер і навіть без нього |
| Шаблон | не відкривається без сервера | звичайний HTML, видно в браузері |
| Екранування | треба `c:out` | `th:text` екранує завжди |
| Форми | `form:form` зі Spring taglib | `th:object`, `th:field`, `th:errors` |
| i18n | `fmt:message` | `#{key}` |
| Spring Boot | обмежена підтримка, лише WAR | рекомендований, автоконфігурація |

## Тести

```
mvn test
```

41 тест:

- core 11, persistence 5 — без змін з ЛР5
- web 25:
  - `ThymeleafPagesTest` (MockMvc, 12): `/books` українською за замовчуванням, `Accept-Language: en`,
    `ru` → українська, `?lang=en` ставить cookie і cookie важливіший за заголовок, посилання мов зберігають
    параметри, «Немає книг», порожня форма, помилки форми з введеними значеннями, додавання книги,
    фрагменти на сторінці книги, повідомлення «відгук старший за 24 години»
  - `MvcEndpointsTest` (5): JSON-маршрути й статуси з ЛР5 не змінилися, `/books` у браузері — HTML Thymeleaf
  - `SpringContextTest` (4): біни, `DispatcherServlet`, `CookieLocaleResolver`
  - `WebArchitectureTest` (4): web не залежить від persistence, контролери в `web.controller`, власних сервлетів немає

## Висновки

Thymeleaf замінив JSP без змін у `core` і `persistence`: контролери так само кладуть дані в `Model`,
змінилися лише шаблони й залежності. Form binding через `th:object`/`th:field` зберігає введені дані
й показує помилки біля полів без ручного коду. Мультимовність тримається на трьох частинах:
файли `messages*.properties`, `LocaleResolver`, що визначає мову, і `LocaleChangeInterceptor` для `?lang=`.
