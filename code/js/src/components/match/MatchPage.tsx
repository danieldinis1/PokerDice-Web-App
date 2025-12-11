import { useParams } from "react-router-dom";
import { useState, useEffect } from 'react';
import { ProtectedLayout } from "../layout/ProtectedLayout";
import { matchesService} from "../../services/matchesService"
import { ApiError } from '../../services/api';
import {HoldInputModel, MatchDetailsOutput, PlayerInfo} from "../../types";
import { useAuth } from "../../context/AuthContext";
import '../../styles/MatchPage.css';

export  function GamePage() {
  const {lobbyId} = useParams();
  const { userId } = useAuth();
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

  if (error) return <ProtectedLayout><div className="match-status-message" style={{color: '#fca5a5'}}>Error: {error}</div></ProtectedLayout>;
  if (!playerInfo) return <ProtectedLayout><div className="match-status-message">Loading players...</div></ProtectedLayout>;
  
  // Find current player's data using userId from auth token
  const currentPlayer = playerInfo.find(p => p.id === Number(userId));
    
  return (
    <ProtectedLayout>
      <div className="match-wrapper">
        <div className="match-container">
          {/* Header with Round Info */}
          <div className="match-header">
            <h2>🎲 Poker Dice Match 🎲</h2>
            <div className="match-info-group">
              <span className="lobby-badge">Lobby #{lobbyId}</span>
              <span className="round-badge">Round {currRound}/{match?.maxRounds || '?'}</span>
            </div>
          </div>

          {/* Current Player Turn */}
          <div className="current-player-banner">
            🎯 Current Turn: {turn || 'Loading...'}
          </div>

          {/* Players Section */}
          <div className="players-section">
            <div className="players-grid">
              {playerInfo.map((p) => (
                <div key={p.id} className="player-card">
                  <div className="player-info">
                    <span className="player-name">👤 {p.name}</span>
                    {p.handRank && <span className="player-rank">{p.handRank}</span>}
                  </div>
                  <div className="player-hand-text">
                    {p.hand || "Waiting for roll..."}
                  </div>
                </div>
              ))}
            </div>
          </div>

          {/* Your Hand */}
          <div className="your-hand-section">
            <h2>🎴 Your Hand</h2>
            {currentPlayer?.hand ? (
              <div className="dice-display">
                {currentPlayer.hand.split(',').map((die, idx) => (
                  <div key={idx} className="dice">
                    {die.trim()}
                  </div>
                ))}
              </div>
            ) : (
              <div className="no-hand-message">
                No dice rolled yet - click Roll to play!
              </div>
            )}
          </div>

          {/* Action Buttons */}
          <div className="match-actions">
            <button className="poker-btn roll-btn" onClick={handleRoll}>
              🎲 Roll Dice
            </button>
            <button className="poker-btn skip-btn" onClick={handleSkip}>
              ⏭️ Skip Turn
            </button>
          </div>
        </div>
      </div>
    </ProtectedLayout>
  );
}

