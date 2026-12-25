create schema common;

create table common.image (
    id         bigint generated always as identity primary key,
    member_id  bigint      not null,
    file_name  text        not null unique,
    size_bytes bigint      not null,
    width      int         not null,
    height     int         not null,
    created_at timestamptz not null,
    used_at    timestamptz
);

create index on common.image (member_id, created_at);
