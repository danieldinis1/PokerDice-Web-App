import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { lobbiesService } from '../../../services/lobbiesService';
import { LobbyDetailsOutputModel } from '../../../types';
import { ApiError } from '../../../services/api';
import { ProtectedLayout } from '../../layout/ProtectedLayout';
import { useAuth } from '../../../context/AuthContext';
import { useEventListener } from '../../../hooks/useEventListener';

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
      navigate(`/game/${lobbyId}`);
    }
  }, [countdown, lobbyId, navigate]);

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
          setLobby((prev) => prev ? { ...prev, isStarted: true } : null);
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

  if (loading) return <ProtectedLayout><div style={{textAlign: 'center', padding: '2rem'}}>Loading...</div></ProtectedLayout>;
  if (error) return <ProtectedLayout><div style={{textAlign: 'center', padding: '2rem', color: 'red'}}>{error}</div></ProtectedLayout>;
  if (!lobby) return <ProtectedLayout><div style={{textAlign: 'center', padding: '2rem'}}>Lobby not found</div></ProtectedLayout>;

  return (
      <ProtectedLayout>
        <div style={{ padding: '2rem', maxWidth: '900px', margin: '0 auto' }}>
          <div style={{ background: 'white', padding: '2.5rem', borderRadius: '12px', boxShadow: '0 4px 12px rgba(0,0,0,0.1)' }}>

            <div style={{ marginBottom: '2rem', borderBottom: '2px solid #f0f0f0', paddingBottom: '1.5rem' }}>
              <h1 style={{ margin: '0 0 0.5rem 0', fontSize: '2rem', color: '#333' }}>{lobby.name}</h1>
              <p style={{ color: '#666', margin: 0, fontSize: '1rem' }}>{lobby.description}</p>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '1.5rem', marginBottom: '2.5rem' }}>
              <div style={{ padding: '1.5rem', background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)', borderRadius: '12px', color: 'white' }}>
                <div style={{ fontSize: '0.875rem', opacity: 0.9, marginBottom: '0.5rem' }}>Rounds</div>
                <div style={{ fontSize: '2rem', fontWeight: 'bold' }}>{lobby.numberRounds}</div>
              </div>
              <div style={{ padding: '1.5rem', background: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)', borderRadius: '12px', color: 'white' }}>
                <div style={{ fontSize: '0.875rem', opacity: 0.9, marginBottom: '0.5rem' }}>Players</div>
                <div style={{ fontSize: '2rem', fontWeight: 'bold' }}>{lobby.numberOfPlayers} / {lobby.maxPlayers}</div>
              </div>
              <div style={{ padding: '1.5rem', background: lobby.isStarted ? 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)' : 'linear-gradient(135deg, #30cfd0 0%, #330867 100%)', borderRadius: '12px', color: 'white' }}>
                <div style={{ fontSize: '0.875rem', opacity: 0.9, marginBottom: '0.5rem' }}>Status</div>
                <div style={{ fontSize: '1.5rem', fontWeight: 'bold' }}>
                  {lobby.isStarted ? '🎮 In Progress' : '⏳ Waiting'}
                </div>
              </div>
            </div>

            {countdown !== null && (
                <div style={{
                  marginBottom: '2rem', padding: '1.5rem', background: '#fff3e0', borderRadius: '10px',
                  textAlign: 'center', color: '#e65100', fontSize: '1.5rem', fontWeight: 'bold', border: '2px solid #ffb74d'
                }}>
                  🚀 Game starting in {countdown}...
                </div>
            )}

            {!lobby.isStarted && countdown === null && (
                <div style={{ marginBottom: '2rem', padding: '1.5rem', background: '#e3f2fd', borderRadius: '10px', textAlign: 'center', color: '#1565c0' }}>
                  ⏳ Waiting for more players... Game will start automatically!
                </div>
            )}

            <div style={{ display: 'flex', justifyContent: 'center' }}>
              {countdown === null && (
                  <button onClick={handleLeaveLobby} style={{
                    padding: '12px 30px', fontSize: '1rem', fontWeight: '600', border: 'none', borderRadius: '8px',
                    cursor: 'pointer', backgroundColor: '#f44336', color: 'white', transition: 'all 0.3s ease'
                  }}>
                    🚪 Leave Lobby
                  </button>
              )}
            </div>
          </div>
        </div>
      </ProtectedLayout>
  );
}