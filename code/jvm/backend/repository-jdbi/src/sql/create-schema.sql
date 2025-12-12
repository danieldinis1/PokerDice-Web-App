CREATE SCHEMA IF NOT EXISTS dbo;

create table dbo.USERS(
    id serial primary key,
    username varchar(255) unique not null,
    password varchar(255) not null,
    balance integer not null default 0,
    totalBets_placed integer not null default 0
);

create table dbo.TOKENS(
    user_id  integer references dbo.USERS(id) on delete cascade not null,
    token_validation varchar(255) unique not null,
    created_at TIMESTAMP not null,
    last_used_at TIMESTAMP not null
);

create table dbo.LOBBIES(
    id serial primary key,
    hostId integer references dbo.USERS(id) on delete cascade not null,
    description varchar(255) not null,
    number_rounds integer not null,
    max_players integer not null,
    number_of_players integer not null default 0,
    is_started boolean not null default false
);

create table dbo.LOBBY_PLAYERS
(
    lobbyId integer references dbo.LOBBIES(id) on delete cascade not null,
    player integer references dbo.USERS(id) on delete cascade not null,
    is_host boolean not null,
    is_ready boolean not null,
    primary key (lobbyId, player)
);


create table dbo.MATCHES(
    id serial primary key,
    lobbyId integer references dbo.LOBBIES(id) on delete cascade not null,
    current_round integer not null,
    max_rounds integer not null,
    winnerId integer references dbo.USERS(id) on delete cascade
);

create table dbo.MATCH_PLAYERS(
    matchId integer references dbo.MATCHES(id) on delete cascade not null,
    playerId integer references dbo.USERS(id) on delete cascade not null,
    coins_won integer not null default 0,
    primary key (matchId, playerId)
);

create table dbo.ROUNDS(
    id serial primary key,
    matchId integer references dbo.MATCHES(id) on delete cascade not null,
    round_number integer not null,
    total_turns integer not null,
    turns_played integer not null default 0,
    winner integer references dbo.USERS(id) on delete cascade,
    bet integer not null default 0,
    is_finished boolean not null default false,
    player_turn varchar(255) not null,
    unique (matchId, round_number)
);

create table dbo.INVITES(
    id serial primary key,
    code varchar(255) unique not null,
    creatorId integer references dbo.USERS(id) on delete cascade not null,
    created_at TIMESTAMP not null,
    expires_at TIMESTAMP not null
);

create table dbo.HANDS(
    id serial primary key,
    matchId integer not null,
    round_number integer not null,
    playerId integer references dbo.USERS(id) on delete cascade not null,
    handType varchar(255) not null,
    hand_rank integer not null default 0,
    rolls_remaining integer not null default 3,
    foreign key (matchId, round_number) references dbo.ROUNDS(matchId, round_number) on delete cascade
);

-- Add match_id column to LOBBIES after MATCHES table is created (to avoid circular dependency)
ALTER TABLE dbo.LOBBIES ADD COLUMN match_id INTEGER REFERENCES dbo.MATCHES(id) ON DELETE SET NULL;