create schema member;

create table member.member (
    id         uuid primary key,
    nickname   text,
    role       text        not null check (role in ('USER', 'ADMIN')),
    created_at timestamptz not null default now()
);
