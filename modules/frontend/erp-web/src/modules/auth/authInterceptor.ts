import { AxiosInstance } from 'axios';

export function setupAuthInterceptor(apiClient: AxiosInstance) {
  // Request interceptor
  apiClient.interceptors.request.use((config) => {
    const token = localStorage.getItem('jwt_token');
    if (token && config.headers) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  });

  // Response interceptor
  apiClient.interceptors.response.use(
    (response) => response,
    (error) => {
      // If 401 Unauthorized, clear storage and hard redirect to login
      if (error.response?.status === 401) {
        localStorage.removeItem('jwt_token');
        localStorage.removeItem('jwt_roles');
        // Only redirect if not already on the login page
        if (window.location.pathname !== '/login') {
            window.location.href = '/login';
        }
      }
      return Promise.reject(error);
    }
  );
}
