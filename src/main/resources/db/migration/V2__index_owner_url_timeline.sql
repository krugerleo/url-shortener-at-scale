drop index short_url_owner_id_idx;

create index short_url_owner_created_id_idx
    on short_url (owner_id, created_at desc, id desc);
