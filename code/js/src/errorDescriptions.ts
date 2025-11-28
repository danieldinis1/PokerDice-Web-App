// Error descriptions mapping from /docs/problems/api-problems.json
export const errorDescriptions: Record<string, string> = {
  "insecure-password":
    "The provided password does not meet the minimum security requirements. Password must be at least 5 characters long.",
  "user-or-password-are-invalid":
    "The provided username or password is incorrect. Please check your credentials and try again.",
  "user-not-found":
    "The requested user does not exist in the system.",
  "invalid-number-of-rounds":
    "The number of rounds must be a positive integer between 1 and a reasonable maximum (e.g., 10).",
  "invalid-max-players":
    "The maximum number of players must be between 2 and a reasonable limit (e.g., 8).",
  "lobby-not-found":
    "The requested lobby does not exist or has been deleted.",
  "lobby-full":
    "The lobby has reached its maximum capacity and cannot accept more players.",
  "lobby-game-in-progress":
    "The game in this lobby has already started. You cannot join or leave while a game is in progress.",
  "player-already-in-lobby":
    "You are already a member of this lobby.",
  "player-not-in-lobby":
    "You are not a member of this lobby and therefore cannot leave it.",
  "invalid-invite-code":
    "The provided invite code is invalid or does not exist.",
  "invite-expired":
    "The invite code has expired and can no longer be used to create an account.",
  "invalid-request-content":
    "The request body contains invalid or malformed data. Please check the request format and try again.",
  "invalid-max-rounds":
    "The maximum number of rounds must be a positive integer within an acceptable range.",
  "match-not-found":
    "The requested match does not exist or has been deleted.",
  "round-not-found":
    "The specified round does not exist in this match.",
  "player-not-found":
    "The specified player does not exist in the system.",
  "not-player-turn":
    "It is not your turn to play. Please wait for your turn.",
  "hand-not-found":
    "The player's hand for this round does not exist or has not been created yet.",
  "no-rolls-remaining":
    "You have used all available rolls for this turn. You cannot roll the dice again.",
  "invalid-match-or-round-number":
    "The provided match ID or round number is not a valid integer.",
  "player-not-in-match":
    "You are not a participant in this match and therefore cannot perform this action.",
  "insufficient-balance":
    "You do not have enough coins in your balance to join this lobby or continue playing.",
  "insufficient-players":
    "The lobby does not have enough players to start a match. At least 2 players are required.",
  "round-already-finished":
    "This round has already been completed. No further actions can be taken on a finished round.",
};

export function getErrorDescription(errorType: string): string {
  return errorDescriptions[errorType] || errorType;
}