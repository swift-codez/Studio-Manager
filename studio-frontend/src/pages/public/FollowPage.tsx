import React, { useState, useEffect } from "react";
import { useParams, useNavigate } from "react-router-dom";
import api from "../../services/api";

const FollowPage: React.FC = () => {
  const { token } = useParams();
  const navigate = useNavigate();
  const [showContinue, setShowContinue] = useState(false);
  const [instagramUrl, setInstagramUrl] = useState("");

  useEffect(() => {
    const timer = setTimeout(() => {
      setShowContinue(true);
    }, 7000);
    return () => clearTimeout(timer);
  }, []);

  useEffect(() => {
    const fetchProfile = async () => {
      try {
        const res = await api.get(`/api/public/profile/${token}`);
        setInstagramUrl(res.data.socialmediaUrl);
      } catch (err) {
        console.error("Failed to load profile", err);
      }
    };

    if (token) fetchProfile();
  }, [token]);

  const openInstagram = () => {
    if (!instagramUrl) {
      alert("Instagram not set by photographer");
      return;
    }

    let url = instagramUrl;

    // optional safety
    if (!url.startsWith("http")) {
      url = `https://instagram.com/${url}`;
    }

    window.open(url, "_blank");
  };

  const continueToGallery = () => {
    navigate(`/public/${token}/gallery`);
  };

  return (
    <div className="auth-wrapper">
      <div className="login-card" style={{ maxWidth: '600px', minHeight: 'auto', padding: '3rem', flexDirection: 'column', textAlign: 'center', position: 'relative' }}>
        <button
          className="btn-back"
          onClick={() => navigate(`/public/${token}`)}
          style={{ position: 'absolute', top: '1.25rem', left: '1.25rem', marginBottom: 0 }}
        >
          ← Back
        </button>
        <div style={{ marginBottom: '2rem' }}>
          <div style={{
            width: '80px',
            height: '80px',
            background: 'var(--accent-gradient)',
            borderRadius: '50%',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: '2rem',
            margin: '0 auto 1.5rem'
          }}>
            📸
          </div>
          <h2 style={{ fontSize: '1.8rem', fontWeight: '700', marginBottom: '1rem' }}>
            One Last Step!
          </h2>
          <p style={{ color: 'var(--text-muted)', lineHeight: '1.6' }}>
            Follow our Instagram page to stay updated with our latest work and get exclusive access to your gallery.
          </p>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem', width: '100%' }}>
          <button
            className="btn-primary"
            onClick={openInstagram}
            style={{ width: '100%', padding: '1rem' }}
          >
            Follow on Instagram
          </button>

          {showContinue ? (
            <button
              className="btn-secondary fade-in"
              onClick={continueToGallery}
              style={{ width: '100%', padding: '1rem', borderStyle: 'dashed' }}
            >
              Continue to Gallery
            </button>
          ) : (
            <div style={{ marginTop: '1rem', color: 'var(--text-muted)', fontSize: '0.85rem' }}>
              FOLLOW US TO UNLOCK YOUR GALLERY
            </div>
          )}
        </div>

        <div style={{ marginTop: '2rem', paddingTop: '2rem', borderTop: '1px solid var(--border-subtle)' }}>
          <p style={{ color: 'var(--text-muted)', fontSize: '0.8rem' }}>
            Thank you for supporting our photography studio!
          </p>
        </div>
      </div>
    </div>
  );
};

export default FollowPage;
