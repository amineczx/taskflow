import { AuthResponse, User } from '../app/core/models';

export const USER: User = {
  id: 1,
  email: 'demo@taskflow.dev',
  username: 'demo',
  createdAt: '2026-01-01T00:00:00Z',
};

export function authResponse(suffix = '1'): AuthResponse {
  return {
    accessToken: `access-${suffix}`,
    refreshToken: `refresh-${suffix}`,
    expiresIn: 900,
    user: USER,
  };
}

export function signIn(suffix = '1'): void {
  const { accessToken, refreshToken, user } = authResponse(suffix);
  localStorage.setItem('taskflow.session', JSON.stringify({ accessToken, refreshToken, user }));
}

/** Lets the pending promises run. */
export function settle(): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve));
}
