import { fetchApi, getAuthHeaders } from "./api";
import { MatchDetailsOutput, CreateMatchInput,GameHand,HoldInputModel,PlayerInfo, PlayerTurn } from "../types";

export const matchesService = {
  /**
   * Create a new match
   * POST /api/matches
   */
async createMatch(input: CreateMatchInput):Promise<MatchDetailsOutput>{
    return fetchApi<MatchDetailsOutput>("/matches",{
        method : "POST",
        headers: getAuthHeaders(),
        body: JSON.stringify(input),
    });
},
  /**
   * Get match details by ID
   * GET /api/matches/{id}
   */
async getMatch(id: number):Promise<MatchDetailsOutput>{
    return fetchApi<MatchDetailsOutput>(`/matches/${id}`,{
        method: "GET",
        headers: getAuthHeaders()
    });
},
  /**
   * Roll dice
   * POST /api/matches/{id}/rounds/{id}/roll
   */
async rollDice(id: number,roundId: number,hold: HoldInputModel):Promise<GameHand>{
    return fetchApi<GameHand>(`/matches/${id}/rounds/${roundId}/roll`,{
        method: "POST",
        headers: getAuthHeaders(),
        body: JSON.stringify(hold.values)
    });
},


async getHands(id:number,roundId: number):Promise<GameHand []>{
    return fetchApi<GameHand []>(`/matches/${id}/rounds/${roundId}/hands`,{
        method: "GET",
        headers: getAuthHeaders()
    });
},
  /**
   * Skip round turn
   * POST /api/matches/{id}/rounds/{id}/skip
   */
async skipTurn(id:number,roundId: number):Promise<string>{
    return fetchApi<string>(`/matches/${id}/rounds/${roundId}/skip`,{
    method: "POST",
    headers: getAuthHeaders()
});
},
  /**
   * Get round turn
   * GET /api/matches/{id}/rounds/{id}/turn
   */
async getTurn(id:number,roundId:number):Promise<PlayerTurn>{
    return fetchApi<PlayerTurn>(`/matches/${id}/rounds/${roundId}/turn`,{
        method: "GET",
        headers: getAuthHeaders()
    })
},
  /**
   * Get round turn
   * GET /api/matches/{id}/players
   */
async getPlayerInfo(id: number,roundId:number):Promise<PlayerInfo[]>{
    return fetchApi<PlayerInfo[]>(`/matches/${id}/rounds/${roundId}/players`,{
        method: "GET",
        headers: getAuthHeaders()
    })
}


};