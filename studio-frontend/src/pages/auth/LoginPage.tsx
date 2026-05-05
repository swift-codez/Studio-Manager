import React, { useState } from "react";
import { useNavigate, Link } from "react-router-dom";
import api from "../../services/api";

const LoginPage: React.FC = () => {
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");

  const handleLogin = async () => {
  try {
    const res = await api.post("/api/auth/login", {
      email,
      password,
    });

    //store token and id
    localStorage.setItem("token", res.data.token);
    localStorage.setItem("photographerId", res.data.photographerId);

    navigate("/dashboard");

  } catch (err: any) {
    console.error("Login error:", err);

    if (err.response && err.response.data && err.response.data.message) {
      alert(err.response.data.message);
    } else {
      alert("Something went wrong. Please try again.");
    }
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

          <div style={{ marginTop: '2rem' }}>
            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">Email Address</label>
              <input
                placeholder="name@studio.com"
                value={email}
                onChange={e => setEmail(e.target.value)}
              />
            </div>

            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">Password</label>
              <input
                type="password"
                placeholder="••••••••"
                value={password}
                onChange={e => setPassword(e.target.value)}
              />
            </div>

            <button className="btn-primary" style={{ width: '100%', marginTop: '1rem' }} onClick={handleLogin}>
              Sign In
            </button>
          </div>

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
