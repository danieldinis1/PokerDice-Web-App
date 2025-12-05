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
  creatorUsername: string;
  timestamp: string;
}

export interface LobbyStartedEvent {
  lobbyId: number;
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

export interface EventHandlers {
  onPlayerJoined?: (event: PlayerJoinedEvent) => void;
  onPlayerLeft?: (event: PlayerLeftEvent) => void;
  onLobbyCreated?: (event: LobbyCreatedEvent) => void;
  onLobbyStarted?: (event: LobbyStartedEvent) => void;
  onLobbyUpdated?: (event: LobbyUpdatedEvent) => void;
  onKeepAlive?: (event: KeepAliveEvent) => void;
  onError?: (error: Event) => void;
}
