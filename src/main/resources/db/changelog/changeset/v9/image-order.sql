alter table images add column sort_order integer not null default 0;
with positions as (
    select id, row_number() over (order by id) - 1 as position from images
)
update images set sort_order = positions.position from positions where images.id = positions.id;
