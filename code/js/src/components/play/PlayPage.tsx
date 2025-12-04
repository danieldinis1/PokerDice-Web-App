import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { lobbiesService } from '../../services/lobbiesService';
import { Lobby } from '../../types';
import { ApiError } from '../../services/api';
import { useAuth } from '../../context/AuthContext';

export function PlayPage() {
    const [lobbies, setLobbies] = useState<Lobby[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const navigate = useNavigate();
    const { logout } = useAuth();

    useEffect(() => {
        fetchLobbies();
    }, []);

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

    const handleLogout = async () => {
        await logout();
        navigate('/home');
    };

    if (loading) {
        return <div style={{ padding: '2rem', textAlign: 'center' }}>Loading lobbies...</div>;
    }

    return (
        <div style={{ padding: '2rem', maxWidth: '1200px', margin: '0 auto', position: 'relative' }}>
            {/* Logout button in top right corner */}
            <button
                onClick={handleLogout}
                style={{
                    position: 'absolute',
                    top: '1rem',
                    right: '1rem',
                    padding: '8px 16px',
                    backgroundColor: '#f44336',
                    color: 'white',
                    border: 'none',
                    borderRadius: '4px',
                    cursor: 'pointer',
                    fontSize: '0.9rem',
                    fontWeight: 'bold',
                    zIndex: 1000,
                }}
            >
                Logout
            </button>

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
                    marginRight: '1rem',
                }}
            >
                Create
            </button>

            <button
                onClick={fetchLobbies}
                style={{
                    marginTop: '2rem',
                    padding: '10px 20px',
                    backgroundColor: '#666',
                    color: 'white',
                    border: 'none',
                    borderRadius: '4px',
                    cursor: 'pointer',
                    fontSize: '1rem',
                }}
            >
                Refresh Lobbies
            </button>
        </div>
    );
}