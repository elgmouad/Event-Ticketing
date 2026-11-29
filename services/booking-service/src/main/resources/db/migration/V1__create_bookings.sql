-- Local copy of the event data needed to book. event-service stays the owner of this data.
create table event_replica (
    event_id  uuid         primary key,
    title     varchar(150) not null,
    starts_at timestamp with time zone not null,
    status    varchar(20)  not null
);

-- Command side: the stock. The check constraint is the last protection against overselling (BR-01).
create table category_stock (
    category_id uuid           primary key,
    event_id    uuid           not null references event_replica (event_id),
    name        varchar(60)    not null,
    price       numeric(10, 2) not null,
    currency    varchar(3)     not null,
    capacity    integer        not null,
    reserved    integer        not null default 0,
    constraint ck_category_stock_reserved check (reserved >= 0 and reserved <= capacity)
);

create index ix_category_stock_event on category_stock (event_id);

-- Event store: the history of every booking. Rows are only added, never changed.
create table booking_event (
    booking_id     uuid        not null,
    version        integer     not null,
    type           varchar(40) not null,
    schema_version integer     not null,
    payload        text        not null,
    occurred_at    timestamp with time zone not null,
    -- Two writers cannot both add the same version: this is the optimistic lock of a booking.
    constraint pk_booking_event primary key (booking_id, version)
);

-- Read model of the current state. It can be rebuilt from booking_event.
create table booking_view (
    booking_id    uuid           primary key,
    customer_id   uuid           not null,
    event_id      uuid           not null,
    category_id   uuid           not null,
    event_title   varchar(150)   not null,
    category_name varchar(60)    not null,
    quantity      integer        not null,
    unit_price    numeric(10, 2) not null,
    currency      varchar(3)     not null,
    status        varchar(20)    not null,
    expires_at    timestamp with time zone not null,
    created_at    timestamp with time zone not null,
    version       integer        not null,
    constraint ck_booking_view_quantity check (quantity between 1 and 4)
);

-- BR-04: one active hold per customer, also under concurrent requests.
create unique index uq_one_active_hold on booking_view (customer_id)
    where status in ('HELD', 'PAYMENT_PENDING');
create index ix_booking_view_customer on booking_view (customer_id, created_at desc);

create table idempotency_key (
    customer_id   uuid         not null,
    request_key   varchar(100) not null,
    request_value varchar(200) not null,
    booking_id    uuid         not null,
    created_at    timestamp with time zone not null,
    constraint pk_idempotency_key primary key (customer_id, request_key)
);

-- Messages written in the same transaction as the change. A relay will publish them to Kafka.
create table outbox_message (
    id           uuid        primary key,
    aggregate_id uuid        not null,
    topic        varchar(100) not null,
    type         varchar(40) not null,
    payload      text        not null,
    created_at   timestamp with time zone not null,
    published_at timestamp with time zone
);
