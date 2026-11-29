create table user_account (
    id            uuid         primary key,
    name          varchar(100) not null,
    email         varchar(254) not null,
    password_hash varchar(100) not null,
    created_at    timestamp with time zone not null,
    constraint uq_user_account_email unique (email),
    constraint ck_user_account_email_lower_case check (email = lower(email))
);

create table user_role (
    user_id uuid        not null references user_account (id) on delete cascade,
    role    varchar(20) not null,
    primary key (user_id, role),
    constraint ck_user_role_name check (role in ('CUSTOMER', 'ORGANIZER', 'ADMIN'))
);
