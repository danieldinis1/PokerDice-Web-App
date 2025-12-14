import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { userService } from "../../services/userService";
import { UserHomeOutputModel } from "../../types";
import { ApiError } from "../../services/api";
import "../../styles/UserProfile.css";

export function UserProfile() {
  const navigate = useNavigate();
  const [userStats, setUserStats] = useState<UserHomeOutputModel | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [balanceAmount, setBalanceAmount] = useState<string>("");
  const [addingBalance, setAddingBalance] = useState(false);
  const [balanceError, setBalanceError] = useState<string | null>(null);
  const [balanceSuccess, setBalanceSuccess] = useState<string | null>(null);
  const [inviteCodeSuccess, setInviteCodeSuccess] = useState<string | null>(null);
  const [inviteCodeError, setInviteCodeError] = useState<string | null>(null);

  useEffect(() => {
    fetchUserProfile();
  }, []);

  const fetchUserProfile = async () => {
    try {
      setLoading(true);
      setError(null);
      
      // Fetch user statistics
      const stats = await userService.getMe();
      setUserStats(stats);
      
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError("Failed to load user profile");
      }
    } finally {
      setLoading(false);
    }
  };

  const handleAddBalance = async (e: React.FormEvent) => {
    e.preventDefault();
    setBalanceError(null);
    setBalanceSuccess(null);

    const amount = parseFloat(balanceAmount);
    if (isNaN(amount) || amount <= 0) {
      setBalanceError("Please enter a valid positive amount");
      return;
    }

    try {
      setAddingBalance(true);
      await userService.addBalance(amount);
      setBalanceSuccess(`Successfully added ${amount} to your balance!`);
      setBalanceAmount("");
      
      // Refresh user stats to show updated balance
      await fetchUserProfile();
    } catch (err) {
      if (err instanceof ApiError) {
        setBalanceError(err.message);
      } else {
        setBalanceError("Failed to add balance. Please try again.");
      }
    } finally {
      setAddingBalance(false);
    }
  };

  const handleCreateInvite = async () => {
    setInviteCodeSuccess(null);
    setInviteCodeError(null);
    try {
      const code = await userService.createInvite();
      setInviteCodeSuccess(code);
    } catch (err) {
      if (err instanceof ApiError) {
        setInviteCodeError(err.message);
      } else {
        setInviteCodeError("Failed to generate invite code");
      }
    }
  };

  if (loading) {
    return (
      <div className="profile-container">
        <div className="profile-loading">Loading profile...</div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="profile-container">
        <div className="profile-error">
          <h2>Error</h2>
          <p>{error}</p>
          <button onClick={fetchUserProfile} className="retry-btn">
            Retry
          </button>
        </div>
      </div>
    );
  }

  if (!userStats) {
    return null;
  }

  return (
    <div className="profile-container">
      <button onClick={() => navigate('/')} className="back-button">
        ← Back to Home
      </button>
      <div className="profile-card">
        <div className="profile-header">
          <div className="profile-avatar">
            {userStats.username.charAt(0).toUpperCase()}
          </div>
          <h1 className="profile-username">{userStats.username}</h1>
        </div>

        <div className="profile-stats-horizontal">
          <div className="stat-item">
            <div className="stat-icon">💰</div>
            <div className="stat-value">{userStats.balance}</div>
            <div className="stat-label">Balance</div>
          </div>

          <div className="stat-item">
            <div className="stat-icon">🎲</div>
            <div className="stat-value">{userStats.matchesPlayed}</div>
            <div className="stat-label">Matches Finished</div>
          </div>

          <div className="stat-item">
            <div className="stat-icon">🎯</div>
            <div className="stat-value">{userStats.totalBetsPlaced}</div>
            <div className="stat-label">Total Bets Placed</div>
          </div>
        </div>

        <div className="add-balance-section">
          <h3>Add Balance</h3>
          <form onSubmit={handleAddBalance} className="add-balance-form">
            <input
              type="number"
              value={balanceAmount}
              onChange={(e) => setBalanceAmount(e.target.value)}
              placeholder="Enter amount"
              min="0.01"
              step="0.01"
              className="balance-input"
              disabled={addingBalance}
            />
            <button 
              type="submit" 
              className="add-balance-btn"
              disabled={addingBalance}
            >
              {addingBalance ? "Adding..." : "Add Balance"}
            </button>
          </form>
          {balanceError && <div className="balance-error">{balanceError}</div>}
          {balanceSuccess && <div className="balance-success">{balanceSuccess}</div>}
  </div>
  <div className="invite-section">
  <h3>Create Invite Code</h3>

  <div className="invite-row">
    <div className="invite-message">
      {inviteCodeSuccess && (
        <div className="invite-success">{inviteCodeSuccess} </div>
      )}

      {inviteCodeError && (
        <div className="invite-error">
          {inviteCodeError}
        </div>
      )}
    </div>

    <button className="invite-btn" onClick={handleCreateInvite}>
      Create Invite
    </button>
      </div>
    </div>
      </div>
    </div>
  );
}