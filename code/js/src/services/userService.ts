import {
  UserCreateTokenInputModel,
  UserCreateTokenOutputModel,
  UserInput,
  UserHomeOutputModel,
  UserOutputModel,
} from "../types";
import { fetchApi, getAuthHeaders, ApiError, API_BASE_URL } from "./api";
import { getErrorDescription } from "../errorDescriptions";

/**
 * User Service
 * Handles all user-related API operations (authentication, registration, etc.)
 */
export const userService = {
  /**
   * Register a new user
   * POST /api/users
   */
  async register(input: UserInput): Promise<string> {
    const response = await fetch(`${API_BASE_URL}/users`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
    });

    if (!response.ok) {
      const error = await response
        .json()
        .catch(() => ({ title: "Unknown error" }));
      const errorMessage = error.title
        ? getErrorDescription(error.title)
        : response.statusText;
      throw new ApiError(response.status, errorMessage);
    }

    return response.headers.get("Location") || "";
  },

  /**
   * Login user and get authentication token
   * POST /api/users/token
   */
  async login(
    input: UserCreateTokenInputModel
  ): Promise<UserCreateTokenOutputModel> {
    return fetchApi<UserCreateTokenOutputModel>("/users/token", {
      method: "POST",
      body: JSON.stringify(input),
    });
  },

  /**
   * Logout current user
   * POST /api/logout
   */
  async logout(): Promise<void> {
    return fetchApi<void>("/logout", {
      method: "POST",
      headers: getAuthHeaders(),
    });
  },

  /**
   * Get current user information and statistics
   * GET /api/me
   * Uses token from localStorage automatically
   */
  async getMe(): Promise<UserHomeOutputModel> {
    return fetchApi<UserHomeOutputModel>("/me", {
      headers: getAuthHeaders(),
    });
  },

  /**
   * Get user by ID
   * GET /api/users/{id}
   */
  async getUserById(id: number): Promise<any> {
    return fetchApi<any>(`/users/${id}`, {
      headers: getAuthHeaders(),
    });
  },

  /**
   * Add balance to current user
   * PUT /api/me/balance
   */
  async addBalance(amount: number): Promise<UserOutputModel> {
    return fetchApi<UserOutputModel>("/me/balance", {
      method: "PUT",
      headers: getAuthHeaders(),
      body: JSON.stringify({ amount }),
    });
  },

  async createInvite(): Promise<any> {
    const response = await fetchApi<any>("/invites", {
      method: "POST",
      headers: getAuthHeaders(),
    });
    return response.invite.code;
  },
};