insert into url_owner (name)
select 'bench-owner-' || lpad(owner_number::text, 4, '0')
from generate_series(1, 1000) as owners(owner_number)
on conflict (name) do nothing;

with generated_urls as (
    select
        i,
        case
            when i % 10 < 8 then 1 + (i % 20)
            else 21 + (i % 980)
        end as owner_number
    from generate_series(1::bigint, :url_count::bigint) as series(i)
)
insert into short_url (code, target_url, owner_id, created_at)
select
    'bench-' || lpad(generated_urls.i::text, 10, '0'),
    'https://example.com/bench/' || generated_urls.i,
    owner.id,
    timestamptz '2022-01-01 00:00:00+00'
        + ((generated_urls.i * 104729) % 157680000) * interval '1 second'
from generated_urls
join url_owner owner
    on owner.name = 'bench-owner-' || lpad(generated_urls.owner_number::text, 4, '0')
on conflict (code) do nothing;

analyze url_owner;
analyze short_url;
