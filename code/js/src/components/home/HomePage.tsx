import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import dawhorizontallogo from '../../assets/dawhorizontallogo.png';
import '../../styles/HomePage.css';

/**
 * HomePage component.
 * 
 * @return Simple homepage with background image and auth buttons
 */

function HomePage() {
    const navigate = useNavigate();
    const { token, logout } = useAuth();

    const handleLogout = () => {
        logout();
        // No need to navigate, user will see login/register buttons
    };

    return (
        <div 
            className="homepage-wrapper"
            style={{
                backgroundImage: `url(${dawhorizontallogo})`,
            }}
        >
            <div className="homepage-overlay">
                {/* Logout button in top right corner - only show when authenticated */}
                {token && (
                    <button 
                        className="logout-btn-corner"
                        onClick={handleLogout}
                    >
                        Logout
                    </button>
                )}

                <div className="homepage-content">
                    <h1 className="homepage-title">Poker Dice </h1>
                    
                    {/* Show different content based on authentication status */}
                    {token ? (
                        // User is authenticated - show welcome message and main buttons
                        <>
                           
                            <div className="homepage-buttons">
                                <button 
                                    className="homepage-btn play-btn"
                                    onClick={() => navigate('/play')}
                                >
                                    Play
                                </button>
                                <button 
                                    className="homepage-btn profile-btn"
                                    onClick={() => navigate('/profile')}
                                >
                                    My Profile
                                </button>
                                <button 
                                    className="homepage-btn about-btn"
                                    onClick={() => navigate('/about')}
                                >
                                    About Us
                                </button>
                            </div>
                        </>
                    ) : (
                        // User is not authenticated - show login and register buttons
                        <div className="homepage-buttons">
                            <button 
                                className="homepage-btn login-btn"
                                onClick={() => navigate('/login')}
                            >
                                Login
                            </button>
                            <button 
                                className="homepage-btn register-btn"
                                onClick={() => navigate('/register')}
                            >
                                Register
                            </button>
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
}

export default HomePage;

