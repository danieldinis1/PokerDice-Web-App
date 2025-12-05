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

  useEffect(() => {
    fetchLobbyDetails();
  }, [lobbyId]);

  // SSE para atualizações em tempo real
  useEventListener(userId, (event) => {
    const currentLobbyId = Number(lobbyId);

    switch (event.type) {
      case "player-joined":
        if (event.data.lobbyId === currentLobbyId) {
          // Atualizar contagem de jogadores
          setLobby((prev) =>
            prev
              ? {
                  ...prev,
                  numberOfPlayers: event.data.currentPlayers,
                }
              : null
          );
        }
        break;

      case "player-left":
        if (event.data.lobbyId === currentLobbyId) {
          // Atualizar contagem de jogadores
          setLobby((prev) =>
            prev
              ? {
                  ...prev,
                  numberOfPlayers: event.data.currentPlayers,
                }
              : null
          );
        }
        break;

      case "lobby-started":
        if (event.data.lobbyId === currentLobbyId) {
          // Redirecionar para o jogo quando começar
          navigate(`/game/${lobbyId}`);
        }
        break;

      case "lobby-updated":
        if (event.data.lobbyId === currentLobbyId) {
          setLobby((prev) =>
            prev
              ? {
                  ...prev,
                  numberOfPlayers: event.data.currentPlayers,
                  isStarted: event.data.isStarted,
                }
              : null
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
      
      // If game started, could redirect to game page
      // if (data.isStarted) {
      //   navigate(`/game/${lobbyId}`);
      // }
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
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError('Failed to leave lobby');
      }
    }
  };

  if (loading) {
    return (
      <ProtectedLayout>
        <div style={{ padding: '2rem', textAlign: 'center' }}>
          <div style={{ fontSize: '1.2rem', color: '#666' }}>Loading lobby...</div>
        </div>
      </ProtectedLayout>
    );
  }

  if (error) {
    return (
      <ProtectedLayout>
        <div style={{ padding: '2rem', maxWidth: '800px', margin: '0 auto' }}>
          <div style={{ 
            padding: '1.5rem', 
            backgroundColor: '#ffebee', 
            color: '#c62828', 
            borderRadius: '8px',
            marginBottom: '1rem'
          }}>
            <strong>Error:</strong> {error}
          </div>
        </div>
      </ProtectedLayout>
    );
  }

  if (!lobby) {
    return (
      <ProtectedLayout>
        <div style={{ padding: '2rem', textAlign: 'center' }}>
          <p style={{ fontSize: '1.2rem', color: '#666' }}>Lobby not found</p>
        </div>
      </ProtectedLayout>
    );
  }

  return (
    <ProtectedLayout>
      <div style={{ padding: '2rem', maxWidth: '900px', margin: '0 auto' }}>
      <div style={{ 
        background: 'white', 
        padding: '2.5rem', 
        borderRadius: '12px', 
        boxShadow: '0 4px 12px rgba(0,0,0,0.1)' 
      }}>
        {/* Header */}
        <div style={{ 
          marginBottom: '2rem', 
          borderBottom: '2px solid #f0f0f0', 
          paddingBottom: '1.5rem' 
        }}>
          <h1 style={{ margin: '0 0 0.5rem 0', fontSize: '2rem', color: '#333' }}>
            {lobby.name}
          </h1>
          <p style={{ color: '#666', margin: 0, fontSize: '1rem' }}>
            {lobby.description}
          </p>
        </div>

        {/* Lobby Stats */}
        <div style={{ 
          display: 'grid', 
          gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', 
          gap: '1.5rem', 
          marginBottom: '2.5rem' 
        }}>
          <div style={{ 
            padding: '1.5rem', 
            background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)', 
            borderRadius: '12px',
            color: 'white',
            boxShadow: '0 4px 8px rgba(102, 126, 234, 0.3)'
          }}>
            <div style={{ fontSize: '0.875rem', opacity: 0.9, marginBottom: '0.5rem' }}>
              Number of Rounds
            </div>
            <div style={{ fontSize: '2rem', fontWeight: 'bold' }}>
              {lobby.numberRounds}
            </div>
          </div>

          <div style={{ 
            padding: '1.5rem', 
            background: 'linear-gradient(135deg, #f093fb 0%, #f5576c 100%)', 
            borderRadius: '12px',
            color: 'white',
            boxShadow: '0 4px 8px rgba(240, 147, 251, 0.3)'
          }}>
            <div style={{ fontSize: '0.875rem', opacity: 0.9, marginBottom: '0.5rem' }}>
              Players
            </div>
            <div style={{ fontSize: '2rem', fontWeight: 'bold' }}>
              {lobby.numberOfPlayers} / {lobby.maxPlayers}
            </div>
          </div>

          <div style={{ 
            padding: '1.5rem', 
            background: lobby.isStarted 
              ? 'linear-gradient(135deg, #fa709a 0%, #fee140 100%)'
              : 'linear-gradient(135deg, #30cfd0 0%, #330867 100%)', 
            borderRadius: '12px',
            color: 'white',
            boxShadow: lobby.isStarted 
              ? '0 4px 8px rgba(250, 112, 154, 0.3)'
              : '0 4px 8px rgba(48, 207, 208, 0.3)'
          }}>
            <div style={{ fontSize: '0.875rem', opacity: 0.9, marginBottom: '0.5rem' }}>
              Status
            </div>
            <div style={{ fontSize: '1.5rem', fontWeight: 'bold' }}>
              {lobby.isStarted ? '🎮 In Progress' : '⏳ Waiting'}
            </div>
          </div>
        </div>


        {/* Waiting Message */}
        {!lobby.isStarted && (
          <div style={{ 
            marginBottom: '2rem', 
            padding: '1.5rem', 
            background: 'linear-gradient(135deg, #e3f2fd 0%, #bbdefb 100%)', 
            borderRadius: '10px',
            textAlign: 'center',
            color: '#1565c0',
            fontSize: '1rem',
            fontWeight: '500',
            boxShadow: '0 2px 6px rgba(21, 101, 192, 0.1)'
          }}>
            ⏳ Waiting for more players... Game will start automatically when ready!
          </div>
        )}

        {/* Actions */}
        <div style={{ 
          display: 'flex', 
          gap: '1rem', 
          justifyContent: 'center',
          flexWrap: 'wrap'
        }}>
          <button
            onClick={handleLeaveLobby}
            style={{
              padding: '12px 30px',
              fontSize: '1rem',
              fontWeight: '600',
              border: 'none',
              borderRadius: '8px',
              cursor: 'pointer',
              backgroundColor: '#f44336',
              color: 'white',
              transition: 'all 0.3s ease',
              boxShadow: '0 2px 6px rgba(244, 67, 54, 0.3)'
            }}
            onMouseEnter={(e) => {
              e.currentTarget.style.backgroundColor = '#d32f2f';
              e.currentTarget.style.transform = 'translateY(-2px)';
            }}
            onMouseLeave={(e) => {
              e.currentTarget.style.backgroundColor = '#f44336';
              e.currentTarget.style.transform = 'translateY(0)';
            }}
          >
            🚪 Leave Lobby
          </button>
        </div>
      </div>
      </div>
    </ProtectedLayout>
  );
}
