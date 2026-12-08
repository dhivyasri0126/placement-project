import { createContext, useContext } from 'react';
import type { User, AuthResponse } from '../types/auth';

export interface AuthContextType {
  user: User | null;
  token: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (authData: AuthResponse) => void;
  logout: () => Promise<void>;
}

export const AuthContext = createContext<AuthContextType | undefined>(undefined);

/**
 * Calculates the proactive refresh delay before token expiration.
 *
 * @param expiresInMs Token validity in milliseconds from the backend.
 * @returns Delay in milliseconds before triggering the refresh request.
 *
 * Formula Rationale:
 * - Buffer: min(60,000ms, lifetime * 0.20).
 *   Refreshing 1 minute (or 20% for short tokens) prior to expiry avoids 401 errors
 *   caused by clock skew, in-flight latency, or concurrent requests.
 * - Guard: max(lifetime - buffer, 5,000ms) to ensure non-negative delay and prevent rapid loops.
 */
export const calculateRefreshDelay = (expiresInMs?: number): number => {
  const lifetime = expiresInMs && expiresInMs > 0 ? expiresInMs : 15 * 60 * 1000;
  const buffer = Math.min(60 * 1000, lifetime * 0.2);
  const delay = lifetime - buffer;
  return Math.max(delay, 5000);
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
