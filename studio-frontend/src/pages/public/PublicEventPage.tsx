import React, { useEffect, useState } from "react";
import { useParams, Link } from "react-router-dom";
import api from "../../services/api";

const PublicEventPage: React.FC = () => {
  const { token } = useParams();
  const [event, setEvent] = useState<any>(null);
  const [folders, setFolders] = useState<any[]>([]);

  const loadEvent = async () => {
    try {
      const res = await api.get(`/api/public/${token}`);
      setEvent(res.data);
    } catch (err) {
      console.error(err);
      alert("Invalid link");
    }
  };

  const loadFolders = async () => {
    try {
      const res = await api.get(`/api/public/event/${token}/folders`);
      setFolders(res.data);
    } catch (err) {
      console.error(err);
    }
  };

  useEffect(() => {

  const registered = localStorage.getItem("gallery_registered");

  if(!registered){
    window.location.href = `/public/${token}`;
    return;
  }

  loadEvent();
  loadFolders();

}, [token]);

  useEffect(() => {
    loadEvent();
    loadFolders();
  }, [token]);

  const getAccessLabel = (type: string) => {
    switch (type) {
      case "CLIENT": return "🔒 Selection Mode";
      case "SELF": return "👤 View Only";
      case "FULL": return "⭐ Full Access";
      default: return "";
    }
  };

  if (!event) return <div style={{ textAlign: 'center', marginTop: '100px' }}>Loading Gallery...</div>;

  return (
    <div className="fade-in" style={{ maxWidth: '600px', margin: '0 auto', textAlign: 'center' }}>
      <div style={{ marginBottom: '3rem' }}>
        <div style={{ fontSize: '3rem', marginBottom: '10px' }}>✨</div>
        <h1 style={{ fontSize: '2.5rem', marginBottom: '0.5rem' }}>{event.event.name}</h1>
        <div style={{ display: "inline-block", marginBottom: "1.5rem", padding: "6px 14px", borderRadius: "999px", fontSize: "0.85rem", background: "rgba(59,130,246,0.1)", color: "var(--accent-primary)", border: "1px solid rgba(59,130,246,0.2)" }}>
          {getAccessLabel(event.accessType)}
        </div>
        <p style={{ color: 'var(--text-muted)' }}>Welcome to your photo collection.</p>
      </div>

      <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
        {folders.map(f => (
          <Link key={f.id} to={`/public/${token}/folder/${f.id}`} style={{ textDecoration: 'none' }}>
            <div className="card" style={{ marginBottom: 0, padding: '1.5rem', display: 'flex', alignItems: 'center', gap: '15px', transition: 'var(--transition)' }}>
              <span style={{ fontSize: '1.5rem' }}>📂</span>
              <span style={{ fontSize: '1.2rem', color: 'var(--text-main)', fontWeight: 500 }}>{f.name}</span>
              <span style={{ marginLeft: 'auto', color: 'var(--accent-primary)' }}>View Gallery →</span>
            </div>
          </Link>
        ))}
      </div>
    </div>
  );
};

export default PublicEventPage;
