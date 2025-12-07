import { useParams } from 'react-router-dom';
import { ProtectedLayout } from '../layout/ProtectedLayout';

export function GamePage() {
    const { lobbyId } = useParams<{ lobbyId: string }>();

    return (
        <ProtectedLayout>
            <div style={{ padding: '2rem', textAlign: 'center' }}>
                <h1>🎲 Game On!</h1>
                <p>Match is running for Lobby #{lobbyId}</p>
                <div style={{
                    marginTop: '2rem',
                    padding: '2rem',
                    background: '#f5f5f5',
                    borderRadius: '8px'
                }}>
                    [Game Board Placeholder]
                </div>
            </div>
        </ProtectedLayout>
    );
}