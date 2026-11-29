create table refresh_token (
    id         uuid        primary key,
    user_id    uuid        not null references user_account (id) on delete cascade,
    family_id  uuid        not null,
    token_hash varchar(64) not null,
    created_at timestamp with time zone not null,
    expires_at timestamp with time zone not null,
    revoked_at timestamp with time zone,
    constraint uq_refresh_token_hash unique (token_hash)
);

create index ix_refresh_token_family on refresh_token (family_id);
