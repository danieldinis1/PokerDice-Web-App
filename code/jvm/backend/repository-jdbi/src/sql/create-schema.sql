CREATE SCHEMA IF NOT EXISTS dbo;

create table dbo.USERS(
    id serial primary key,
    username varchar(255) unique not null,
    password varchar(255) not null,
    balance integer not null default 0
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
    winnerId integer references dbo.USERS(id) on delete cascade
);

create table dbo.ROUNDS(
    matchId integer references dbo.MATCHES(id) on delete cascade not null,
    round integer not null,
    winner integer references dbo.USERS(id) on delete cascade,
    bet integer not null default 0,
    is_finished boolean not null default false, /* Não sei */
    primary key (matchId, round)
);

create table dbo.LOBBY_INVITES(
    id serial primary key,
    inviteValidationInfo varchar(255) unique not null,
    inviterId integer references dbo.USERS(id) on delete cascade not null,
    inviteeId integer references dbo.USERS(id) on delete cascade not null,
    lobbyId integer references dbo.LOBBIES(id) on delete cascade not null,
    state varchar(20) not null CHECK (state IN ('pending', 'accepted', 'declined', 'expired')),
    created_at TIMESTAMP NOT NULL
);

create table dbo.HANDS(
    id serial primary key,
    matchId integer not null,
    round integer not null,
    playerId integer references dbo.USERS(id) on delete cascade not null,
    handType varchar(255) not null,
    hand_rank integer not null default 0,
    rolls_remaining integer not null default 3,
    foreign key (matchId, round) references dbo.ROUNDS(matchId, round) on delete cascade
);