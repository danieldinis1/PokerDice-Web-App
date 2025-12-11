import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { lobbiesService } from '../../services/lobbiesService';
import { Lobby } from '../../types';
import { ApiError } from '../../services/api';
import { ProtectedLayout } from '../layout/ProtectedLayout';
import { useAuth } from '../../context/AuthContext';
import { useEventListener } from '../../hooks/useEventListener';
import '../../styles/LobbyPage.css';
import dawhorizontallogo from '../../assets/dawhorizontallogo.png';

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
                <div className="status-message">Loading lobbies...</div>
            </ProtectedLayout>
        );
    }

    return (
        <ProtectedLayout>
            <button onClick={() => navigate('/')} className="back-button">
                ← Back to Home
            </button>
            <div className="lobby-details-container">
                <div className="lobby-details-card">
                    <div style={{ textAlign: 'center', marginBottom: '2rem' }}>
                        <img src={dawhorizontallogo} alt="DAW Logo" style={{ maxWidth: '300px', height: 'auto' }} />
                    </div>

                    <div className="lobby-header">
                        <h1>Available Lobbies</h1>
                        <p>Join a lobby to start playing or create your own</p>
                    </div>

                    {error && (
                        <div className="error-message">{error}</div>
                    )}

                    {/* Lobbies Grid */}
                    <div style={{ 
                        display: 'grid', 
                        gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', 
                        gap: '1.5rem',
                        marginBottom: '2rem'
                    }}>
                        {lobbies.length === 0 ? (
                            <div style={{ 
                                gridColumn: '1 / -1', 
                                textAlign: 'center', 
                                padding: '3rem',
                                color: 'var(--text-medium)'
                            }}>
                                <p style={{ fontSize: '1.1rem', marginBottom: '1rem' }}>No lobbies available</p>
                                <p style={{ fontSize: '0.9rem' }}>Be the first to create one!</p>
                            </div>
                        ) : (
                            lobbies.map((lobby) => (
                                <div
                                    key={lobby.id}
                                    style={{
                                        background: 'white',
                                        padding: '1.5rem',
                                        borderRadius: 'var(--radius)',
                                        border: '1px solid var(--border-light)',
                                        boxShadow: 'var(--shadow)',
                                        transition: 'transform 0.2s, box-shadow 0.2s',
                                    }}
                                    onMouseEnter={(e) => {
                                        e.currentTarget.style.transform = 'translateY(-4px)';
                                        e.currentTarget.style.boxShadow = '0 8px 16px rgba(0, 0, 0, 0.15)';
                                    }}
                                    onMouseLeave={(e) => {
                                        e.currentTarget.style.transform = 'translateY(0)';
                                        e.currentTarget.style.boxShadow = 'var(--shadow)';
                                    }}
                                >
                                    <h3 style={{ 
                                        margin: '0 0 0.5rem 0',
                                        color: 'var(--text-dark)',
                                        fontSize: '1.3rem'
                                    }}>
                                        {lobby.name}
                                    </h3>
                                    <p style={{ 
                                        margin: '0 0 1rem 0', 
                                        color: 'var(--text-medium)', 
                                        fontSize: '0.9rem',
                                        minHeight: '2.5rem'
                                    }}>
                                        {lobby.description}
                                    </p>
                                    
                                    {/* Stats */}
                                    <div style={{ 
                                        display: 'flex', 
                                        gap: '1rem', 
                                        marginBottom: '1rem',
                                        fontSize: '0.85rem',
                                        color: 'var(--text-medium)'
                                    }}>
                                        <div>
                                            <strong>Rounds:</strong> {lobby.numberRounds}
                                        </div>
                                        <div>
                                            <strong>Players:</strong> {lobby.numberOfPlayers}/{lobby.maxPlayers}
                                        </div>
                                    </div>

                                    {/* Status Badge */}
                                    <div style={{
                                        display: 'inline-block',
                                        padding: '0.4rem 0.8rem',
                                        borderRadius: '20px',
                                        fontSize: '0.85rem',
                                        fontWeight: 'bold',
                                        backgroundColor: lobby.isStarted ? '#fff3e0' : '#e8f5e9',
                                        color: lobby.isStarted ? '#e65100' : '#2e7d32',
                                        marginBottom: '1rem'
                                    }}>
                                        {lobby.isStarted ? '🎮 In Progress' : '⏳ Waiting'}
                                    </div>

                                    {/* Action Button */}
                                    {!lobby.isStarted && lobby.numberOfPlayers < lobby.maxPlayers ? (
                                        <button
                                            onClick={() => handleJoinLobby(lobby.id)}
                                            className="create-lobby-btn"
                                            style={{ 
                                                width: '100%',
                                                marginTop: '0.5rem',
                                                background: 'linear-gradient(135deg, var(--primary-color), var(--secondary-color))'
                                            }}
                                        >
                                            Join Lobby
                                        </button>
                                    ) : !lobby.isStarted && lobby.numberOfPlayers >= lobby.maxPlayers ? (
                                        <div style={{
                                            width: '100%',
                                            padding: '0.75rem',
                                            backgroundColor: '#ffecb3',
                                            color: '#f57c00',
                                            borderRadius: 'var(--radius)',
                                            textAlign: 'center',
                                            fontWeight: '600',
                                            fontSize: '0.9rem'
                                        }}>
                                            🔒 Lobby Full
                                        </div>
                                    ) : null}
                                </div>
                            ))
                        )}
                    </div>

                    {/* Create Lobby Button */}
                    <div style={{ textAlign: 'center' }}>
                        <button
                            onClick={() => navigate('/create-lobby')}
                            className="create-lobby-btn"
                            style={{ 
                                padding: '1rem 2.5rem',
                                fontSize: '1.1rem',
                                background: 'linear-gradient(135deg, var(--primary-color), var(--secondary-color))'
                            }}
                        >
                            ➕ Create New Lobby
                        </button>
                    </div>
                </div>
            </div>
        </ProtectedLayout>
    );
}