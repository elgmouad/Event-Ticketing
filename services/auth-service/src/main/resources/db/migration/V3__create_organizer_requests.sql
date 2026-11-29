create table organizer_request (
    id            uuid         primary key,
    user_id       uuid         not null references user_account (id) on delete cascade,
    justification varchar(500) not null,
    status        varchar(20)  not null,
    created_at    timestamp with time zone not null,
    decided_at    timestamp with time zone,
    decided_by    uuid references user_account (id) on delete set null,
    version       bigint       not null,
    constraint ck_organizer_request_status check (status in ('PENDING', 'APPROVED', 'REJECTED'))
);

-- Only one pending request for each customer, also under concurrent requests.
create unique index uq_organizer_request_pending on organizer_request (user_id) where status = 'PENDING';
create index ix_organizer_request_status on organizer_request (status, created_at);
