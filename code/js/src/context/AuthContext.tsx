import React, { createContext, useContext, useState, useEffect } from "react";
import { User } from "../types";
import { userService } from "../services/userService";

interface AuthContextType {
  user: User | null;
  token: string | null;
  login: (token: string) => Promise<void>;
  logout: () => void;
  isLoading: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [token, setToken] = useState<string | null>(() =>
    localStorage.getItem("token")
  );
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(false);

  // Fetch user data when token exists
  useEffect(() => {
    const fetchUser = async () => {
      if (token && !user) {
        setIsLoading(true);
        try {
          const userData = await userService.getMe();
          setUser({
            id: userData.id,
            username: userData.username,
            balance: userData.balance,
            totalBetsPlaced: userData.totalBetsPlaced,
          });
        } catch (error) {
          console.error("Failed to fetch user data:", error);
          // If fetching user fails, clear the token
          localStorage.removeItem("token");
          setToken(null);
        } finally {
          setIsLoading(false);
        }
      }
    };

    fetchUser();
  }, [token, user]);

  const login = async (newToken: string) => {
    localStorage.setItem("token", newToken);
    setToken(newToken);
    
    // Fetch user data after login
    setIsLoading(true);
    try {
      const userData = await userService.getMe();
      setUser({
        id: userData.id,
        username: userData.username,
        balance: userData.balance,
        totalBetsPlaced: userData.totalBetsPlaced,
      });
    } catch (error) {
      console.error("Failed to fetch user data after login:", error);
      throw error;
    } finally {
      setIsLoading(false);
    }
  };

  const logout = async () => {
    try {
      await userService.logout();
    } catch (error) {
      console.error("Logout error:", error);
    } finally {
      localStorage.removeItem("token");
      setToken(null);
      setUser(null);
    }
  };

  return (
    <AuthContext.Provider value={{ user, token, login, logout, isLoading }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return context;
}