create table url_owner (
    id         bigserial primary key,
    name       varchar(120) not null unique,
    created_at timestamptz not null default now()
);

create table short_url (
    id         bigserial primary key,
    code       varchar(16)   not null unique,
    target_url varchar(2048) not null,
    owner_id   bigint        not null references url_owner (id),
    created_at timestamptz   not null default now()
);

create index short_url_owner_id_idx on short_url (owner_id);
