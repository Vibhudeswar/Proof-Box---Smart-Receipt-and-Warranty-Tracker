import { createContext, useContext, useEffect, useState } from 'react';
import { authService } from '../services/authService';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('proofbox_user');
    return saved ? JSON.parse(saved) : null;
  });
  const [token, setToken] = useState(() => localStorage.getItem('proofbox_token'));
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('proofbox_token')));

  useEffect(() => {
    const verifyToken = async () => {
      if (!token) {
        setLoading(false);
        return;
      }
      try {
        const me = await authService.getCurrentUser();
        setUser(me);
        localStorage.setItem('proofbox_user', JSON.stringify(me));
      } catch {
        localStorage.removeItem('proofbox_token');
        localStorage.removeItem('proofbox_user');
        setToken(null);
        setUser(null);
      } finally {
        setLoading(false);
      }
    };
    verifyToken();
  }, [token]);

  const setSession = (authResponse) => {
    localStorage.setItem('proofbox_token', authResponse.token);
    localStorage.setItem('proofbox_user', JSON.stringify(authResponse.user));
    setToken(authResponse.token);
    setUser(authResponse.user);
  };

  const login = async (credentials) => {
    const response = await authService.login(credentials);
    setSession(response);
    return response;
  };

  const register = async (payload) => {
    const response = await authService.register(payload);
    setSession(response);
    return response;
  };

  const logout = async () => {
    await authService.logout();
    localStorage.removeItem('proofbox_token');
    localStorage.removeItem('proofbox_user');
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, token, loading, isAuthenticated: Boolean(token && user), login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
