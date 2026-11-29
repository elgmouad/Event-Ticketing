create table event (
    id          uuid          primary key,
    owner_id    uuid          not null,
    title       varchar(150)  not null,
    description varchar(4000),
    type        varchar(20)   not null,
    venue       varchar(200),
    starts_at   timestamp with time zone not null,
    status      varchar(20)   not null,
    version     bigint        not null,
    created_at  timestamp with time zone not null,
    updated_at  timestamp with time zone not null,
    constraint ck_event_type check (type in ('CONFERENCE', 'WORKSHOP', 'CONCERT', 'SPORT', 'OTHER')),
    constraint ck_event_status check (status in ('DRAFT', 'PUBLISHED', 'CANCELLED'))
);

create index ix_event_catalogue on event (status, starts_at);
create index ix_event_owner on event (owner_id);

create table ticket_category (
    id       uuid           primary key,
    event_id uuid           not null references event (id) on delete cascade,
    name     varchar(60)    not null,
    price    numeric(10, 2) not null,
    currency varchar(3)     not null,
    capacity integer        not null,
    constraint ck_ticket_category_price check (price >= 0),
    constraint ck_ticket_category_capacity check (capacity > 0)
);

create index ix_ticket_category_event on ticket_category (event_id);
