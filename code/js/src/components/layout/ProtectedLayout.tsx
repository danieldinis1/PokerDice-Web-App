import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

interface ProtectedLayoutProps {
    children: React.ReactNode;
}

export function ProtectedLayout({ children }: ProtectedLayoutProps) {
    const navigate = useNavigate();
    const { logout } = useAuth();

    const handleLogout = async () => {
        await logout();
        navigate('/home');
    };

    return (
        <div style={{ position: 'relative', minHeight: '100vh' }}>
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

            {children}
        </div>
    );
}
