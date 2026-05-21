import React, { useState } from "react";
import { useNavigate, Link } from "react-router-dom";
import api, { setAccessToken } from "../../services/api";

const LoginPage: React.FC = () => {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleLogin = async (e?: React.FormEvent) => {
    e?.preventDefault();
    setError("");
    setLoading(true);

    try {
      const res = await api.post("/api/auth/login", { email, password });

      setAccessToken(res.data.accessToken);           // token in memory
      localStorage.setItem("photographerId", res.data.photographerId);
      navigate("/dashboard");                          // SPA navigation — no page reload

    } catch (err: any) {
      console.error("Login error:", err);

      if (err.response?.status === 429) {
        setError(err.response.data?.message || "Too many attempts. Please wait and try again.");
      } else if (err.response?.status === 401) {
        setError("Invalid email or password");
      } else if (err.response?.data?.message) {
        setError(err.response.data.message);
      } else {
        setError("Something went wrong. Please try again.");
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-wrapper">
      <div className="login-card">
        <div className="login-brand-side">
          <div className="brand-content">
            <div style={{ marginBottom: '1rem', background: 'rgba(255,255,255,0.2)', width: 'fit-content', padding: '8px 12px', borderRadius: '8px' }}>
              📸 StudioPro
            </div>
            <h1 style={{ fontSize: '2.5rem', fontWeight: 'bold', lineHeight: '1.2', margin: 0 }}>
              Manage your studio,<br /> clients, and art.
            </h1>
            <p style={{ opacity: 0.8, marginTop: '1rem' }}>
              The all-in-one platform for professional photographers to organize events and share galleries.
            </p>
          </div>
        </div>

        <div className="login-form-side">
          <div>
            <h2 style={{ margin: 0 }}>Welcome back</h2>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginTop: '0.5rem' }}>
              Enter your credentials to access your dashboard.
            </p>
          </div>

          {error && (
            <div style={{
              marginTop: '1.5rem',
              padding: '12px 16px',
              background: 'rgba(239, 68, 68, 0.1)',
              border: '1px solid rgba(239, 68, 68, 0.3)',
              borderRadius: '8px',
              color: '#ef4444',
              fontSize: '0.9rem'
            }}>
              {error}
            </div>
          )}

          <form onSubmit={handleLogin} style={{ marginTop: '2rem' }}>
            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">Email Address</label>
              <input
                type="email"
                placeholder="name@studio.com"
                value={email}
                onChange={e => setEmail(e.target.value)}
                disabled={loading}
                autoComplete="email"
              />
            </div>

            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">Password</label>
              <input
                type="password"
                placeholder="••••••••"
                value={password}
                onChange={e => setPassword(e.target.value)}
                disabled={loading}
                autoComplete="current-password"
              />
            </div>

            <button
              type="submit"
              className="btn-primary"
              style={{ width: '100%', marginTop: '1rem' }}
              disabled={loading}
            >
              {loading ? 'Signing in...' : 'Sign In'}
            </button>
          </form>

          <div style={{ marginTop: '2rem', textAlign: 'center', borderTop: '1px solid var(--border-subtle)', paddingTop: '2rem' }}>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>
              New here?{" "}
              <Link to="/signup" style={{ color: "var(--accent-primary)", fontWeight: '600' }}>
                Create an account
              </Link>
            </p>
          </div>
        </div>
      </div>
    </div>
  );
};

export default LoginPage;