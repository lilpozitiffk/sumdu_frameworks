# Лабораторна робота 8. Персистентність у Spring Boot: JPA, Hibernate, Flyway

Каталог книг із лабораторної 7. Шар даних переведено з JDBC на JPA/Hibernate через Spring Data,
схему бази веде Flyway, з'явилися користувачі та сторінка коментарів користувача.
Сервіси ядра й контролери каталогу не змінилися: вони працюють через ті самі порти.

## Середовище

- JDK 21 (перевірено на Temurin 21.0.13), Maven 3.9+
- Spring Boot 3.3.4, Spring Data JPA 3.3, Hibernate ORM 6.5.3, Flyway 10.10, H2 2.2.224
- Thymeleaf 3.1 (сторінки), FreeMarker 2.3.33 (листи)
- JUnit 5, AssertJ, MockMvc, `@DataJpaTest`, GreenMail 2.1, ArchUnit 1.3.0

## Структура

```
core/   domain/User, domain/UserComment       користувач і рядок сторінки "коментарі користувача"
        port/UserRepositoryPort               порт користувачів
        service/UserService                   список, один користувач, його коментарі
persistence/src/main/java/sumdu/edu/ua/persistence/jpa/
  entity/BookEntity, UserEntity, CommentEntity   сутності JPA і зв'язки
  repository/BookRepository, UserRepository, CommentRepository   репозиторії Spring Data
  adapter/JpaCatalogRepositoryAdapter, JpaCommentRepositoryAdapter, JpaUserRepositoryAdapter   реалізації портів
  JpaConfig                                     @EntityScan і @EnableJpaRepositories
persistence/src/main/resources/db/migration/
  V1__init.sql        книги й коментарі, FK fk_book ... on delete cascade
  V2__users.sql       користувачі, comments.user_id, FK fk_comment_user ... on delete set null
  V3__demo_data.sql   12 книг, користувачі admin, olena, taras, три коментарі
web/   controller/UserController   GET /users, GET /users/{id}/comments
       templates/users.html, templates/user-comments.html
```

## Роль JPA, Hibernate та ORM

ORM (object-relational mapping) відображає рядки таблиць на об'єкти. JPA — специфікація цього відображення
(анотації `jakarta.persistence`, `EntityManager`), Hibernate — її реалізація, яка будує SQL.
Spring Data JPA додає репозиторії-інтерфейси: реалізацію `BookRepository` Spring створює під час запуску,
а запити будує з назв методів (`findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase`) або з `@Query`.

## Сутності, зв'язки, репозиторії

| Сутність | Таблиця | Зв'язки |
|---|---|---|
| `BookEntity` | `books` | `@OneToMany(mappedBy = "book", cascade = ALL, orphanRemoval = true, fetch = LAZY)` |
| `UserEntity` | `users` | `@OneToMany(mappedBy = "user", fetch = LAZY)` без каскаду |
| `CommentEntity` | `comments` | `@ManyToOne(fetch = LAZY) book`, `@ManyToOne(fetch = LAZY) user` |

Зв'язки двосторонні. Власник зв'язку — `CommentEntity`: у таблиці `comments` лежать зовнішні ключі `book_id` і `user_id`.
Сутності живуть лише в модулі `persistence`. Ядро отримує незмінні record (`Book`, `Comment`, `User`, `UserComment`),
тому не залежить від JPA (це перевіряє ArchUnit).

Репозиторії:
- `BookRepository` — пошук за назвою або автором із пагінацією;
- `UserRepository` — `findByUsernameIgnoreCase`;
- `CommentRepository` — `findByUserIdOrderByCreatedAtDescIdDesc` (з `@EntityGraph`, щоб книга читалася тим самим запитом),
  `findByAuthorIgnoreCaseOrderByCreatedAtDesc`, `findByIdAndBookId`, JPQL-запит `search` з необов'язковими фільтрами.

Транзакції: `@Transactional(readOnly = true)` на класах адаптерів, `@Transactional` на методах запису.
Ядро не залежить від Spring, тому анотації стоять в адаптерах, а не в сервісах.

## Flyway і схема бази

```properties
spring.datasource.url=jdbc:h2:file:./data/bookapp;AUTO_SERVER=TRUE
spring.jpa.hibernate.ddl-auto=none
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.open-in-view=false
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration
spring.h2.console.enabled=true
```

Hibernate таблиці не створює (`ddl-auto=none`), схема — тільки з міграцій. Flyway виконує кожен файл один раз
і записує це в `flyway_schema_history`. Зміна схеми — новий файл `V4__...sql`, старі файли не редагуються.
Стара база `./data/library` з ЛР2–7 створена без Flyway, тому використано новий файл `bookapp`.

## Новий інтерфейс

- «Користувачі» в меню → `/users`: ім'я, роль, посилання на коментарі.
- `/users/{id}/comments`: дата, текст і назва книги з посиланням на `/books/{id}`. Невідомий користувач → 404.
- Коментар, залишений через форму під ім'ям наявного користувача (без урахування регістру), прив'язується до нього.

## Запуск

```
mvn clean install
mvn -pl web spring-boot:run
```

або `java -jar web/target/web.war`.

- http://localhost:8080/books — каталог
- http://localhost:8080/users/2/comments — коментарі olena
- http://localhost:8080/h2-console — JDBC URL `jdbc:h2:file:./data/bookapp;AUTO_SERVER=TRUE`, користувач `sa`, без пароля

## Тести

```
mvn test
```

63 тести:

- core 15: `CommentServiceTest` (7), `UserServiceTest` (3), `CoreArchitectureTest` (5, нове правило «ядро без JPA»)
- persistence 13:
  - `JpaRepositoriesTest` (8, `@DataJpaTest`): застосовано 3 міграції; пошук, сортування, пагінація;
    id нової книги з бази; фільтри коментарів; прив'язка коментаря до користувача; `on delete set null`; каскадне видалення
  - `PersistenceArchitectureTest` (5): репозиторії — інтерфейси Spring Data, адаптери реалізують порти,
    сутності тільки в `persistence`, немає `java.sql`, немає залежності від web
- web 35: `UserPagesTest` (5), `SpringContextTest` (5, у тому числі міграції Flyway при старті),
  `ThymeleafPagesTest` (12), `MvcEndpointsTest` (5), `MailNotificationTest` (3), `MailFailureTest` (1), `WebArchitectureTest` (4)

## Висновки

ORM прибрав ручну роботу з `Connection`, `PreparedStatement` і `ResultSet`: пагінація, сортування, підрахунок і
пошук задаються сигнатурою методу репозиторію. Ціна — треба розуміти, коли Hibernate виконує запити
(LAZY, N+1, межі транзакцій). Flyway робить схему версійованою: міграції лежать у git і однаково застосовуються
на будь-якій машині. Архітектурні правила збереглися: ядро не знає ні про JDBC, ні про JPA,
а веб працює лише через сервіси ядра.
