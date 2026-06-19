import React, { useEffect, useState } from "react";
import { useParams, Link, useNavigate } from "react-router-dom";
import api from "../../services/api";

const PublicEventPage: React.FC = () => {
  const { token } = useParams();
  const navigate = useNavigate();
  const [event, setEvent] = useState<any>(null);
  const [folders, setFolders] = useState<any[]>([]);

  useEffect(() => {
    const registered = localStorage.getItem("gallery_registered");
    if (!registered) {
      window.location.href = `/public/${token}`;
      return;
    }
    api.get(`/api/public/${token}`).then(res => setEvent(res.data)).catch(() => alert("Invalid link"));
    api.get(`/api/public/event/${token}/folders`).then(res => setFolders(res.data)).catch(console.error);
  }, [token]);

  const getAccessLabel = (type: string) => {
    switch (type) {
      case "CLIENT": return { icon: "🔒", text: "Selection Mode" };
      case "SELF":   return { icon: "👤", text: "View Only" };
      case "FULL":   return { icon: "⭐", text: "Full Access" };
      default:       return { icon: "📸", text: "Gallery" };
    }
  };

  if (!event) return (
    <div style={{ textAlign: 'center', marginTop: '8rem', color: 'var(--text-muted)' }}>
      <div style={{ fontSize: '2.5rem', marginBottom: '1rem' }}>✨</div>
      Loading Gallery…
    </div>
  );

  const label = getAccessLabel(event.accessType);

  return (
    <div className="fade-in" style={{ maxWidth: '560px', margin: '0 auto' }}>

      {/* Back */}
      <button className="btn-back" onClick={() => navigate(`/public/${token}`)}>
        ← Back
      </button>

      {/* Hero */}
      <div style={{ textAlign: 'center', marginBottom: '2.5rem' }}>
        <div style={{ fontSize: '3rem', marginBottom: '0.75rem' }}>✨</div>
        <h1 style={{ fontSize: '2rem', fontWeight: 800, margin: '0 0 0.5rem 0', lineHeight: 1.2 }}>
          {event.event.name}
        </h1>
        <span className="access-badge">
          {label.icon} {label.text}
        </span>
        <p style={{ color: 'var(--text-muted)', marginTop: '1rem', fontSize: '0.95rem' }}>
          Welcome to your private photo collection.
        </p>
      </div>

      {/* Folder list */}
      {folders.length === 0 ? (
        <div style={{ textAlign: 'center', padding: '3rem 2rem', color: 'var(--text-muted)', background: 'var(--bg-input)', borderRadius: '16px', border: '2px dashed var(--border-subtle)' }}>
          <div style={{ fontSize: '2rem', marginBottom: '0.5rem' }}>📂</div>
          <p style={{ margin: 0 }}>No folders available yet</p>
        </div>
      ) : (
        <div>
          {folders.map(f => (
            <Link
              key={f.id}
              to={`/public/${token}/folder/${f.id}`}
              className="public-folder-card"
            >
              <span className="public-folder-card-icon">📂</span>
              <span className="public-folder-card-name">{f.name}</span>
              <span className="public-folder-card-arrow">View Gallery →</span>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
};

export default PublicEventPage;
