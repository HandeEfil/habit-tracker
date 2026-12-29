create table if not exists verification_token (
id uuid primary key default gen_random_uuid() ,
user_id bigint not null,
token_type varchar(50) not null,
token_hash varchar(255) not null,
expires_at timestamp(6) not null,
used_at timestamp(6),
revoked BOOLEAN not null default false,
created_at  timestamp(6) with time zone,
updated_at  timestamp(6) with time zone,
created_by  varchar(255),
updated_by  varchar(255),

constraint uk_vt_token_hash unique (token_hash),
constraint fk_vt_token_user foreign key  (user_id) references users (id)
);
create index idx_vt_user_id on verification_token (user_id);
create index idx_vt_expires_at on verification_token (expires_at);