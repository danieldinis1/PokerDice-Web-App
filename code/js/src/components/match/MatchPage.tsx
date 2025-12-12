import { useParams, useNavigate } from "react-router-dom";
import { useState, useEffect } from 'react';
import { ProtectedLayout } from "../layout/ProtectedLayout";
import { matchesService} from "../../services/matchesService"
import { ApiError } from '../../services/api';
import { MatchDetailsOutput, PlayerInfo } from "../../types";
import { useAuth } from "../../context/AuthContext";
import { useMatchEventListener } from "../../hooks/useMatchEventListener";
import { getRankName } from "../../utils/rankUtils";
import '../../styles/MatchPage.css';

export  function GamePage() {
  const {lobbyId} = useParams();
  const navigate = useNavigate();
  const { userId } = useAuth();
  const [playerInfo, setPlayerInfo] = useState<PlayerInfo[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [match,setMatch] = useState<MatchDetailsOutput| null>(null);
  const [currRound, setCurrRound] = useState<number | null>(null);
  const [turn, setTurn] = useState<string | null>(null);
  
  // Novo estado para controlar quais dados estão travados
  const [lockedDice, setLockedDice] = useState<boolean[]>([false, false, false, false, false]);

  // SSE para atualizações em tempo real do match
  useMatchEventListener(lobbyId, (event) => {
    console.log("Match event received:", event.type, event.data);
    const currentMatchId = Number(lobbyId);
    
    switch (event.type) {
      case "dice-rolled":
        if (event.data.matchId === currentMatchId) {
          // Debug: verificar o que está chegando
          console.log("Dice rolled event data:", {
            playerId: event.data.playerId,
            diceValues: event.data.diceValues,
            handRank: event.data.handRank,
            handRankName: getRankName(event.data.handRank)
          });
          
          // Atualizar mão e rank do jogador que rolou os dados
          setPlayerInfo((prev) => {
            if (!prev) return prev;
            const updated = prev.map(player => 
              player.id === event.data.playerId
                ? { 
                    ...player, 
                    hand: event.data.diceValues.join(', '),
                    handRank: getRankName(event.data.handRank)
                  }
                : player
            );
            console.log("Updated playerInfo:", updated);
            return updated;
          });
        }
        break;

      case "turn-skipped":
        if (event.data.matchId === currentMatchId) {
          console.log(`Player ${event.data.playerId} skipped turn`);
        }
        break;

      case "change-turn-player":
        if (event.data.matchId === currentMatchId) {
          // Atualizar o turno do jogador diretamente
          setPlayerInfo((prev) => {
            if (!prev) return prev;
            const nextPlayer = prev.find(p => p.id === event.data.nextPlayerId);
            if (nextPlayer) {
              setTurn(nextPlayer.name);
            }
            return prev;
          });
        }
        break;

      case "round-started":
        if (event.data.matchId === currentMatchId) {
          setCurrRound(event.data.roundNumber);
          // Limpar as mãos dos jogadores para a nova rodada
          setPlayerInfo((prev) => {
            if (!prev) return prev;
            return prev.map(player => ({
              ...player,
              hand: '',
              handRank: ''
            }));
          });
          // Definir o jogador inicial
          const startPlayer = playerInfo?.find(p => p.id === event.data.startPlayerId);
          if (startPlayer) {
            setTurn(startPlayer.name);
          }
        }
        break;

      case "round-ended":
        if (event.data.matchId === currentMatchId) {
          // Rodada terminou - esperar 2 segundos para todos verem as mãos
          console.log(`Round ${event.data.roundNumber} ended. Winner: ${event.data.roundWinnerId}`);
          setTimeout(() => {
            // Limpar as mãos após 2 segundos
            setPlayerInfo((prev) => {
              if (!prev) return prev;
              return prev.map(player => ({
                ...player,
                hand: '',
                handRank: ''
              }));
            });
          }, 2000);
        }
        break;

      case "match-ended":
        if (event.data.matchId === currentMatchId) {
          // Match terminou - redirecionar ou mostrar resultado
          const winnerName = playerInfo?.find(p => p.id === event.data.winnerId)?.name;
          alert(winnerName ? `Match ended! Winner: ${winnerName}` : "Match ended in a draw!");
          navigate('/play');
        }
        break;

      case "player-leave":
        if (event.data.matchId === currentMatchId) {
          // Verificar se é o próprio jogador que foi removido
          if (event.data.playerId === Number(userId)) {
            // Foi kickado (provavelmente por falta de balance)
            alert("You have been removed from the match ");
            navigate('/play');
          } else {
            // Outro jogador saiu - remover da lista
            setPlayerInfo((prev) => {
              if (!prev) return prev;
              return prev.filter(player => player.id !== event.data.playerId);
            });
          }
        }
        break;

      case "update-player-balance":
        if (event.data.matchId === currentMatchId) {
          // Atualização de saldo - pode adicionar indicador visual se necessário
          console.log(`Player ${event.data.playerId} balance: ${event.data.oldBalance} → ${event.data.newBalance}`);
        }
        break;
    }
  });

  // Toggle lock de um dado
  const toggleLock = (index: number) => {
    setLockedDice(prev => {
      const newLocked = [...prev];
      newLocked[index] = !newLocked[index];
      return newLocked;
    });
  };

  // Resetar locks após cada roll
  const resetLocks = () => {
    setLockedDice([false, false, false, false, false]);
  };

  // Converter para o formato do backend (locked = 0, unlocked = 1)
  const getHoldValues = (): number[] => {
    return lockedDice.map(locked => locked ? 0 : 1);
  };

  const handleRoll = async () => {
    try{
      const holdValues = getHoldValues();
      await matchesService.rollDice(Number(lobbyId), Number(currRound), { values: holdValues });
      
      // Resetar locks após o roll
      resetLocks();
      
      // SSE vai atualizar automaticamente com o evento dice-rolled
    } catch (err) {
      if (err instanceof ApiError) {
        // Mostrar erro como alert para não perder a conexão SSE
        alert(err.message);
      } else {
        alert('Failed to roll dice');
      }
    } 
  }

  const handleSkip = async() =>{
    try {
      await matchesService.skipTurn(Number(lobbyId),Number(currRound));
    }
    catch (err) {
      if (err instanceof ApiError) {
        // Mostrar erro como alert para não perder a conexão SSE
        alert(err.message);
      } else {
        alert('Failed to skip turn');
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
              <>
                <div className="dice-display">
                  {currentPlayer.hand.split(',').map((die, idx) => (
                    <div 
                      key={idx} 
                      className={`dice ${lockedDice[idx] ? 'dice-locked' : ''}`}
                      onClick={() => toggleLock(idx)}
                      title={lockedDice[idx] ? "Click to unlock (will roll)" : "Click to lock (won't roll)"}
                    >
                      {die.trim()}
                      {lockedDice[idx] && <span className="lock-icon">🔒</span>}
                    </div>
                  ))}
                </div>
                <p className="dice-hint">
                  💡 {lockedDice.some(l => l) 
                    ? "Locked dice (🔒) won't roll. Click to unlock." 
                    : "Click dice to lock them before rolling again."}
                </p>
              </>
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
            {currentPlayer?.hand && (
              <button className="poker-btn skip-btn" onClick={handleSkip}>
                ⏭️ Skip Turn
              </button>
            )}
          </div>
        </div>
      </div>
    </ProtectedLayout>
  );
}

