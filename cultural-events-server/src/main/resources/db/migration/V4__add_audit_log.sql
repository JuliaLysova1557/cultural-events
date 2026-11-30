create table audit_log (
    id bigserial primary key,
    related_user_id bigint references users(id) on delete set null,
    action varchar(64) not null,
    entity_type varchar(64) not null,
    entity_id bigint,
    details jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default current_timestamp
);

create index ix_audit_log_created_at on audit_log(created_at desc);
create index ix_audit_log_action on audit_log(action);
create index ix_audit_log_entity on audit_log(entity_type, entity_id);

create or replace function write_business_audit() returns trigger
language plpgsql
as $$
declare
    row_data jsonb;
    old_data jsonb;
    audit_action varchar(64);
    entity_name varchar(64);
    entity_key bigint;
    related_user bigint;
    audit_details jsonb;
begin
    row_data := case when tg_op = 'DELETE' then to_jsonb(old) else to_jsonb(new) end;
    old_data := case when tg_op = 'INSERT' then '{}'::jsonb else to_jsonb(old) end;
    entity_name := upper(tg_table_name);
    entity_key := (row_data ->> 'id')::bigint;
    audit_action := tg_op;
    audit_details := jsonb_build_object('operation', tg_op);

    if tg_table_name = 'events' then
        related_user := coalesce((row_data ->> 'moderated_by')::bigint, (row_data ->> 'organizer_id')::bigint);
        if tg_op = 'INSERT' then
            audit_action := 'EVENT_CREATED';
        elsif tg_op = 'DELETE' then
            audit_action := 'EVENT_DELETED';
        elsif row_data ->> 'status' is distinct from old_data ->> 'status' then
            audit_action := 'EVENT_' || (row_data ->> 'status');
        else
            audit_action := 'EVENT_UPDATED';
        end if;
        audit_details := jsonb_build_object(
            'title', row_data ->> 'title',
            'oldStatus', old_data ->> 'status',
            'newStatus', row_data ->> 'status'
        );
    elsif tg_table_name = 'event_sessions' then
        select organizer_id into related_user from events where id = (row_data ->> 'event_id')::bigint;
        audit_action := 'SESSION_' || tg_op;
        audit_details := jsonb_build_object(
            'eventId', (row_data ->> 'event_id')::bigint,
            'startsAt', row_data ->> 'starts_at'
        );
    elsif tg_table_name = 'registrations' then
        related_user := (row_data ->> 'user_id')::bigint;
        if tg_op = 'INSERT' then
            audit_action := 'REGISTRATION_CREATED';
        elsif row_data ->> 'status' = 'CANCELLED' then
            audit_action := 'REGISTRATION_CANCELLED';
        else
            audit_action := 'REGISTRATION_REACTIVATED';
        end if;
        audit_details := jsonb_build_object(
            'sessionId', (row_data ->> 'session_id')::bigint,
            'oldStatus', old_data ->> 'status',
            'newStatus', row_data ->> 'status'
        );
    elsif tg_table_name = 'users' then
        related_user := case when tg_op = 'DELETE' then null else entity_key end;
        if tg_op = 'INSERT' then
            audit_action := 'USER_REGISTERED';
        elsif tg_op = 'DELETE' then
            audit_action := 'USER_DELETED';
        else
            audit_action := 'USER_ACCESS_CHANGED';
        end if;
        audit_details := jsonb_build_object(
            'email', row_data ->> 'email',
            'oldRoleId', old_data ->> 'role_id',
            'newRoleId', row_data ->> 'role_id',
            'oldEnabled', old_data ->> 'enabled',
            'newEnabled', row_data ->> 'enabled'
        );
    end if;

    insert into audit_log(related_user_id, action, entity_type, entity_id, details)
    values (related_user, audit_action, entity_name, entity_key, audit_details);

    return case when tg_op = 'DELETE' then old else new end;
end;
$$;

create trigger audit_users
after insert or update or delete on users
for each row execute function write_business_audit();

create trigger audit_events
after insert or update or delete on events
for each row execute function write_business_audit();

create trigger audit_event_sessions
after insert or update or delete on event_sessions
for each row execute function write_business_audit();

create trigger audit_registrations
after insert or update or delete on registrations
for each row execute function write_business_audit();
