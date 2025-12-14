// User Types - based on backend models

// User model (from domain)
export interface User {
  id: number;
  username: string;
  balance: number;
  totalBetsPlaced: number;
}

// GET /api/users/{id} - User Output
export interface UserOutputModel {
  username: string;
  balance: number;
}

// GET /api/me - User Home Output
export interface UserHomeOutputModel {
  id: number;
  username: string;
  balance: number;
  totalBetsPlaced: number;
  matchesPlayed: number;
}

// POST /api/users - Register
export interface UserInput {
  name: string;
  password: string;
  inviteCode?: string;
}

// POST /api/users/token - Login Input
export interface UserCreateTokenInputModel {
  username: string;
  password: string;
}

// POST /api/users/token - Login Output
export interface UserCreateTokenOutputModel {
  token: string;
}

// Lobby Types - based on backend models

// GET /api/lobbies - Lobby list item
export interface Lobby {
  id: number;
  name: string;
  description: string;
  numberRounds: number;
  maxPlayers: number;
  numberOfPlayers: number;
  isStarted: boolean;
  matchId?: number | null;
  playerIds: number[];
}

// POST /api/lobbies - Create lobby input
export interface CreateLobbyInput {
  description: string;
  numberRounds: number;
  maxPlayers: number;
}

// GET /api/lobbies/{id} - Lobby details output
export interface LobbyDetailsOutputModel {
  id: number;
  name: string;
  description: string;
  numberRounds: number;
  maxPlayers: number;
  numberOfPlayers: number;
  players: string[];
  isStarted: boolean;
  matchId?: number | null;
}

export interface MatchDetailsOutput{
  currentRound: number
  id: number,
  lobbyId: number,
  maxRounds: number,
  winnerId: number
}

export interface PlayerInfo{
  id: number, 
  name: string,
  hand: string,
  handRank: string
}

export interface CreateMatchInput{
  lobbyId: number,
  maxRounds: number,
}

export interface GameHand{
  id : number,
  matchId : number,
  roundNumber: number,
  playerId: number,
  handType: string,
  handRank: number,
  rollsRemaining: number
}

export interface HoldInputModel{
  values: number[]
}

export interface PlayerTurn{
  currentPlayer: string,
  nextPlayer: string,
  allPlayers: string[],
  isFinished: boolean
}

