create table roles (
    id bigserial primary key,
    code varchar(32) not null unique,
    name varchar(100) not null
);

create table users (
    id bigserial primary key,
    email varchar(254) not null,
    password_hash varchar(100) not null,
    full_name varchar(200) not null,
    role_id bigint not null references roles(id),
    enabled boolean not null default true,
    created_at timestamptz not null default current_timestamp
);

create unique index uq_users_email_normalized on users (lower(email));

create table categories (
    id bigserial primary key,
    name varchar(120) not null unique,
    description varchar(500),
    active boolean not null default true
);

create table venues (
    id bigserial primary key,
    name varchar(200) not null,
    address varchar(300) not null,
    capacity integer not null check (capacity > 0),
    active boolean not null default true,
    constraint uq_venues_name_address unique (name, address)
);

create table events (
    id bigserial primary key,
    title varchar(200) not null,
    description text not null,
    category_id bigint not null references categories(id),
    organizer_id bigint not null references users(id),
    status varchar(32) not null,
    age_limit integer not null default 0 check (age_limit between 0 and 18),
    created_at timestamptz not null default current_timestamp,
    updated_at timestamptz not null default current_timestamp,
    constraint ck_events_status check (status in ('DRAFT', 'SUBMITTED', 'PUBLISHED', 'CANCELLED', 'COMPLETED'))
);

create table event_sessions (
    id bigserial primary key,
    event_id bigint not null references events(id),
    venue_id bigint not null references venues(id),
    starts_at timestamptz not null,
    ends_at timestamptz not null,
    capacity integer not null check (capacity > 0),
    status varchar(32) not null,
    constraint ck_event_sessions_period check (ends_at > starts_at),
    constraint ck_event_sessions_status check (status in ('SCHEDULED', 'CANCELLED', 'COMPLETED'))
);

create table registrations (
    id bigserial primary key,
    session_id bigint not null references event_sessions(id),
    user_id bigint not null references users(id),
    status varchar(32) not null,
    registered_at timestamptz not null default current_timestamp,
    cancelled_at timestamptz,
    constraint uq_registrations_session_user unique (session_id, user_id),
    constraint ck_registrations_status check (status in ('ACTIVE', 'CANCELLED')),
    constraint ck_registrations_cancelled_at check (
        (status = 'ACTIVE' and cancelled_at is null)
        or (status = 'CANCELLED' and cancelled_at is not null)
    )
);

create index ix_events_category on events(category_id);
create index ix_events_organizer on events(organizer_id);
create index ix_events_status on events(status);
create index ix_event_sessions_event on event_sessions(event_id);
create index ix_event_sessions_venue on event_sessions(venue_id);
create index ix_event_sessions_starts_at on event_sessions(starts_at);
create index ix_registrations_user on registrations(user_id);
create index ix_registrations_session_status on registrations(session_id, status);

