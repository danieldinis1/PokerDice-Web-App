// SSE Event types matching backend Event.kt

export interface PlayerJoinedEvent {
  lobbyId: number;
  playerId: number;
  playerUsername: string;
  currentPlayers: number;
  maxPlayers: number;
  timestamp: string;
}

export interface PlayerLeftEvent {
  lobbyId: number;
  playerId: number;
  playerUsername: string;
  currentPlayers: number;
  maxPlayers: number;
  timestamp: string;
}

export interface LobbyCreatedEvent {
  lobbyId: number;
  lobbyName: string;
  description: string;
  maxPlayers: number;
  numberRounds: number;
  creatorId: number;
  creatorUsername: string;
  timestamp: string;
}

export interface LobbyStartedEvent {
  lobbyId: number;
  matchId: number;
  timestamp: string;
}

export interface LobbyUpdatedEvent {
  lobbyId: number;
  currentPlayers: number;
  maxPlayers: number;
  isStarted: boolean;
  timestamp: string;
}

export interface KeepAliveEvent {
  timestamp: string;
}

// Match Events
export interface MatchStartedEvent {
  matchId: number;
  lobbyId: number;
  maxRounds: number;
  players: number[];
  startPlayerId: number;
  timestamp: string;
}

export interface MatchEndedEvent {
  matchId: number;
  lobbyId: number;
  winnerId: number | null;
  timestamp: string;
}

export interface RoundStartedEvent {
  matchId: number;
  roundNumber: number;
  startPlayerId: number;
  currentPlayers: number[];
  timestamp: string;
}

export interface ChangeTurnPlayerEvent {
  matchId: number;
  roundNumber: number;
  nextPlayerId: number;
  timestamp: string;
}

export interface RoundEndedEvent {
  matchId: number;
  roundNumber: number;
  roundWinnerId: number;
  timestamp: string;
}

export interface PlayerLeaveEvent {
  matchId: number;
  playerId: number;
  timestamp: string;
}

export interface PlaceBetEvent {
  matchId: number;
  playerId: number;
  betAmount: number;
  timestamp: string;
}

export interface UpdatePlayerBalanceEvent {
  matchId: number;
  playerId: number;
  oldBalance: number;
  newBalance: number;
  timestamp: string;
}

export interface DiceRolledEvent {
  matchId: number;
  playerId: number;
  diceValues: string[];
  rollsRemaining: number;
  handRank: number;
  timestamp: string;
}

export interface TurnSkippedEvent {
  matchId: number;
  playerId: number;
  timestamp: string;
}

export interface EventHandlers {
  onPlayerJoined?: (event: PlayerJoinedEvent) => void;
  onPlayerLeft?: (event: PlayerLeftEvent) => void;
  onLobbyCreated?: (event: LobbyCreatedEvent) => void;
  onLobbyStarted?: (event: LobbyStartedEvent) => void;
  onLobbyUpdated?: (event: LobbyUpdatedEvent) => void;
  onKeepAlive?: (event: KeepAliveEvent) => void;
  onError?: (error: Event) => void;
}
