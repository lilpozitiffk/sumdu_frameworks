# Лабораторна робота 2. Трирівнева архітектура (core / persistence / web)

Каталог книг із відгуками на багатомодульному Maven-проєкті. Доменна логіка й порти в `core`,
доступ до даних через JDBC/H2 у `persistence`, HTTP (Servlet API, JSP) у `web`.

## Середовище

- JDK 21 (перевірено на Temurin 21.0.13)
- Maven 3.9+
- Jetty 11.0.26 (jetty-maven-plugin), Jakarta Servlet 5.0, JSP + JSTL 2.0
- H2 2.2.224, Jackson 2.17.2, SLF4J 2.0.13 + Logback 1.5.6
- JUnit 5.11.3, ArchUnit 1.3.0

## Структура

```
pom.xml                  parent (packaging=pom)
core/                    domain, port, service, exception
persistence/             jdbc: Db, DbInit, JdbcBookRepository, JdbcCommentRepository; schema.sql, data.sql
web/                     config: AppInit; web.http: сервлети; web.error: ErrorFilter; WEB-INF/views: JSP
```

Напрямки залежностей: `web → core`, `persistence → core`, `core` ні від кого не залежить.
Збирання об'єктів (репозиторії → сервіси) виконує `sumdu.edu.ua.config.AppInit`; сервлети отримують
лише сервіси `core` з `ServletContext`.

## Запуск

```
mvn clean install
mvn -pl web jetty:run
```

Відкрити http://localhost:8080/books

## База даних

- URL: `jdbc:h2:file:./data/library;AUTO_SERVER=TRUE` (користувач `sa`, без пароля)
- Файл: `./data/library.mv.db` у каталозі, з якого запущено Maven
- Схема створюється з `schema.sql` під час старту; демо-дані з `data.sql` додаються, якщо таблиця книг порожня
- Інший URL можна задати так: `mvn -pl web jetty:run -Ddb.url=jdbc:h2:mem:demo;DB_CLOSE_DELAY=-1`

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
curl -i -X POST -H "Content-Type: application/json" -d "{\"author\":\"Dima\",\"text\":\"Nice\"}" http://localhost:8080/api/books/1/comments
curl -i -X DELETE http://localhost:8080/api/books/1/comments/2
curl -i http://localhost:8080/api/books/999
```

Відгук з id 2 у демо-даних створено два дні тому, тому його видалення повертає 409.

## Логування

- INFO: створення та видалення відгуків (id, bookId, автор, довжина тексту)
- WARN: відповіді 4xx (метод, шлях, код, причина)
- ERROR: відповіді 5xx зі stacktrace

## Тести

```
mvn test
```

- `CommentServiceTest`: правило 24 годин (фіксований `Clock`), валідація, 404
- `JdbcRepositoriesTest`: пошук, пагінація, сортування, додавання та видалення відгуків на H2 in-memory
- ArchUnit:
  - `CoreArchitectureTest`: core не залежить від Servlet API, JDBC, persistence і web; порти є інтерфейсами; класи core мають публічні конструктори
  - `PersistenceArchitectureTest`: репозиторії лише в persistence і реалізують порти core; persistence не залежить від web
  - `WebArchitectureTest`: web не залежить від persistence; сервлети лише в `web.http`; фільтри лише в web
