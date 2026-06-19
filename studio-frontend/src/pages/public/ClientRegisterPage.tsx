import React, { useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import api from "../../services/api";

const ClientRegisterPage: React.FC = () => {
  const { token } = useParams();
  const navigate   = useNavigate();

  // step 1 = name+phone, step 2 = OTP entry
  const [step, setStep]       = useState<1 | 2>(1);
  const [name, setName]       = useState("");
  const [phone, setPhone]     = useState("");
  const [otp, setOtp]         = useState("");
  const [loading, setLoading] = useState(false);
  const [cooldown, setCooldown] = useState(0);

  // ── Step 1: send OTP ─────────────────────────────────────────────────────
  const sendOtp = async () => {
    if (!name.trim()) { alert("Please enter your name."); return; }
    if (!phone.trim()) { alert("Please enter your phone number."); return; }

    setLoading(true);
    try {
      await api.post("/api/public/send-otp", { name, phone, token });
      setStep(2);
      startCooldown(60);
    } catch (err: any) {
      const msg = err.response?.data?.error ?? "Failed to send OTP. Please try again.";
      alert(msg);
    } finally {
      setLoading(false);
    }
  };

  // ── Step 2: verify OTP + register ────────────────────────────────────────
  const verify = async () => {
    if (!otp.trim() || otp.length !== 6) {
      alert("Please enter the 6-digit code.");
      return;
    }

    setLoading(true);
    try {
      await api.post("/api/public/register", { name, phone, otp, token });
      localStorage.setItem("gallery_registered", "true");
      navigate(`/public/${token}/follow`);
    } catch (err: any) {
      const msg = err.response?.data?.error ?? "Verification failed. Please check your code.";
      alert(msg);
    } finally {
      setLoading(false);
    }
  };

  // ── Resend cooldown timer ────────────────────────────────────────────────
  const startCooldown = (seconds: number) => {
    setCooldown(seconds);
    const interval = setInterval(() => {
      setCooldown(prev => {
        if (prev <= 1) { clearInterval(interval); return 0; }
        return prev - 1;
      });
    }, 1000);
  };

  const resendOtp = async () => {
    if (cooldown > 0) return;
    setLoading(true);
    try {
      await api.post("/api/public/send-otp", { name, phone, token });
      startCooldown(60);
    } catch (err: any) {
      const msg = err.response?.data?.error ?? "Could not resend code.";
      alert(msg);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-wrapper">
      <div className="login-card">

        {/* Left brand panel */}
        <div className="register-brand-side">
          <div className="brand-content">
            <div style={{ marginBottom: '1rem', background: 'rgba(255,255,255,0.2)', width: 'fit-content', padding: '8px 12px', borderRadius: '8px' }}>
              📸 StudioPro Gallery
            </div>
            <h1 style={{ fontSize: '2.5rem', fontWeight: 'bold', lineHeight: '1.2', margin: 0 }}>
              Access your<br /> private gallery.
            </h1>
            <p style={{ opacity: 0.8, marginTop: '1rem' }}>
              {step === 1
                ? "Enter your name and phone number to receive a one-time access code."
                : "A 6-digit code was sent to your phone. Enter it below to continue."}
            </p>
          </div>
        </div>

        {/* Right form panel */}
        <div className="login-form-side">

          {step === 1 ? (
            <>
              <div>
                <h2 style={{ margin: 0 }}>Register to View</h2>
                <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginTop: '0.5rem' }}>
                  We'll send a verification code to your phone.
                </p>
              </div>

              <div style={{ marginTop: '2rem' }}>
                <div style={{ marginBottom: '1.5rem' }}>
                  <label className="label-text">Full Name</label>
                  <input
                    placeholder="John Doe"
                    value={name}
                    onChange={e => setName(e.target.value)}
                    disabled={loading}
                  />
                </div>

                <div style={{ marginBottom: '1.5rem' }}>
                  <label className="label-text">Phone Number</label>
                  <input
                    placeholder="+1 (555) 000-0000"
                    value={phone}
                    onChange={e => setPhone(e.target.value)}
                    onKeyDown={e => e.key === "Enter" && sendOtp()}
                    disabled={loading}
                  />
                </div>

                <button
                  className="btn-primary"
                  style={{ width: '100%', marginTop: '1rem' }}
                  onClick={sendOtp}
                  disabled={loading}
                >
                  {loading ? "Sending code…" : "Send Verification Code"}
                </button>
              </div>
            </>
          ) : (
            <>
              <div>
                <h2 style={{ margin: 0 }}>Enter your code</h2>
                <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginTop: '0.5rem' }}>
                  Sent to <strong>{phone}</strong>.{" "}
                  <button
                    onClick={() => setStep(1)}
                    style={{ background: 'none', border: 'none', color: 'var(--accent-primary)', cursor: 'pointer', padding: 0, fontSize: '0.9rem' }}
                  >
                    Change number
                  </button>
                </p>
              </div>

              <div style={{ marginTop: '2rem' }}>
                <div style={{ marginBottom: '1.5rem' }}>
                  <label className="label-text">6-Digit Code</label>
                  <input
                    placeholder="123456"
                    value={otp}
                    maxLength={6}
                    inputMode="numeric"
                    pattern="[0-9]*"
                    onChange={e => setOtp(e.target.value.replace(/\D/g, ""))}
                    onKeyDown={e => e.key === "Enter" && verify()}
                    disabled={loading}
                    style={{ letterSpacing: '0.3em', fontSize: '1.4rem', textAlign: 'center' }}
                  />
                </div>

                <button
                  className="btn-primary"
                  style={{ width: '100%', marginTop: '1rem' }}
                  onClick={verify}
                  disabled={loading}
                >
                  {loading ? "Verifying…" : "Continue to Gallery"}
                </button>

                <div style={{ marginTop: '1.25rem', textAlign: 'center' }}>
                  {cooldown > 0 ? (
                    <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>
                      Resend code in {cooldown}s
                    </p>
                  ) : (
                    <button
                      onClick={resendOtp}
                      disabled={loading}
                      style={{ background: 'none', border: 'none', color: 'var(--accent-primary)', cursor: 'pointer', fontSize: '0.9rem' }}
                    >
                      Resend code
                    </button>
                  )}
                </div>
              </div>
            </>
          )}

          <div style={{ marginTop: '2rem', textAlign: 'center', borderTop: '1px solid var(--border-subtle)', paddingTop: '2rem' }}>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>
              By continuing, you agree to our terms of service and privacy policy.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
};

export default ClientRegisterPage;
