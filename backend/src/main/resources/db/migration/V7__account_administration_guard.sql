create table account_administration_guard (
    id integer primary key check (id = 1)
);

insert into account_administration_guard (id) values (1);
