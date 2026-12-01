import api from './api';
import { ENDPOINTS } from './endpoints';
import { User } from '../types';
import { LoginFormData, RegisterFormData } from '../utils/validators';

export interface AuthResponse {
  user: User;
  token?: string;
  accessToken?: string;
}

export const authService = {
  async login(data: LoginFormData): Promise<AuthResponse> {
    const res = await api.post<AuthResponse>(ENDPOINTS.LOGIN, data);
    const token = res.data.token || res.data.accessToken;
    if (token) {
      localStorage.setItem('acadconnect_token', token);
    }
    return res.data;
  },

  async register(data: RegisterFormData): Promise<AuthResponse> {
    const res = await api.post<AuthResponse>(ENDPOINTS.REGISTER, data);
    const token = res.data.token || res.data.accessToken;
    if (token) {
      localStorage.setItem('acadconnect_token', token);
    }
    return res.data;
  },

  async getCurrentUser(): Promise<User> {
    const res = await api.get<{ user: User }>(ENDPOINTS.ME);
    return res.data.user;
  },

  async refreshToken(): Promise<AuthResponse> {
    const res = await api.post<AuthResponse>(ENDPOINTS.REFRESH);
    const token = res.data.token || res.data.accessToken;
    if (token) {
      localStorage.setItem('acadconnect_token', token);
    }
    return res.data;
  },

  async logout(): Promise<void> {
    try {
      await api.post(ENDPOINTS.LOGOUT);
    } finally {
      localStorage.removeItem('acadconnect_token');
    }
  },
};
