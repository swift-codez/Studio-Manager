import axios from 'axios';

// ── Photographer auth state (in-memory only) ──────────────────────────────
let photographerAccessToken: string | null = null;

export const setAccessToken = (token: string | null) => {
  photographerAccessToken = token;
};
export const getAccessToken = () => photographerAccessToken;

// ── Guest auth state (in-memory only) ────────────────────────────────────
let guestAccessToken: string | null = null;
export const setGuestAccessToken = (token: string | null) => {
  guestAccessToken = token;
};
export const getGuestAccessToken = () => guestAccessToken;

// ─────────────────────────────────────────────────────────────────────────

const BASE_URL = import.meta.env.VITE_API_URL as string;

const api = axios.create({
  baseURL: BASE_URL,
  withCredentials: true, // sends httpOnly cookie automatically
});

api.interceptors.request.use(
  (config) => {
    // Prefer photographer token; guest token used when no photographer session active
    const token = photographerAccessToken ?? guestAccessToken;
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

    // Don't retry on auth endpoints — a 401 there is intentional (wrong OTP, bad creds, etc.)
    const isAuthEndpoint = originalRequest.url?.includes('/api/auth/');

    if (error.response?.status === 401 && !originalRequest._retry && !isAuthEndpoint) {
      originalRequest._retry = true;

      // Determine which refresh endpoint to use
      const isGuestRequest = !photographerAccessToken && !!guestAccessToken;
      const refreshUrl = isGuestRequest
        ? `${BASE_URL}/api/auth/guest/refresh`
        : `${BASE_URL}/api/auth/photographer/refresh`;

      try {
        const res = await axios.post(refreshUrl, {}, { withCredentials: true });

        if (isGuestRequest) {
          setGuestAccessToken(res.data.accessToken);
        } else {
          setAccessToken(res.data.accessToken);
        }

        originalRequest.headers.Authorization = `Bearer ${res.data.accessToken}`;
        return api(originalRequest);

      } catch (refreshError) {
        // Both sessions expired — clear everything and redirect to login
        setAccessToken(null);
        setGuestAccessToken(null);
        localStorage.removeItem('photographerId');

        const path = window.location.pathname;
        if (!path.includes('/login') && !path.includes('/signup') && !path.includes('/public') && !path.includes('/guest')) {
          window.location.href = '/login';
        }

        return Promise.reject(refreshError);
      }
    }

    return Promise.reject(error);
  }
);

export default api;
