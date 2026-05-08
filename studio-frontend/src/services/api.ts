import axios from 'axios';

const api = axios.create({
  baseURL: 'http://localhost:8080',
});

api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    // If 401 and we haven't already tried to refresh
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;

      try {
        const refreshToken = localStorage.getItem('refreshToken');
        
        if (!refreshToken) {
          throw new Error('No refresh token');
        }

        // Call refresh endpoint
        const res = await axios.post('http://localhost:8080/api/auth/refresh', {
          refreshToken,
        });

        // Save new access token
        localStorage.setItem('token', res.data.accessToken);

        // Retry original request with new token
        originalRequest.headers.Authorization = `Bearer ${res.data.accessToken}`;
        return api(originalRequest);

      } catch (refreshError) {
        // Refresh failed, logout user
        localStorage.removeItem('token');
        localStorage.removeItem('refreshToken');
        localStorage.removeItem('photographerId');
        
        if (!window.location.pathname.includes('/login') && 
            !window.location.pathname.includes('/signup') && 
            !window.location.pathname.includes('/public')) {
          window.location.href = '/login';
        }
        
        return Promise.reject(refreshError);
      }
    }

    // Other 401/403 errors without refresh token
    if (error.response?.status === 401 || error.response?.status === 403) {
      localStorage.removeItem('token');
      localStorage.removeItem('refreshToken');
      localStorage.removeItem('photographerId');
      
      if (!window.location.pathname.includes('/login') && 
          !window.location.pathname.includes('/signup') && 
          !window.location.pathname.includes('/public')) {
        window.location.href = '/login';
      }
    }

    return Promise.reject(error);
  }
);

export default api;