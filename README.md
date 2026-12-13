# Лабораторна робота 7. FreeMarker: HTML-листи зі Spring Boot

Каталог книг із лабораторної 6. Сторінки, як і раніше, рендерить Thymeleaf, а FreeMarker формує HTML-лист,
який надсилається після додавання книги через форму. Модулі `core` і `persistence` не змінювалися.

## Середовище

- JDK 21 (перевірено на Temurin 21.0.13), Maven 3.9+
- Spring Boot 3.3.4, вбудований Tomcat 10.1
- Thymeleaf 3.1 (сторінки), FreeMarker 2.3.33 (листи), Spring Mail (Jakarta Mail / Angus Mail)
- H2 2.2.224
- JUnit 5, AssertJ, MockMvc, GreenMail 2.1 (поштовий сервер у пам'яті для тестів), ArchUnit 1.3.0

## Структура

```
web/src/main/java/sumdu/edu/ua/web/
  config/EmailFreemarkerConfig     бін freemarkerEmailConfig: шаблони листів з classpath:/mail-templates/
  mail/EmailTemplateProcessor      шаблон .ftl + модель → HTML-рядок
  mail/MailService                 модель листа, рендеринг, відправка через JavaMailSender
  controller/BooksController       POST /books/add зберігає книгу й надсилає лист
web/src/main/resources/
  templates/                       сторінки Thymeleaf (без змін з ЛР6)
  mail-templates/new_book.ftl      лист про нову книгу
  mail-templates/layout/header.ftl шапка листа з логотипом
  mail-templates/layout/footer.ftl підвал «BookApp © рік»
```

## Налаштування пошти (Gmail SMTP)

1. Увімкнути двоетапну перевірку в обліковому записі Google («Безпека» → «Двоетапна перевірка»).
2. Створити пароль застосунку (16 символів): https://myaccount.google.com/apppasswords
3. Передати логін і пароль через змінні середовища (у файл їх не записуємо, щоб пароль не потрапив у git):

```
set MAIL_USERNAME=your.name@gmail.com
set MAIL_PASSWORD=abcdabcdabcdabcd
mvn -pl web spring-boot:run
```

У PowerShell: `$env:MAIL_USERNAME="..."`. В IntelliJ: Run → Edit Configurations → Environment variables.
За замовчуванням лист приходить на ту саму адресу (`MAIL_TO` змінює отримувача).
Без `MAIL_USERNAME` застосунок працює, але листи не надсилає (на сторінці: «Пошту не налаштовано»).

Якщо SMTP Gmail заблоковано (як у середовищі комплексної роботи), підійде Mailtrap або інший сервіс:
`MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` з його налаштувань.

```properties
spring.mail.host=${MAIL_HOST:smtp.gmail.com}
spring.mail.port=${MAIL_PORT:587}
spring.mail.username=${MAIL_USERNAME:}
spring.mail.password=${MAIL_PASSWORD:}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.default-encoding=UTF-8
spring.freemarker.template-loader-path=classpath:/templates/
spring.freemarker.charset=UTF-8
```

## FreeMarker і його роль у Spring MVC

FreeMarker — шаблонізатор загального призначення: шаблон `.ftl` + модель (`Map`) → текст. У Spring MVC він може
рендерити сторінки (`FreeMarkerViewResolver`, файли `.ftlh`), але тут сторінки залишилися на Thymeleaf,
а FreeMarker використано окремо, без HTTP-запиту, щоб отримати HTML листа.

| Конструкція | Призначення | У `new_book.ftl` |
|---|---|---|
| `${name}` | вивести значення | `${title?html}`, `${author?html}` |
| `<#if>` | умова | `<#if year?number < 2000>` — «Раритетне видання!» |
| `<#list>` | цикл | `<#list comments as c>` |
| `<#include>` | вставити інший шаблон | `<#include "layout/header.ftl">` |
| `x??` | змінна існує і не null | `<#if comments??>` |
| built-ins | перетворення | `?number`, `?string("yyyy-MM-dd HH:mm")`, `?html` |

## Як надсилається лист

1. `BooksController.add` зберігає книгу через `CatalogService`.
2. `MailService.sendNewBookEmail(book)` збирає модель: `title`, `author`, `year`, `added`, `link`.
3. `EmailTemplateProcessor.process("new_book.ftl", model)` бере шаблон з біна `freemarkerEmailConfig` і повертає HTML.
4. `MimeMessageHelper(message, MULTIPART_MODE_MIXED_RELATED, "UTF-8")`: отримувач, тема «Нова книга в каталозі», HTML.
5. `JavaMailSender.send` — у лозі `Email sent to ... with subject 'Нова книга в каталозі'`.
6. Якщо SMTP недоступний або пароль неправильний, книга все одно збережена: у лозі `Email sending failed`,
   на сторінці каталогу повідомлення «лист не надіслано».

## Додаткові елементи листа (+20%)

- логотип за абсолютним посиланням `raw.githubusercontent.com` (картинку з `localhost` отримувач не побачить);
- підвал «BookApp © рік»;
- умовний блок «Раритетне видання!» для книг, виданих до 2000 року;
- дата додавання у форматі `yyyy-MM-dd HH:mm`;
- панель з фоном, рамкою й відступами; усі стилі inline, бо поштові клієнти ігнорують `<style>` і зовнішній CSS.

## Запуск

```
mvn clean install
mvn -pl web spring-boot:run
```

або `java -jar web/target/web.war`. Перевірка: http://localhost:8080/books/add → додати книгу → лист у скриньці.

## FreeMarker і Thymeleaf

| | Thymeleaf | FreeMarker |
|---|---|---|
| Шаблон | HTML з атрибутами `th:*`, відкривається в браузері | текст з директивами `<#...>` і `${...}` |
| Призначення | сторінки Spring MVC | будь-який текст: листи, конфіги, звіти, код |
| Без веб-запиту | можливо, але незручно | природно: `template.process(model, writer)` |
| Екранування | `th:text` завжди | у `.ftlh` автоматично, у `.ftl` через `?html` |
| Інтеграція зі Spring | форми, `#fields`, i18n | макроси `spring.ftl`, слабша підтримка форм |

## Тести

```
mvn test
```

45 тестів:

- core 11, persistence 5 — без змін
- web 29:
  - `MailNotificationTest` (3): GreenMail на `localhost:3025`; книга 1840 року → лист з темою, HTML, логотипом,
    підвалом, датою і блоком «Раритетне видання!»; книга 2021 року — без цього блоку; HTML з форми екранується
  - `MailFailureTest` (1): SMTP недоступний → книга збережена, повідомлення «лист не надіслано»
  - `ThymeleafPagesTest` (12), `MvcEndpointsTest` (5), `SpringContextTest` (4), `WebArchitectureTest` (4) — з ЛР6

## Висновки

FreeMarker добре підходить для листів: шаблон рендериться без HTTP-запиту, підтримує умови, цикли й підключення
частин. Spring Boot налаштовує `JavaMailSender` з `spring.mail.*`, тому відправка — кілька рядків з `MimeMessageHelper`.
Пароль SMTP зберігається поза кодом, у змінних середовища, а помилка пошти не заважає зберегти книгу.
