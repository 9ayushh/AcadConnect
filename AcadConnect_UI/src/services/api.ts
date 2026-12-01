import axios, { AxiosError } from 'axios';
import { setupMockAdapter } from '../mocks/mockAdapter';
import { ApiError } from '../types';

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api';

export const api = axios.create({
  baseURL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Setup Mock Adapter if mock mode enabled (or fallback in dev)
setupMockAdapter(api);

// Request interceptor to attach Bearer token from localStorage
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('acadconnect_token');
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Response error handler interceptor
api.interceptors.response.use(
  (response) => response,
  (error: AxiosError<{ message?: string; errors?: Record<string, string> }>) => {
    const formattedError: ApiError = {
      message: error.response?.data?.message || error.message || 'An unexpected error occurred',
      statusCode: error.response?.status,
      errors: error.response?.data?.errors,
    };

    // If 401, remove stored token
    if (error.response?.status === 401) {
      localStorage.removeItem('acadconnect_token');
    }

    return Promise.reject(formattedError);
  }
);

export default api;
