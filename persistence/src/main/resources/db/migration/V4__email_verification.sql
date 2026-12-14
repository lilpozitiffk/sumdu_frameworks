alter table users add column email varchar(255);
alter table users add column enabled boolean default true not null;
alter table users add column verification_token varchar(64);

alter table users add constraint uq_users_email unique (email);
alter table users add constraint uq_users_token unique (verification_token);
