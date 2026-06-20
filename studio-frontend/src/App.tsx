import React, { useState, useEffect } from 'react';
import axios from 'axios';
import AppRoutes from './routes/AppRoutes';
import { setAccessToken } from './services/api';

const App: React.FC = () => {
  const [authReady, setAuthReady] = useState(false);

  useEffect(() => {
    // On every page load, silently restore the access token using the httpOnly cookie.
    // If the cookie is missing or expired, we just mark auth as ready without a token
    // and the user will be redirected to login by protected routes.
    axios.post(
      `${import.meta.env.VITE_API_URL}/api/auth/photographer/refresh`,
      {},
      { withCredentials: true }
    )
      .then(res => {
        setAccessToken(res.data.accessToken);
      })
      .catch(() => {
        setAccessToken(null); // not logged in, that's fine
      })
      .finally(() => {
        setAuthReady(true); // always unblock the UI
      });
  }, []);

  // Block rendering until we know the auth state.
  // Prevents protected routes from redirecting to /login
  // before the silent refresh has had a chance to complete.
  if (!authReady) {
    return (
      <div style={{
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        height: '100vh',
        background: 'var(--bg-primary, #0f0f0f)',
        color: 'var(--text-muted, #888)',
        fontSize: '0.9rem'
      }}>
        Loading...
      </div>
    );
  }

  return <AppRoutes />;
};

export default App;