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
