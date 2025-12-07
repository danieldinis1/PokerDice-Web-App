import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import dawhorizontallogo from '../../assets/dawhorizontallogo.png';
import '../../styles/HomePage.css';
import * as Icons from '../utils/Icons';

export default function HomePage() {
    const navigate = useNavigate();
    const { token, logout } = useAuth();
    const [particles, setParticles] = useState<Array<{id: number, left: string, delay: string, duration: string}>>([]);

    useEffect(() => {
        const newParticles = Array.from({ length: 20 }).map((_, i) => ({
            id: i,
            left: `${Math.random() * 100}%`,
            delay: `${Math.random() * 2}s`,
            duration: `${3 + Math.random() * 2}s`
        }));
        setParticles(newParticles);
    }, []);

    const handleLogout = () => {
        logout();
    };

    return (
        <div className="homepage-wrapper">

            {/* Animated Background Elements */}
            <div className="absolute inset-0 overflow-hidden pointer-events-none">
                <div className="bg-blob blob-amber" />
                <div className="bg-blob blob-purple" />
                <div className="bg-blob blob-cyan" />
            </div>

            {/* Floating Particles */}
            {particles.map((p) => (
                <div
                    key={p.id}
                    className="particle"
                    style={{
                        left: p.left,
                        top: '100%', /* Start from bottom */
                        animationDelay: p.delay,
                        animationDuration: p.duration
                    }}
                />
            ))}

            {/* Logout Button */}
            {token && (
                <button className="logout-btn-corner" onClick={handleLogout}>
                    <Icons.LogOut />
                    LOGOUT
                </button>
            )}

            {/* Main Content */}
            <div className="homepage-content">

                {/* Logo with Glow */}
                <div className="logo-container">
                    <div className="logo-glow" />
                    <img
                        src={dawhorizontallogo}
                        alt="Poker Dice"
                        className="homepage-logo"
                    />
                </div>

                {/* Tagline */}
                <div className="tagline">
                    <Icons.Sparkles />
                    <span>Win Big Or Go Home</span>
                    <Icons.Sparkles />
                </div>

                {/* Menu Buttons */}
                <div className="homepage-buttons">
                    {token ? (
                        <>
                            <button
                                className="homepage-btn play-btn"
                                onClick={() => navigate('/play')}
                            >
                                <Icons.Play />
                                PLAY
                            </button>

                            <button
                                className="homepage-btn profile-btn"
                                onClick={() => navigate('/profile')}
                            >
                                <Icons.User />
                                MY PROFILE
                            </button>

                            <button
                                className="homepage-btn about-btn"
                                onClick={() => navigate('/about')}
                            >
                                <Icons.Info />
                                ABOUT US
                            </button>
                        </>
                    ) : (
                        <>
                            <button
                                className="homepage-btn login-btn"
                                onClick={() => navigate('/login')}
                            >
                                <Icons.User />
                                LOGIN
                            </button>
                            <button
                                className="homepage-btn register-btn"
                                onClick={() => navigate('/register')}
                            >
                                <Icons.Info />
                                REGISTER
                            </button>
                        </>
                    )}
                </div>
            </div>
        </div>
    );
}