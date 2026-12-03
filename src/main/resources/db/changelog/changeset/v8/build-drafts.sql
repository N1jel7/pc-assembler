alter table builds add column status varchar(16) not null default 'DRAFT'
    check (status in ('DRAFT', 'READY'));
alter table builds add column draft_key varchar(36);
create unique index builds_draft_key_idx on builds(owner_id, draft_key);
-- Previously published builds remain visible; every new publication is validated.
update builds set status = 'READY' where visibility = 'PUBLIC';
