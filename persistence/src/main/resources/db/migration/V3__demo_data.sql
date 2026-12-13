insert into books(title, author, pub_year) values ('Spring in Action', 'Craig Walls', 2022);
insert into books(title, author, pub_year) values ('Spring Boot: Up and Running', 'Mark Heckler', 2021);
insert into books(title, author, pub_year) values ('Java Persistence with Spring Data and Hibernate', 'Catalin Tudose', 2023);
insert into books(title, author, pub_year) values ('Beginning Hibernate 6', 'Joseph B. Ottinger', 2021);
insert into books(title, author, pub_year) values ('Spring Quickly', 'Laurentiu Spilca', 2021);
insert into books(title, author, pub_year) values ('RESTful Java Web Services', 'Bogunuva Mohanram Balachandar', 2017);
insert into books(title, author, pub_year) values ('Spring Boot 3 and Spring Framework 6', 'Christian Ullenboom', 2023);
insert into books(title, author, pub_year) values ('The Full Stack Developer', 'Chris Northwood', 2023);
insert into books(title, author, pub_year) values ('Effective Java', 'Joshua Bloch', 2018);
insert into books(title, author, pub_year) values ('Clean Architecture', 'Robert C. Martin', 2017);
insert into books(title, author, pub_year) values ('Java Concurrency in Practice', 'Brian Goetz', 2006);
insert into books(title, author, pub_year) values ('Head First Design Patterns', 'Eric Freeman', 2020);

insert into users(username, password, role) values ('admin', '$2a$10$4f.bjdKFxC/DlJe3Ow4sLeI.HLpv08ObqXCj0DrI6L2XCDThI6xN6', 'ADMIN');
insert into users(username, password, role) values ('olena', '$2a$10$4f.bjdKFxC/DlJe3Ow4sLeI.HLpv08ObqXCj0DrI6L2XCDThI6xN6', 'USER');
insert into users(username, password, role) values ('taras', '$2a$10$4f.bjdKFxC/DlJe3Ow4sLeI.HLpv08ObqXCj0DrI6L2XCDThI6xN6', 'USER');

insert into comments(book_id, author, text, user_id)
  values (1, 'Olena', 'Great introduction to Spring', (select id from users where username = 'olena'));
insert into comments(book_id, author, text, created_at, user_id)
  values (1, 'Taras', 'Old review', current_timestamp - interval '2' day, (select id from users where username = 'taras'));
insert into comments(book_id, author, text, user_id)
  values (9, 'Olena', 'Must read for every Java developer', (select id from users where username = 'olena'));
