-- Determinístico e idempotente: cada link tem um proprietário distinto para expor N+1.
insert into url_owner (name)
select
    'owner-' || i
from generate_series(1, 100) as g(i)
on conflict (name) do nothing;

insert into short_url (code, target_url, owner_id)
select
    'link-' || lpad(i::text, 4, '0'),
    'https://example.com/path/' || i,
    owner.id
from generate_series(1, 100) as g(i)
join url_owner owner on owner.name = 'owner-' || i
on conflict (code) do update
    set target_url = excluded.target_url,
        owner_id = excluded.owner_id;
