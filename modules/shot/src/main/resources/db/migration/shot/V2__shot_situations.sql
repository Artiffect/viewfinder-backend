alter table shot.shot add column situations varchar[] not null default '{}'
    check (situations <@ array ['PORTRAIT', 'LANDSCAPE', 'NIGHT', 'SUNRISE_SUNSET', 'WATER', 'STREET', 'FOOD', 'INDOOR', 'ANIMAL', 'PLANT']::varchar[]);

update shot.shot set situations = array [situation] where situation is not null;

alter table shot.shot drop column situation;

-- 피드는 공개 기록만 최신순으로 읽는다
create index on shot.shot (id) where is_public;
