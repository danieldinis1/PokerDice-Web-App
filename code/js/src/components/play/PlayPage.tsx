import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { lobbiesService } from '../../services/lobbiesService';
import { matchesService } from '../../services/matchesService';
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

    const fetchActiveMatchPlayers = async (currentLobbies: Lobby[]) => {
        const updatedLobbies = await Promise.all(
            currentLobbies.map(async (lobby) => {
                if (lobby.isStarted && lobby.matchId && !lobby.playerIds) {
                    try {
                        const match = await matchesService.getMatch(lobby.matchId);
                        const players = await matchesService.getPlayerInfo(lobby.matchId, match.currentRound);

                        return {
                            ...lobby,
                            playerIds: players.map(p => p.id)
                        };
                    } catch (err) {
                        console.error(`Failed to fetch players for match ${lobby.matchId}`, err);
                        return lobby;
                    }
                }
                return lobby;
            })
        );
        setLobbies(updatedLobbies);
    };

    const fetchLobbies = async () => {
        try {
            setLoading(true);
            setError(null);
            const data = await lobbiesService.getAllLobbies();
            setLobbies(data);
            await fetchActiveMatchPlayers(data);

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


    useEventListener(userId, (event) => {
        switch (event.type) {
            case "lobby-created":
                const newLobby: Lobby = {
                    id: event.data.lobbyId,
                    name: event.data.lobbyName,
                    description: event.data.description,
                    maxPlayers: event.data.maxPlayers,
                    numberOfPlayers: 1,
                    numberRounds: event.data.numberRounds,
                    isStarted: false,
                    playerIds: [event.data.creatorId],
                };
                setLobbies((prev) => [...prev, newLobby]);
                break;

            case "player-joined":
                setLobbies((prev) =>
                    prev.map((lobby) =>
                        lobby.id === event.data.lobbyId
                            ? {
                                ...lobby,
                                numberOfPlayers: event.data.currentPlayers,
                                playerIds: [...(lobby.playerIds || []), event.data.playerId]
                            }
                            : lobby
                    )
                );
                break;

            case "player-left":
                setLobbies((prev) =>
                    prev.map((lobby) =>
                        lobby.id === event.data.lobbyId
                            ? {
                                ...lobby,
                                numberOfPlayers: event.data.currentPlayers,
                                playerIds: (lobby.playerIds || []).filter(id => id !== event.data.playerId)
                            }
                            : lobby
                    )
                );
                break;

            case "lobby-started":
                setLobbies((prev) =>
                    prev.map((lobby) =>
                        lobby.id === event.data.lobbyId
                            ? { ...lobby, isStarted: true, matchId: event.data.matchId }
                            : lobby
                    )
                );
                break;

            case "lobby-updated":
                // If currentPlayers is 0, the lobby was deleted
                if (event.data.currentPlayers === 0) {
                    setLobbies((prev) =>
                        prev.filter((lobby) => lobby.id !== event.data.lobbyId)
                    );
                } else {
                    // Update lobby information
                    setLobbies((prev) =>
                        prev.map((lobby) =>
                            lobby.id === event.data.lobbyId
                                ? {
                                    ...lobby,
                                    numberOfPlayers: event.data.currentPlayers,
                                    isStarted: event.data.isStarted
                                }
                                : lobby
                        )
                    );
                }
                break;

            case "match-ended":
                if (event.data.lobbyId) {
                    const idToRemove = Number(event.data.lobbyId);
                    // Remove the lobby from the list entirely
                    setLobbies((prev) =>
                        prev.filter((lobby) => lobby.id !== idToRemove)
                    );
                }
                break;

        }
    });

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
        return <ProtectedLayout><div className="status-message">Loading lobbies...</div></ProtectedLayout>;
    }

    return (
        <ProtectedLayout>
            <button onClick={() => navigate('/')} className="back-button">← Back to Home</button>
            <div className="lobby-details-container">
                <div className="lobby-details-card">
                    <div style={{ textAlign: 'center', marginBottom: '2rem' }}>
                        <img src={dawhorizontallogo} alt="DAW Logo" style={{ maxWidth: '300px', height: 'auto' }} />
                    </div>

                    <div className="lobby-header">
                        <h1>Available Lobbies</h1>
                        <p>Join a lobby to start playing or create your own</p>
                    </div>

                    {error && <div className="error-message">{error}</div>}

                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: '1.5rem', marginBottom: '2rem' }}>
                        {lobbies.length === 0 ? (
                            <div style={{ gridColumn: '1 / -1', textAlign: 'center', padding: '3rem', color: 'var(--text-medium)' }}>
                                <p style={{ fontSize: '1.1rem', marginBottom: '1rem' }}>No lobbies available</p>
                            </div>
                        ) : (
                            lobbies.map((lobby) => {
                                const isUserInMatch = userId && lobby.playerIds?.includes(Number(userId));
                                const isFinished = !lobby.isStarted && lobby.matchId;
                                const isWaiting = !lobby.isStarted && !lobby.matchId;

                                // Badge Styles
                                let badgeText = '⏳ Waiting';
                                let badgeBg = '#e8f5e9';
                                let badgeColor = '#2e7d32';

                                if (isFinished) {
                                    badgeText = '✅ Finished';
                                    badgeBg = '#e3f2fd';
                                    badgeColor = '#1565c0';
                                } else if (lobby.isStarted) {
                                    badgeText = '🎮 In Progress';
                                    badgeBg = '#fff3e0';
                                    badgeColor = '#e65100';
                                }

                                return (
                                    <div key={lobby.id} style={{ background: 'white', padding: '1.5rem', borderRadius: 'var(--radius)', border: '1px solid var(--border-light)', boxShadow: 'var(--shadow)', transition: 'transform 0.2s' }}>
                                        <h3 style={{ margin: '0 0 0.5rem 0', color: 'var(--text-dark)', fontSize: '1.3rem' }}>{lobby.name}</h3>
                                        <p style={{ margin: '0 0 1rem 0', color: 'var(--text-medium)', fontSize: '0.9rem', minHeight: '2.5rem' }}>{lobby.description}</p>

                                        <div style={{ display: 'flex', gap: '1rem', marginBottom: '1rem', fontSize: '0.85rem', color: 'var(--text-medium)' }}>
                                            <div><strong>Rounds:</strong> {lobby.numberRounds}</div>
                                            <div><strong>Players:</strong> {lobby.numberOfPlayers}/{lobby.maxPlayers}</div>
                                        </div>

                                        <div style={{ display: 'inline-block', padding: '0.4rem 0.8rem', borderRadius: '20px', fontSize: '0.85rem', fontWeight: 'bold', backgroundColor: badgeBg, color: badgeColor, marginBottom: '1rem' }}>
                                            {badgeText}
                                        </div>

                                        {/*BUTTON LOGIC */}
                                        {lobby.isStarted && lobby.matchId ? (
                                            isUserInMatch ? (
                                                <button
                                                    onClick={() => navigate(`/game/${lobby.matchId}`)}
                                                    className="create-lobby-btn"
                                                    style={{
                                                        width: '100%',
                                                        marginTop: '0.5rem',
                                                        background: 'linear-gradient(135deg, #ff9800, #f57c00)'
                                                    }}
                                                >
                                                    🔄 Reconnect
                                                </button>
                                            ) : null
                                        ) : isWaiting && lobby.numberOfPlayers < lobby.maxPlayers ? (
                                            <button
                                                onClick={() => handleJoinLobby(lobby.id)}
                                                className="create-lobby-btn"
                                                style={{ width: '100%', marginTop: '0.5rem', background: 'linear-gradient(135deg, var(--primary-color), var(--secondary-color))' }}
                                            >
                                                Join Lobby
                                            </button>
                                        ) : isWaiting && lobby.numberOfPlayers >= lobby.maxPlayers ? (
                                            <div style={{ width: '100%', padding: '0.75rem', backgroundColor: '#ffecb3', color: '#f57c00', borderRadius: 'var(--radius)', textAlign: 'center', fontWeight: '600', fontSize: '0.9rem' }}>
                                                🔒 Lobby Full
                                            </div>
                                        ) : null}
                                    </div>
                                );
                            })
                        )}
                    </div>

                    <div style={{ textAlign: 'center' }}>
                        <button onClick={() => navigate('/create-lobby')} className="create-lobby-btn" style={{ padding: '1rem 2.5rem', fontSize: '1.1rem', background: 'linear-gradient(135deg, var(--primary-color), var(--secondary-color))' }}>
                            ➕ Create New Lobby
                        </button>
                    </div>
                </div>
            </div>
        </ProtectedLayout>
    );
}