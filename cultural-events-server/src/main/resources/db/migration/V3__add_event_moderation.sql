alter table events drop constraint ck_events_status;

alter table events
    add constraint ck_events_status check (
        status in ('DRAFT', 'SUBMITTED', 'REJECTED', 'PUBLISHED', 'CANCELLED', 'COMPLETED')
    ),
    add column moderation_comment varchar(1000),
    add column moderated_at timestamptz,
    add column moderated_by bigint references users(id);

-- Совместимость с опубликованными записями, созданными до появления модерации.
update events
set moderated_at = updated_at,
    moderated_by = organizer_id
where status = 'PUBLISHED';

alter table events
    add constraint ck_events_moderation_result check (
        (status = 'REJECTED' and moderation_comment is not null and moderated_at is not null and moderated_by is not null)
        or (status = 'PUBLISHED' and moderated_at is not null and moderated_by is not null)
        or status not in ('REJECTED', 'PUBLISHED')
    );

create index ix_events_moderated_by on events(moderated_by);
