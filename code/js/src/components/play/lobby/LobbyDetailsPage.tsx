import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { lobbiesService } from '../../../services/lobbiesService';
import { LobbyDetailsOutputModel } from '../../../types';
import { ApiError } from '../../../services/api';
import { ProtectedLayout } from '../../layout/ProtectedLayout';
import { useAuth } from '../../../context/AuthContext';
import { useEventListener } from '../../../hooks/useEventListener';
import '../../../styles/LobbyPage.css';


export function LobbyDetailsPage() {
  const { lobbyId } = useParams<{ lobbyId: string }>();
  const navigate = useNavigate();
  const { userId } = useAuth();
  const [lobby, setLobby] = useState<LobbyDetailsOutputModel | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [countdown, setCountdown] = useState<number | null>(null);

  useEffect(() => {
    fetchLobbyDetails();
  }, [lobbyId]);

  // Countdown Logic
  useEffect(() => {
    if (countdown === null) return;

    if (countdown > 0) {
      const timerId = setTimeout(() => {
        setCountdown((prev) => (prev !== null ? prev - 1 : null));
      }, 1000);
      return () => clearTimeout(timerId);
    } else {
      // Redirect using matchId from lobby if available, otherwise fallback to lobbyId
      const redirectId = lobby?.matchId || lobbyId;
      navigate(`/game/${redirectId}`);
    }
  }, [countdown, lobby, lobbyId, navigate]);

  useEventListener(userId, (event) => {
    const currentLobbyId = Number(lobbyId);

    switch (event.type) {
      case "player-joined":
      case "player-left":
        if (event.data.lobbyId === currentLobbyId) {
          setLobby((prev) =>
              prev ? { ...prev, numberOfPlayers: event.data.currentPlayers } : null
          );
        }
        break;

      case "lobby-started":
        if (event.data.lobbyId === currentLobbyId) {
          setLobby((prev) => prev ? { ...prev, isStarted: true, matchId: event.data.matchId } : null);
          setCountdown(5);
        }
        break;

      case "lobby-updated":
        if (event.data.lobbyId === currentLobbyId) {
          setLobby((prev) =>
              prev ? {
                ...prev,
                numberOfPlayers: event.data.currentPlayers,
                isStarted: event.data.isStarted
              } : null
          );
        }
        break;
    }
  });

  const fetchLobbyDetails = async () => {
    try {
      setError(null);
      const data = await lobbiesService.getLobby(Number(lobbyId));
      setLobby(data);
      if (data.isStarted) {
        setCountdown(5);
      }
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError('Failed to load lobby details');
      }
    } finally {
      setLoading(false);
    }
  };

  const handleLeaveLobby = async () => {
    try {
      await lobbiesService.leaveLobby(Number(lobbyId));
      navigate('/play');
    } catch (err) {
      if (err instanceof ApiError) setError(err.message);
      else setError('Failed to leave lobby');
    }
  };

  if (loading) return <ProtectedLayout><div className="status-message">Loading...</div></ProtectedLayout>;
  if (error) return <ProtectedLayout><div className="status-message error">{error}</div></ProtectedLayout>;
  if (!lobby) return <ProtectedLayout><div className="status-message">Lobby not found</div></ProtectedLayout>;

  return (
      <ProtectedLayout>
        <button onClick={() => navigate('/play')} className="back-button">
          ← Back to Lobbies
        </button>
        <div className="lobby-details-container">
          <div className="lobby-details-card">

            <div className="lobby-header">
              <h1>{lobby.name}</h1>
              <p>{lobby.description}</p>
            </div>

            <div className="lobby-stats-grid">
              {/* Rounds Stat */}
              <div className="stat-box stat-rounds">
                <div className="stat-label">Rounds</div>
                <div className="stat-value">{lobby.numberRounds}</div>
              </div>

              {/* Players Stat */}
              <div className="stat-box stat-players">
                <div className="stat-label">Players</div>
                <div className="stat-value">{lobby.numberOfPlayers} / {lobby.maxPlayers}</div>
              </div>

              {/* Status Stat */}
              <div className={`stat-box stat-status ${lobby.isStarted ? 'started' : 'waiting'}`}>
                <div className="stat-label">Status</div>
                <div className="stat-value status">
                  {lobby.isStarted ? '🎮 In Progress' : '⏳ Waiting'}
                </div>
              </div>
            </div>

            {countdown !== null && (
                <div className="lobby-alert-box alert-countdown">
                  🚀 Game starting in {countdown}...
                </div>
            )}

            {!lobby.isStarted && countdown === null && (
                <div className="lobby-alert-box alert-waiting">
                  ⏳ Waiting for more players... Game will start automatically!
                </div>
            )}

            <div className="lobby-actions">
              {countdown === null && (
                  <button onClick={handleLeaveLobby} className="leave-button">
                    🚪 Leave Lobby
                  </button>
              )}
            </div>
          </div>
        </div>
      </ProtectedLayout>
  );
}