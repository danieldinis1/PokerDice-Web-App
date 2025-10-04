
create schema dbo;

create table dbo.USERS (
    id serial primary key,
    username varchar(255) unique not null,
    password varchar(255) not null,
    balance integer not null default 0
);

create table dbo.TOKENS(
    user_id integer references dbo.USERS(id) on delete cascade not null,
    token_validation varchar(255) not null,
    created_at TIMESTAMP NOT NULL,
    last_used_at TIMESTAMP NOT NULL,
    primary key (user_id, token_validation)
);

    create table dbo.LOBBIES (
        id serial primary key,
        host integer references dbo.USERS(id) on delete cascade not null,
        description varchar(255) not null,
        number_rounds integer not null,
        max_players integer not null
    );

create table dbo.LOBBY_PLAYERS
(
    lobby integer references dbo.LOBBIES (id) on delete cascade not null,
    player integer references dbo.USERS (id) on delete cascade not null,
    is_host boolean not null,
    is_ready boolean not null
);


create table dbo.MATCHES (
    id serial primary key,
    lobby integer references dbo.LOBBIES(id) on delete cascade not null,
    current_round integer not null,
    winner_id integer references dbo.USERS(id) on delete cascade
);

create table dbo.ROUNDS (
    match integer references dbo.MATCHES(id) on delete cascade not null,
    round integer not null,
    winner integer references dbo.USERS(id) on delete cascade,
    is_finished boolean not null default false /* Não sei */
);