-- I varchar(n) documentano i limiti ma SQLite non li applica: li controllano le entità.
-- day: data ISO yyyy-mm-dd, null se il task non è schedulato. created_at: millisecondi dall'epoch.
create table task (
    id           integer primary key autoincrement,
    external_id  varchar(64) unique,
    external_url varchar(1000),
    title        varchar(200) not null,
    project      varchar(200),
    day          varchar(10),
    status       varchar(20) not null,
    created_at   bigint not null
);
-- on delete cascade: eliminando un task se ne vanno anche le sue note.
create table progress_note (
    id         integer primary key autoincrement,
    task_id    integer not null references task (id) on delete cascade,
    text       varchar(4000) not null,
    created_at bigint not null
);
