import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { lobbiesService } from '../../services/lobbiesService';
import { Lobby } from '../../types';
import { ApiError } from '../../services/api';
import { ProtectedLayout } from '../layout/ProtectedLayout';
import { useAuth } from '../../context/AuthContext';
import { useEventListener } from '../../hooks/useEventListener';

export function PlayPage() {
    const [lobbies, setLobbies] = useState<Lobby[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const navigate = useNavigate();
    const { userId } = useAuth();

    useEffect(() => {
        fetchLobbies();
    }, []);

    // SSE para atualizações em tempo real
    useEventListener(userId, (event) => {
        switch (event.type) {
            case "lobby-created":
                // Adicionar novo lobby à lista
                const newLobby: Lobby = {
                    id: event.data.lobbyId,
                    name: event.data.lobbyName,
                    description: event.data.description,
                    maxPlayers: event.data.maxPlayers,
                    numberOfPlayers: 1,
                    numberRounds: event.data.numberRounds,
                    isStarted: false,
                };
                setLobbies((prev) => [...prev, newLobby]);
                break;

            case "lobby-updated":
                // Atualizar lobby existente
                setLobbies((prev) =>
                    prev.map((lobby) =>
                        lobby.id === event.data.lobbyId
                            ? {
                                ...lobby,
                                numberOfPlayers: event.data.currentPlayers,
                                isStarted: event.data.isStarted,
                            }
                            : lobby
                    )
                );
                break;

            case "lobby-started":
                // Marcar lobby como iniciado
                setLobbies((prev) =>
                    prev.map((lobby) =>
                        lobby.id === event.data.lobbyId
                            ? { ...lobby, isStarted: true }
                            : lobby
                    )
                );
                break;
        }
    });

    const fetchLobbies = async () => {
        try {
            setLoading(true);
            setError(null);
            const data = await lobbiesService.getAllLobbies();
            setLobbies(data);
        } catch (err) {
            if (err instanceof ApiError) {
                setError(err.message);
            } else {
                setError('Failed to load lobbies');
            }
        } finally {
            setLoading(false);
        }
    };

    const handleJoinLobby = async (lobbyId: number) => {
        try {
            await lobbiesService.joinLobby(lobbyId);
            navigate(`/lobby/${lobbyId}`);
        } catch (err) {
            if (err instanceof ApiError) {
                setError(err.message);
            } else {
                setError('Failed to join lobby');
            }
        }
    };

    if (loading) {
        return (
            <ProtectedLayout>
                <div style={{ padding: '2rem', textAlign: 'center' }}>Loading lobbies...</div>
            </ProtectedLayout>
        );
    }

    return (
        <ProtectedLayout>
            <div style={{ padding: '2rem', maxWidth: '1200px', margin: '0 auto' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '2rem' }}>
                    <h1 style={{ margin: 0 }}>Game Lobbies</h1>
                </div>

            {error && (
                <div style={{ padding: '1rem', backgroundColor: '#ffebee', color: '#c62828', borderRadius: '4px', marginBottom: '1rem' }}>
                    {error}
                </div>
            )}

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(320px, 1fr))', gap: '1.5rem' }}>
                {lobbies.length === 0 ? (
                    <p style={{ gridColumn: '1 / -1', textAlign: 'center', color: '#666' }}>No lobbies available.</p>
                ) : (
                    lobbies.map((lobby) => (
                        <div
                            key={lobby.id}
                            style={{
                                padding: '1.5rem',
                                border: '1px solid #ddd',
                                borderRadius: '8px',
                                backgroundColor: 'white',
                                boxShadow: '0 2px 4px rgba(0,0,0,0.1)',
                            }}
                        >
                            <h3 style={{ margin: '0 0 0.5rem 0' }}>{lobby.name}</h3>
                            <p style={{ margin: '0 0 1rem 0', color: '#666', fontSize: '0.9rem' }}>
                                {lobby.description}
                            </p>
                            <div style={{ marginBottom: '0.5rem', color: '#666' }}>
                                <strong>Rounds:</strong> {lobby.numberRounds}
                            </div>
                            <div style={{ marginBottom: '0.5rem', color: '#666' }}>
                                <strong>Players:</strong> {lobby.numberOfPlayers} / {lobby.maxPlayers}
                            </div>
                            <div style={{ marginBottom: '0.5rem', color: '#666' }}>
                                <strong>Status:</strong>{' '}
                                <span style={{
                                    color: lobby.isStarted ? '#ff9800' : '#4caf50',
                                    fontWeight: 'bold'
                                }}>
                  {lobby.isStarted ? 'In Progress' : 'Waiting'}
                </span>
                            </div>
                            
                            {/* Join button - only show if not started and not full */}
                            {!lobby.isStarted && lobby.numberOfPlayers < lobby.maxPlayers && (
                                <button
                                    onClick={() => handleJoinLobby(lobby.id)}
                                    style={{
                                        width: '100%',
                                        marginTop: '1rem',
                                        padding: '10px',
                                        backgroundColor: '#4caf50',
                                        color: 'white',
                                        border: 'none',
                                        borderRadius: '4px',
                                        cursor: 'pointer',
                                        fontSize: '0.95rem',
                                        fontWeight: 'bold',
                                        transition: 'background-color 0.2s',
                                    }}
                                    onMouseEnter={(e) => e.currentTarget.style.backgroundColor = '#45a049'}
                                    onMouseLeave={(e) => e.currentTarget.style.backgroundColor = '#4caf50'}
                                >
                                    Join Lobby
                                </button>
                            )}
                            
                            {/* Show "Full" message if lobby is full */}
                            {!lobby.isStarted && lobby.numberOfPlayers >= lobby.maxPlayers && (
                                <div style={{
                                    marginTop: '1rem',
                                    padding: '10px',
                                    backgroundColor: '#ff9800',
                                    color: 'white',
                                    borderRadius: '4px',
                                    textAlign: 'center',
                                    fontWeight: 'bold',
                                    fontSize: '0.95rem'
                                }}>
                                    Lobby Full
                                </div>
                            )}
                            
                        </div>
                    ))
                )}
            </div>

            <button
                onClick={() => navigate('/create-lobby')}
                style={{
                    marginTop: '2rem',
                    padding: '10px 20px',
                    backgroundColor: '#1976d2',
                    color: 'white',
                    border: 'none',
                    borderRadius: '4px',
                    cursor: 'pointer',
                    fontSize: '1rem',
                }}
            >
                Create Lobby
            </button>
            </div>
        </ProtectedLayout>
    );
}