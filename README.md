# ЛР3. Мікрофреймворк Javalin

Гілка `lab3-javalin`. Модулі `core` і `persistence` без змін з ЛР2, змінено лише `web`: Servlet API, JSP і WAR замінено на Javalin 6 з вбудованим Jetty.

## Середовище

- JDK 21, Maven 3.9+
- Javalin 6.2.0, Jackson 2.17.2, H2 2.2.224, SLF4J + Logback
- JUnit 5, javalin-testtools, ArchUnit

## Структура

```
core/          домен, порти, сервіси (без змін)
persistence/   JDBC + H2 (без змін)
web/
  src/main/java/sumdu/edu/ua/config/Beans.java             збирання залежностей
  src/main/java/sumdu/edu/ua/web/JavalinBookApp.java       запуск, middleware
  src/main/java/sumdu/edu/ua/web/http/BooksController.java маршрути /api/books
  src/main/java/sumdu/edu/ua/web/http/CommentsController.java маршрут /api/comments
  src/main/java/sumdu/edu/ua/web/error/ErrorHandlers.java  app.exception, app.error
  src/main/resources/public/index.html                     клієнт на fetch()
```

## Запуск

```
mvn clean install
mvn -pl web exec:java
```

Сторінка: http://localhost:8080/ , API: http://localhost:8080/api/books

Порт можна змінити: `mvn -pl web exec:java -Dport=8081`.
База H2 зберігається у файлі `./data/library`.

## Маршрути

| Метод | Шлях | Відповідь |
|---|---|---|
| GET | `/api/books?q=&sort=title,desc&page=0&size=10` | 200, сторінка книг |
| POST | `/api/books` | 201 + Location, створена книга |
| GET | `/api/books/{id}` | 200, книга і перша сторінка відгуків |
| GET | `/api/books/{id}/comments?author=&since=&page=&size=` | 200, сторінка відгуків |
| POST | `/api/books/{id}/comments` | 201, створений відгук |
| DELETE | `/api/books/{id}/comments/{commentId}` | 204 |
| POST | `/api/comments` (`{"bookId":1,"author":"...","text":"..."}`) | 201, створений відгук |

## Коди помилок

Усі помилки повертаються у форматі JSON:

```json
{"status":404,"error":"Not Found","message":"book 999 not found","path":"/api/books/999","timestamp":"..."}
```

| Код | Коли |
|---|---|
| 400 | неправильний id, sort, size, since, порожні поля, некоректний JSON |
| 404 | книги або відгуку немає, невідомий маршрут |
| 409 | відгук старший за 24 години не можна видалити |
| 500 | будь-яка непередбачена помилка |

## Приклади запитів

```
curl "http://localhost:8080/api/books?q=spring&sort=pubYear,desc&size=3"
curl http://localhost:8080/api/books/1
curl -X POST http://localhost:8080/api/comments -H "Content-Type: application/json" -d "{\"bookId\":1,\"author\":\"Olena\",\"text\":\"Good book\"}"
curl -X DELETE http://localhost:8080/api/books/1/comments/2
```

## Логування

`app.before` пише кожен запит, `app.after` пише підсумковий статус. Помилки 4xx пишуться з рівнем WARN, 5xx з рівнем ERROR.

```
INFO  JavalinBookApp - GET /api/books
INFO  JavalinBookApp - GET /api/books -> 200
WARN  ErrorHandlers - DELETE /api/books/1/comments/2 -> 409 comment can be deleted only within 24 hours after creation
```

## Тести

`mvn test`:

- `JavalinBookAppTest` перевіряє маршрути та коди 200, 201, 400, 404, 409 на базі H2 у пам'яті
- `WebArchitectureTest` перевіряє, що web не звертається до persistence, контролери лежать у `web.http`, а Javalin не використовується в core і persistence

## Servlet API і Javalin

| Аспект | Servlet API (ЛР2) | Javalin (ЛР3) |
|---|---|---|
| Маршрутизація | `@WebServlet` або `web.xml`, один сервлет на шаблон URL | `app.get("/api/books/{id}", handler)` для кожного маршруту |
| HTTP-методи | `doGet`, `doPost`, `doDelete` у класі сервлета | `app.get`, `app.post`, `app.delete` |
| Запит і відповідь | `HttpServletRequest`, `HttpServletResponse` | один об'єкт `Context` |
| Query-параметри | `req.getParameter("q")` | `ctx.queryParam("q")` |
| Path-параметри | ручний розбір `req.getPathInfo()` | `ctx.pathParam("id")` |
| JSON | вручну через ObjectMapper і `resp.getWriter()` | `ctx.json(obj)`, `ctx.bodyAsClass(...)` |
| Код відповіді | `resp.setStatus(201)` | `ctx.status(201)` |
| Спільна обробка | `Filter` | `app.before`, `app.after` |
| Винятки | try/catch у фільтрі або сервлеті | `app.exception(Тип.class, ...)` |
| Запуск | WAR у контейнері (`jetty:run`) | `Javalin.create().start(8080)` у `main` |
