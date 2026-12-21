-- Tabela neutra do template; cada POC troca ou acrescenta as suas.
create table lab_item (
    id         bigserial primary key,
    code       text        not null unique,
    label      text        not null,
    payload    jsonb       not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

create index lab_item_created_at_idx on lab_item (created_at);
