\pset pager off
analyze url_owner;
analyze short_url;

select indexrelname, pg_size_pretty(pg_relation_size(indexrelid)) as index_size
from pg_stat_user_indexes
where relname = 'short_url'
order by indexrelname;

\echo 'Hot owner: bench-owner-0001'
explain (analyze, buffers, format text)
select short_url.id, short_url.code, short_url.created_at, short_url.owner_id,
       url_owner.id, url_owner.name, short_url.target_url
from short_url
join url_owner on url_owner.id = short_url.owner_id
where short_url.owner_id = (
    select id from url_owner where name = 'bench-owner-0001'
)
order by short_url.created_at desc, short_url.id desc
limit 50 offset 0;

\echo 'Long-tail owner: bench-owner-0999'
explain (analyze, buffers, format text)
select short_url.id, short_url.code, short_url.created_at, short_url.owner_id,
       url_owner.id, url_owner.name, short_url.target_url
from short_url
join url_owner on url_owner.id = short_url.owner_id
where short_url.owner_id = (
    select id from url_owner where name = 'bench-owner-0999'
)
order by short_url.created_at desc, short_url.id desc
limit 50 offset 0;
