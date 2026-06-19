import React, { useState } from "react";
import { useNavigate, Link } from "react-router-dom";
import api, { setAccessToken } from "../../services/api";

type Step = "phone" | "otp" | "complete";

const SignupPage: React.FC = () => {
  const navigate = useNavigate();

  const [step, setStep] = useState<Step>("phone");
  const [phoneNumber, setPhoneNumber] = useState("");
  const [otp, setOtp] = useState("");
  const [signupToken, setSignupToken] = useState("");
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  // ── Step 1: Request OTP ─────────────────────────────────────────────────
  const handleRequestOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    if (!phoneNumber.trim()) { setError("Phone number is required."); return; }
    setLoading(true);
    try {
      await api.post("/api/auth/photographer/signup/request-otp", { phoneNumber });
      setStep("otp");
    } catch (err: any) {
      setError(err.response?.data?.error || "Failed to send OTP. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  // ── Step 2: Verify OTP ──────────────────────────────────────────────────
  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    if (!otp.trim()) { setError("Please enter the OTP."); return; }
    setLoading(true);
    try {
      const res = await api.post("/api/auth/photographer/signup/verify-otp", { phoneNumber, otp });
      setSignupToken(res.data.signupToken);
      setStep("complete");
    } catch (err: any) {
      setError(err.response?.data?.error || "Invalid OTP. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  // ── Step 3: Complete signup ─────────────────────────────────────────────
  const handleComplete = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    if (!username.trim() || !password.trim()) { setError("All fields are required."); return; }
    if (password.length < 8) { setError("Password must be at least 8 characters."); return; }
    setLoading(true);
    try {
      const res = await api.post("/api/auth/photographer/signup/complete", {
        signupToken,
        username,
        password,
      });
      setAccessToken(res.data.accessToken);
      localStorage.setItem("photographerId", res.data.photographerId);
      navigate("/dashboard");
    } catch (err: any) {
      setError(err.response?.data?.error || "Signup failed. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  const stepLabel = step === "phone" ? "Step 1 of 3" : step === "otp" ? "Step 2 of 3" : "Step 3 of 3";

  return (
    <div className="auth-wrapper">
      <div className="card" style={{ maxWidth: '440px', width: '100%' }}>
        <div style={{ marginBottom: '8px', fontSize: '0.8rem', color: 'var(--text-muted)', fontWeight: 600 }}>
          {stepLabel}
        </div>
        <h2 style={{ marginBottom: "8px" }}>Create Account</h2>
        <p style={{ color: "var(--text-muted)", marginBottom: "24px", fontSize: '0.9rem' }}>
          {step === "phone" && "Enter your phone number to get started."}
          {step === "otp" && `Enter the 6-digit code we sent to ${phoneNumber}.`}
          {step === "complete" && "Almost done — choose your username and password."}
        </p>

        {error && (
          <div style={{
            padding: '12px 16px',
            background: 'rgba(239, 68, 68, 0.1)',
            border: '1px solid rgba(239, 68, 68, 0.3)',
            borderRadius: '8px',
            color: '#ef4444',
            fontSize: '0.9rem',
            marginBottom: '16px'
          }}>
            {error}
          </div>
        )}

        {/* ── Step 1: Phone ──────────────────────────────────────────── */}
        {step === "phone" && (
          <form onSubmit={handleRequestOtp}>
            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">Phone Number</label>
              <input
                type="tel"
                placeholder="+919876543210"
                value={phoneNumber}
                onChange={e => setPhoneNumber(e.target.value)}
                disabled={loading}
                autoComplete="tel"
              />
            </div>
            <button className="btn-primary" type="submit" style={{ width: '100%' }} disabled={loading}>
              {loading ? "Sending OTP..." : "Send OTP"}
            </button>
          </form>
        )}

        {/* ── Step 2: OTP ────────────────────────────────────────────── */}
        {step === "otp" && (
          <form onSubmit={handleVerifyOtp}>
            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">6-Digit OTP</label>
              <input
                type="text"
                placeholder="123456"
                value={otp}
                onChange={e => setOtp(e.target.value)}
                maxLength={6}
                disabled={loading}
                autoComplete="one-time-code"
                inputMode="numeric"
              />
            </div>
            <button className="btn-primary" type="submit" style={{ width: '100%' }} disabled={loading}>
              {loading ? "Verifying..." : "Verify OTP"}
            </button>
            <button
              type="button"
              style={{ width: '100%', marginTop: '8px', background: 'none', border: 'none', color: 'var(--text-muted)', cursor: 'pointer', fontSize: '0.85rem' }}
              onClick={() => { setStep("phone"); setOtp(""); setError(""); }}
            >
              &larr; Change phone number
            </button>
          </form>
        )}

        {/* ── Step 3: Complete ───────────────────────────────────────── */}
        {step === "complete" && (
          <form onSubmit={handleComplete}>
            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">Username</label>
              <input
                type="text"
                placeholder="your_username"
                value={username}
                onChange={e => setUsername(e.target.value)}
                disabled={loading}
                autoComplete="username"
              />
            </div>
            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">Password</label>
              <input
                type="password"
                placeholder="min. 8 characters"
                value={password}
                onChange={e => setPassword(e.target.value)}
                disabled={loading}
                autoComplete="new-password"
              />
            </div>
            <button className="btn-primary" type="submit" style={{ width: '100%' }} disabled={loading}>
              {loading ? "Creating account..." : "Create Account"}
            </button>
          </form>
        )}

        <p style={{ marginTop: "24px", textAlign: "center", fontSize: '0.9rem' }}>
          Already have an account?{" "}
          <Link to="/login" style={{ color: "var(--accent-primary)", fontWeight: '600' }}>
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
};

export default SignupPage;
