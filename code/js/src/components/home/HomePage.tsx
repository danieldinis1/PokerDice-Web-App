import React from 'react';
import { useNavigate } from 'react-router-dom';
import dawhorizontallogo from '../../assets/dawhorizontallogo.png';
import '../../styles/HomePage.css';

/**
 * HomePage component.
 * 
 * @return Simple homepage with background image and auth buttons
 */

function HomePage() {
    const navigate = useNavigate();

    return (
        <div 
            className="homepage-wrapper"
            style={{
                backgroundImage: `url(${dawhorizontallogo})`,
            }}
        >
            <div className="homepage-overlay">
                <div className="homepage-content">
                    <h1 className="homepage-title">Poker Dice </h1>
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
                </div>
            </div>
        </div>
    );
}

export default HomePage;

