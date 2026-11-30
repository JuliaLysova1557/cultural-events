alter table users add column credential_version bigint not null default 0;

create table password_reset_requests (
    id bigserial primary key,
    user_id bigint not null unique references users(id) on delete cascade,
    requested_at timestamptz not null default current_timestamp
);

drop trigger audit_users on users;
create trigger audit_users
after insert or delete on users
for each row execute function write_business_audit();

create trigger audit_user_access_changes
after update on users
for each row when (old.role_id is distinct from new.role_id or old.enabled is distinct from new.enabled)
execute function write_business_audit();
