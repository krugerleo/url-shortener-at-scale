-- Determinístico e idempotente: 1000 linhas, mesmos valores em qualquer máquina.
insert into lab_item (code, label, payload)
select
    'item-' || lpad(i::text, 5, '0'),
    'Item ' || i,
    jsonb_build_object('bucket', i % 10, 'score', (i * 37) % 1000)
from generate_series(1, 1000) as g(i)
on conflict (code) do update
    set label   = excluded.label,
        payload = excluded.payload;
