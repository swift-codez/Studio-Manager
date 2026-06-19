import React, { useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import api, { setGuestAccessToken } from "../../services/api";

/**
 * Gallery guest access — OTP verification before viewing a gallery.
 * Route: /guest/:eventId
 */
const GuestOtpPage: React.FC = () => {
  const { eventId } = useParams<{ eventId: string }>();
  const navigate = useNavigate();

  const [step, setStep] = useState<"phone" | "otp">("phone");
  const [phoneNumber, setPhoneNumber] = useState("");
  const [name, setName] = useState("");
  const [otp, setOtp] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  // ── Step 1: Request OTP ─────────────────────────────────────────────────
  const handleRequestOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    if (!phoneNumber.trim()) { setError("Phone number is required."); return; }
    setLoading(true);
    try {
      await api.post("/api/auth/guest/request-otp", { phoneNumber, eventId });
      setStep("otp");
    } catch (err: any) {
      setError(err.response?.data?.error || "Failed to send OTP. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  // ── Step 2: Verify OTP → open gallery ──────────────────────────────────
  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    if (!otp.trim()) { setError("Please enter the OTP."); return; }
    setLoading(true);
    try {
      const res = await api.post("/api/auth/guest/verify-otp", {
        phoneNumber,
        otp,
        eventId,
        name: name.trim() || undefined,
      });
      setGuestAccessToken(res.data.accessToken);
      localStorage.setItem("guestId", res.data.guestId);
      localStorage.setItem("guestEventId", res.data.eventId);
      // Navigate to the gallery for this event
      navigate(`/public/gallery/${eventId}`);
    } catch (err: any) {
      setError(err.response?.data?.error || "Invalid OTP. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-wrapper">
      <div className="card" style={{ maxWidth: '420px', width: '100%' }}>
        <h2 style={{ marginBottom: "8px" }}>View Gallery</h2>
        <p style={{ color: "var(--text-muted)", marginBottom: "24px", fontSize: '0.9rem' }}>
          {step === "phone"
            ? "Enter your phone number to receive an access code."
            : `Enter the 6-digit code sent to ${phoneNumber}.`}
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

        {/* ── Step 1 ─────────────────────────────────────────────────── */}
        {step === "phone" && (
          <form onSubmit={handleRequestOtp}>
            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">Your Name</label>
              <input
                type="text"
                placeholder="Your name (optional)"
                value={name}
                onChange={e => setName(e.target.value)}
                disabled={loading}
              />
            </div>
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
              {loading ? "Sending code..." : "Send Access Code"}
            </button>
          </form>
        )}

        {/* ── Step 2 ─────────────────────────────────────────────────── */}
        {step === "otp" && (
          <form onSubmit={handleVerifyOtp}>
            <div style={{ marginBottom: '1rem' }}>
              <label className="label-text">Access Code</label>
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
              {loading ? "Verifying..." : "Open Gallery"}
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
      </div>
    </div>
  );
};

export default GuestOtpPage;
