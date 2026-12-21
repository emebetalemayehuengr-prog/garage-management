import { create } from 'zustand';
import { api } from '../utils/api';

export const useAuthStore = create((set) => ({
  currentUser: null,
  token: localStorage.getItem('garage_token'),
  forcePasswordChange: false,
  darkMode: localStorage.getItem('garage_dark_mode') === 'true',
  isLoading: false,
  error: '',

  login: async (username, password) => {
    set({ isLoading: true, error: '' });
    try {
      const result = await api.post('/login', { username, password });
      localStorage.setItem('garage_token', result.token);
      set({ currentUser: result.user, token: result.token, isLoading: false, forcePasswordChange: result.forcePasswordChange === true });
    } catch (err) {
      set({ error: err.message || 'Login failed', isLoading: false });
      throw err;
    }
  },

  logout: () => {
    localStorage.removeItem('garage_token');
    set({ currentUser: null, token: null, forcePasswordChange: false, error: '' });
  },

  setError: (error) => set({ error }),
  setLoading: (isLoading) => set({ isLoading }),
  setForcePasswordChange: (val) => set({ forcePasswordChange: val }),

  toggleDarkMode: () => set((state) => {
    const next = !state.darkMode;
    localStorage.setItem('garage_dark_mode', String(next));
    return { darkMode: next };
  }),
}));
