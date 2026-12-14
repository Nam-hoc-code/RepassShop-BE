create table identity_users (
    id varchar(36) primary key,
    email varchar(320) not null unique,
    password_hash varchar(255) not null,
    display_name varchar(120) not null,
    phone varchar(30),
    role varchar(20) not null,
    email_verified boolean not null default false,
    failed_login_attempts integer not null default 0,
    locked_until timestamp,
    created_at timestamp not null,
    updated_at timestamp not null
);

create table identity_refresh_tokens (
    id varchar(36) primary key,
    user_id varchar(36) not null,
    token_hash varchar(128) not null unique,
    expires_at timestamp not null,
    revoked boolean not null default false
);

create table identity_contact_verifications (
    id varchar(36) primary key,
    user_id varchar(36) not null,
    contact_type varchar(30) not null,
    contact_value varchar(320) not null,
    code_hash varchar(128) not null,
    expires_at timestamp not null,
    verified_at timestamp
);

create index idx_identity_refresh_tokens_user_id on identity_refresh_tokens(user_id);
create index idx_identity_contact_verifications_user_id on identity_contact_verifications(user_id);
