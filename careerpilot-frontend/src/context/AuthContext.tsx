import React, { useState, useEffect, useRef, useCallback } from 'react';
import type { User, AuthResponse } from '../types/auth';
import { apiClient, setAuthToken, registerAuthCallbacks, unregisterAuthCallbacks } from '../api/client';
import { AuthContext, calculateRefreshDelay } from './authContextStore';

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  // In-memory token strictly stored in React state (mitigates XSS)
  const [token, setToken] = useState<string | null>(null);
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const refreshTimeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const scheduleSilentRefreshRef = useRef<(expiresInMs?: number) => void>(() => {});

  const clearTimer = useCallback(() => {
    if (refreshTimeoutRef.current) {
      clearTimeout(refreshTimeoutRef.current);
      refreshTimeoutRef.current = null;
    }
  }, []);

  const handleAuthFailure = useCallback(() => {
    clearTimer();
    setToken(null);
    setAuthToken(null);
    setUser(null);

    // Clean up any legacy localStorage tokens from older versions
    localStorage.removeItem('careerpilot_token');
    localStorage.removeItem('careerpilot_refresh_token');
    localStorage.removeItem('careerpilot_user');
  }, [clearTimer]);

  const handleAuthSuccess = useCallback((authData: AuthResponse) => {
    const userData: User = {
      id: authData.userId,
      name: authData.name,
      email: authData.email,
      role: authData.role,
    };

    setToken(authData.accessToken);
    setAuthToken(authData.accessToken);
    setUser(userData);

    scheduleSilentRefreshRef.current(authData.expiresIn);
  }, []);

  const scheduleSilentRefresh = useCallback((expiresInMs?: number) => {
    clearTimer();
    const delay = calculateRefreshDelay(expiresInMs);

    refreshTimeoutRef.current = setTimeout(async () => {
      try {
        const response = await apiClient.post<AuthResponse>('/auth/refresh');
        handleAuthSuccess(response.data);
      } catch {
        handleAuthFailure();
      }
    }, delay);
  }, [clearTimer, handleAuthSuccess, handleAuthFailure]);

  useEffect(() => {
    scheduleSilentRefreshRef.current = scheduleSilentRefresh;
  }, [scheduleSilentRefresh]);

  const login = useCallback((authData: AuthResponse) => {
    handleAuthSuccess(authData);
  }, [handleAuthSuccess]);

  const logout = useCallback(async () => {
    try {
      // Backend /auth/logout invalidates the HttpOnly cookie by setting Max-Age=0
      await apiClient.post('/auth/logout');
    } catch {
      // Ignore network errors on logout to ensure client state is always cleared
    } finally {
      handleAuthFailure();
    }
  }, [handleAuthFailure]);

  // Synchronize with Axios interceptor events and trigger silent refresh on initial application mount
  useEffect(() => {
    registerAuthCallbacks(handleAuthSuccess, handleAuthFailure);

    let isMounted = true;

    const initializeAuth = async () => {
      try {
        // App initialization: check if browser has a valid HttpOnly refresh token cookie
        const response = await apiClient.post<AuthResponse>('/auth/refresh');
        if (isMounted) {
          handleAuthSuccess(response.data);
        }
      } catch {
        if (isMounted) {
          handleAuthFailure();
        }
      } finally {
        if (isMounted) {
          setIsLoading(false);
        }
      }
    };

    initializeAuth();

    return () => {
      isMounted = false;
      unregisterAuthCallbacks();
      clearTimer();
    };
  }, [handleAuthSuccess, handleAuthFailure, clearTimer]);

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isAuthenticated: !!token && !!user,
        isLoading,
        login,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};
