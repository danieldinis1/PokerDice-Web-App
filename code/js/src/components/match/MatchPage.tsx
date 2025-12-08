import { useParams } from "react-router-dom";
import { useState, useEffect } from 'react';
import { ProtectedLayout } from "../layout/ProtectedLayout";
import { matchesService} from "../../services/matchesService"
import { ApiError } from '../../services/api';
import { MatchDetailsOutput,GameHand} from "../../types";

export  function GamePage() {
  const {lobbyId,roundId} = useParams();
  const [match, setMatch] = useState<MatchDetailsOutput | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [hands,setHands] = useState<GameHand[] | null >(null);


  const handleRoll = async () => {}

  const handleSkip = async() =>{
    try {
      await matchesService.skipTurn(Number(lobbyId),Number(roundId));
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
    setHands(null)
    setMatch(null);
    try {
      const data = await matchesService.getMatch(Number(lobbyId));
      const allHands = await matchesService.getHands(Number(lobbyId),Number(roundId))
      setMatch(data);
      setHands(allHands);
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
  if (!match) return <ProtectedLayout><div className="status-message">Match not found</div></ProtectedLayout>;
  if (!hands) return <ProtectedLayout><div className="status-message">Hands not found</div></ProtectedLayout>;
    return (
    <ProtectedLayout>
      <div className="flex flex-col items-center py-10 w-full">
        <p className="text-gray-600 mb-6">
          Match is running for Lobby #{lobbyId}
          </p>
        <div className="w-full bg-gray-100 border rounded-xl p-6 max-w-4xl mb-10 text-center text-gray-700 text-lg font-medium">
          <p>Round {Number(roundId)}</p>
        </div>
        
        <div className="flex flex-col gap-4 w-full max-w-xl">
      
            <div className="flex items-center justify-between">
              <div className="flex-1 border border-black p-4 rounded-md bg-white text-left font-medium">
                <p>Name: Batata</p>
                
              </div>
              <div className="ml-4 bg-gray-100 px-4 py-2 rounded-md border text-gray-700 font-medium">
                Rank Flush
              </div>
            </div>
          
        </div>


        <h2 className="text-2xl font-semibold mt-6 mb-4">Your Hand</h2>
        <div className="flex gap-4">
          1,1,1,1,1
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

