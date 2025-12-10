import { useParams } from "react-router-dom";
import { useState, useEffect } from 'react';
import { ProtectedLayout } from "../layout/ProtectedLayout";
import { matchesService} from "../../services/matchesService"
import { ApiError } from '../../services/api';
import {HoldInputModel, MatchDetailsOutput, PlayerInfo} from "../../types";

export  function GamePage() {
  const {lobbyId} = useParams();
  const [playerInfo, setPlayerInfo] = useState<PlayerInfo[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [hold, setHold] = useState<HoldInputModel | null>(null);
  const [match,setMatch] = useState<MatchDetailsOutput| null>(null);
  const [currRound, setCurrRound] = useState<number | null>(null);
  const [turn, setTurn] = useState<string | null>(null);


  const handleRoll = async () => {
    try{
      setHold({"values":[1,1,1,1,1]})
      await matchesService.rollDice(Number(lobbyId),Number(currRound),hold!)
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError('Failed to roll dice');
      }
    } 
  }

  const handleSkip = async() =>{
    try {
      await matchesService.skipTurn(Number(lobbyId),Number(currRound));
    }
    catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError('Failed to skip turn');
      }
    } 

  }

  const fetchMatchDetails = async () => {
    try {
      const match = (await matchesService.getMatch(Number(lobbyId)))
      setMatch(match)
      setCurrRound(match.currentRound)
      const playerInfo = await matchesService.getPlayerInfo(Number(lobbyId),match.currentRound);
      setPlayerInfo(playerInfo);
      const currentTurn = await matchesService.getTurn(Number(lobbyId),match.currentRound);
      setTurn(currentTurn.currentPlayer);
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError('Failed to load match details');
      }
    } 
  };

  useEffect(() => {
    fetchMatchDetails();
  }, [lobbyId]);

  if (error) return <ProtectedLayout><div className="status-message error">{error}</div></ProtectedLayout>;
  if (!playerInfo) return <ProtectedLayout><div className="status-message error">Players not found</div></ProtectedLayout>;
    return (
    <ProtectedLayout>
      <div className="flex flex-col items-center py-10 w-full">
        <h2 className="text-gray-600 mb-6">
          Match is running for Lobby #{lobbyId}
          </h2>
          <h3 className= "Player Turn"> Current Player : {turn}</h3>
        <div className="w-full bg-gray-100 border rounded-xl p-6 max-w-4xl mb-10 text-center text-gray-700 text-lg font-medium">
          <h3>Round {Number(currRound)}</h3>
        </div>
        
  <div className="flex flex-col gap-4 w-full max-w-xl">
        {playerInfo.map((p) => (
          <div key={p.id} className="flex items-center justify-between">
            <div className="flex-1 border border-black p-4 rounded-md bg-white text-left font-medium">
              <p className="font-semibold">{p.name}</p>
              <p className="text-gray-700 mt-1">{p.hand ?? "No hand yet"}</p>
            </div>
            <div className="ml-4 bg-gray-100 px-4 py-2 rounded-md border text-gray-700 font-medium">
              {p.handRank ?? "—"}
            </div>
          </div>
        ))}
      </div>

      <h2 className="text-2xl font-semibold mt-10 mb-4">Your Hand</h2>

      <div className="flex gap-4 text-xl font-semibold">
        {playerInfo?.[0]?.hand ?? "No dice rolled"}
      </div>

        <div className="flex gap-8 mt-10">
          <button className="roll-dices-btn" onClick={handleRoll}>
            Roll
          </button>
          <button className="skip-turn-btn" onClick={handleSkip}>
            Skip
          </button>
        </div>
      </div>
    </ProtectedLayout>
  );

}

