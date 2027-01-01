create schema shot;

create table shot.shot (
    id                bigint generated always as identity primary key,
    member_id         bigint      not null,
    image_id          bigint      not null unique,
    before_image_id   bigint      unique,
    content           text,
    is_public         boolean     not null,
    created_at        timestamptz not null,
    updated_at        timestamptz not null,

    -- 촬영값. 카메라에 표시된 현지 날짜와 시각이라 시간대가 없다
    taken_date        date,
    taken_time        time,
    camera            text,
    lens              text,
    aperture          double precision,
    shutter_seconds   double precision,
    iso               int,
    focal_length      double precision,
    focal_length_35mm int,
    exposure_bias     double precision,
    white_balance     text check (white_balance in ('AUTO', 'MANUAL')),
    shooting_mode     text check (shooting_mode in ('MANUAL', 'AUTO', 'APERTURE_PRIORITY', 'SHUTTER_PRIORITY')),
    situation         text check (situation in ('LANDSCAPE', 'NIGHT', 'SUNRISE_SUNSET', 'PORTRAIT', 'STREET', 'INDOOR')),

    latitude          double precision check (latitude between -90 and 90),
    longitude         double precision check (longitude between -180 and 180),

    -- 보정값. edit_app에 보이는 숫자 그대로라 앱이 다르면 비교할 수 없다
    unedited          boolean     not null,
    edit_app          text,
    edit_exposure     double precision,
    edit_contrast     double precision,
    edit_highlights   double precision,
    edit_shadows      double precision,
    edit_whites       double precision,
    edit_blacks       double precision,
    edit_temperature  double precision,
    edit_tint         double precision,
    edit_saturation   double precision,
    edit_sharpness    double precision,
    edit_memo         text,

    check ((latitude is null) = (longitude is null))
);

create index on shot.shot (member_id, created_at);
