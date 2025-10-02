
create schema dbo;

create table dbo.USER (
    user_id serial primary key,
    username varchar(255) unique not null,
    password varchar(255) not null,
    balance integer not null default 0
);

create table dbo.AUTH_TOKEN (
    user_id integer references dbo.USER(user_id) on delete cascade not null,
    token varchar(255) unique not null,
    created_at TIMESTAMP NOT NULL,
    expiry_at TIMESTAMP NOT NULL
);

create table dbo.LOBBY (
    lobby_id serial primary key,
    host_id integer references dbo.USER(user_id) on delete cascade not null,
    description varchar(255) not null,
    number_rounds integer not null,
    max_players integer not null
);

create table dbo.LOBBY_PLAYER
(
    lobby_id integer references dbo.LOBBY (lobby_id) on delete cascade not null,
    player_id integer references dbo.USER (user_id) on delete cascade not null,
    is_host boolean not null,
    is_ready boolean not null
);


create table dbo.MATCH (
    match_id serial primary key,
    lobby_id integer references dbo.LOBBY(lobby_id) on delete cascade not null,
    current_round integer not null,
    winner_id integer references dbo.USER(user_id) on delete cascade
);

create table dbo.ROUND (
    match_id integer references dbo.MATCH(match_id) on delete cascade not null,
    round_number integer not null,
    winner_id integer references dbo.USER(user_id) on delete cascade,
    is_finished boolean not null default false /* Não sei */
);