import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import { authService } from '../services/authService';
import { clearAuth, getAuth, isTokenExpired, setAuth } from '../utils/storage';

const AuthContext = createContext(null);

function initialUser() {
  const stored = getAuth();
  if (stored?.token && !isTokenExpired(stored.token)) return stored;
  clearAuth();
  return null;
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(initialUser);

  const login = useCallback(async (identifier, password) => {
    const res = await authService.login(identifier, password);
    setAuth(res);
    setUser(res);
    return res;
  }, []);

  const logout = useCallback(async () => {
    try { await authService.logout(); } catch { /* token may already be invalid */ }
    clearAuth();
    setUser(null);
  }, []);

  const value = useMemo(() => ({ user, login, logout, isAuthenticated: !!user }), [user, login, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
