import { fetchApi } from "./api";
import { Lobby, CreateLobbyInput, LobbyDetailsOutputModel } from "../types";

/**
 * Lobbies Service
 * Handles all lobby-related API operations
 */
export const lobbiesService = {
  /**
   * Get all lobbies
   * GET /api/lobbies
   */
  async getAllLobbies(): Promise<Lobby[]> {
    return fetchApi<Lobby[]>("/lobbies", {
      method: "GET",
    });
  },

  /**
   * Create a new lobby
   * POST /api/lobbies
   */
  async createLobby(input: CreateLobbyInput): Promise<number> {
    const response = await fetchApi<{ id: number }>("/lobbies", {
      method: "POST",
      body: JSON.stringify(input),
    });
    return response.id;
  },

  /**
   * Get lobby details by ID
   * GET /api/lobbies/{id}
   */
  async getLobby(id: number): Promise<LobbyDetailsOutputModel> {
    return fetchApi<LobbyDetailsOutputModel>(`/lobbies/${id}`, {
      method: "GET",
    });
  },

  /**
   * Join a lobby
   * POST /api/lobbies/{id}/join
   */
  async joinLobby(id: number): Promise<void> {
    return fetchApi<void>(`/lobbies/${id}/join`, {
      method: "POST",
    });
  },

  /**
   * Leave a lobby
   * POST /api/lobbies/{id}/leave
   */
  async leaveLobby(id: number): Promise<void> {
    return fetchApi<void>(`/lobbies/${id}/leave`, {
      method: "POST",
    });
  },
};
