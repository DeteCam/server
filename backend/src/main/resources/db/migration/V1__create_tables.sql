-- 1차의 표 7개. 열 이름은 docs의 specs/001-server-cloud/spec.md 6절과 같다.
-- MAC 원본, CSI, 좌석 배치도를 넣을 열은 만들지 않는다(NFR-1, R10).
-- 이미 돌린 파일은 고치지 않는다. 표를 바꿀 때는 V2__... 파일을 새로 만든다.

create table app_user (
    id            uuid primary key,
    email         text not null unique,
    password_hash text not null,
    role          text not null check (role in ('admin', 'inspector'))
);

create table receiver (
    id       bigint generated always as identity primary key,
    serial   text not null unique,
    hw_rev   text,                       -- 관리자가 적는다
    firmware jsonb not null              -- {"daemon": ..., "pico": ...}
);

create table room (
    id    bigint generated always as identity primary key,
    name  text not null,                 -- 사용자가 앱에서 적는다
    space text not null check (space in ('exam', 'lodging', 'toilet', 'changing', 'bath')),
    size  double precision[] not null,   -- 가로, 세로, 높이(m)
    unique (name, space, size)           -- 같은 요청이 두 번 와도 방은 하나다
);

create table inspection (
    id             uuid primary key,     -- 폰이 만든 inspection_id
    room_id        bigint not null references room,
    user_id        uuid not null references app_user,
    receiver_id    bigint not null references receiver,
    model          jsonb,                -- 판별 모델을 받은 적이 없는 수신기면 비어 있다
    calibration    jsonb not null,
    outline_s3_key text,                 -- 방 윤곽 파일의 이름
    started_at     timestamptz not null, -- 폰이 보낸 phone_time_ms
    ended_at       timestamptz,
    bands          text[] not null,      -- 잰 기기의 band를 모은 것
    status         text not null check (status in ('open', 'done', 'aborted'))
);
create index on inspection (room_id);
create index on inspection (user_id);

create table spot (
    id            bigint generated always as identity primary key,
    inspection_id uuid not null references inspection,
    seq           integer not null,
    x             double precision not null,
    y             double precision not null,
    z             double precision not null,
    yaw           double precision not null,
    pitch         double precision not null,
    roll          double precision not null,
    pose_error    jsonb not null,
    kind          text not null check (kind in ('furniture', 'wall_mount')),
    surface       text not null check (surface in ('dielectric', 'metal')),
    unique (inspection_id, seq)
);

create table device_obs (
    id            bigint generated always as identity primary key,
    inspection_id uuid not null references inspection,
    device_id     integer not null,      -- 이 점검 안에서만 쓰는 번호
    band          text not null check (band in ('2.4', '5')),
    channel       integer not null,
    oui           text not null check (oui ~ '^[0-9a-f]{2}(:[0-9a-f]{2}){2}$'),
    mac_hash      text not null check (mac_hash ~ '^[0-9a-f]{16}$'),
    pps           double precision not null,
    features      jsonb not null,
    camera_prob   double precision not null,
    judged        text not null check (judged in ('camera', 'unsure', 'other')),
    reasons       jsonb not null,
    csi_available boolean not null,
    measurements  jsonb not null,        -- 자리마다 잰 결과. 실패한 측정도 있다
    unique (inspection_id, device_id)
);

create table estimate (
    id            bigint generated always as identity primary key,
    device_obs_id bigint not null unique references device_obs,
    x             double precision not null,
    y             double precision not null,
    z             double precision not null,
    azimuth       double precision not null,
    elevation     double precision not null,
    from_spot     integer not null,
    zone          jsonb not null,
    map_spread_m  double precision not null,
    confidence    text not null check (confidence in ('high', 'low')),
    suspect_desks jsonb not null,
    method_ver    text not null,
    -- 사용자가 확인한 결과: 찾음, 아님, 모름. 나중에 finding 표로 나눈다
    confirmed     text check (confirmed in ('found', 'not_found', 'unknown')),
    found_xyz     double precision[],
    note          text
);
