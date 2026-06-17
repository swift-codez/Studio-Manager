import React, { useEffect, useState } from "react";
import { useParams, Link, useNavigate } from "react-router-dom";
import api from "../../services/api";

const ClientPage: React.FC = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const [events, setEvents] = useState<any[]>([]);
  const [name, setName] = useState("");
  const [deletingEvent, setDeletingEvent] = useState(false);

  const loadEvents = async () => {
    try {
      const res = await api.get(`/api/events/client/${id}`);
      setEvents(res.data);
    } catch (error) {
      console.error(error);
    }
  };

  useEffect(() => {
    loadEvents();
  }, [id]);

  const createEvent = async () => {
    if (!name) return;
    await api.post("/api/events", null, {
      params: { clientId: id, name }
    });
    setName("");
    loadEvents();
  };

  return (
    <div className="fade-in">
      {deletingEvent && (
        <div style={{
          position: 'fixed',
          inset: 0,
          background: 'rgba(0, 0, 0, 0.75)',
          backdropFilter: 'blur(6px)',
          zIndex: 3000,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          gap: '1.5rem',
        }}>
          <div style={{
            width: '48px',
            height: '48px',
            border: '4px solid rgba(255,255,255,0.2)',
            borderTop: '4px solid #ef4444',
            borderRadius: '50%',
            animation: 'spin 0.8s linear infinite',
          }} />
          <p style={{ color: 'white', fontSize: '1.1rem', fontWeight: 600, margin: 0 }}>
            Deleting event...
          </p>
          <p style={{ color: 'rgba(255,255,255,0.5)', fontSize: '0.85rem', margin: 0 }}>
            Removing all folders and photos
          </p>
          <style>{`@keyframes spin { to { transform: rotate(360deg); } }`}</style>
        </div>
      )}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '2rem', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <h2 style={{ margin: 0 }}>Client Events</h2>
          <span style={{ color: 'var(--text-muted)' }}>Manage photo sessions and collections</span>
        </div>
        <button className="btn-secondary" onClick={() => navigate("/dashboard")}>← Dashboard</button>
      </div>

      <div className="card">
        <h3 style={{ marginTop: 0 }}>Create New Event</h3>
        <div style={{ display: 'flex', gap: '10px', marginTop: '15px' }}>
          <input
            placeholder="Event Name (e.g. Wedding, Pre-shoot)"
            value={name}
            onChange={e => setName(e.target.value)}
          />
          <button className="btn-primary" onClick={createEvent}>Add Event</button>
        </div>
      </div>

      <h3 style={{ margin: '2rem 0 1rem 0' }}>Events</h3>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: '1rem' }}>
        {events.map(ev => (
          <div key={ev.id} className="card" style={{ marginBottom: 0, borderLeft: '4px solid var(--accent-primary)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span style={{ fontSize: '1.1rem', fontWeight: 600 }}>{ev.name}</span>
              <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                <Link
                  to={`/event/${ev.id}`}
                  state={{ clientId: id }}
                  style={{ fontSize: '0.9rem', color: 'var(--accent-primary)' }}
                >
                  Manage →
                </Link>
                <button
                  className="btn-secondary"
                  style={{ color: '#fca5a5', borderColor: 'rgba(239,68,68,0.3)', fontSize: '0.85rem', padding: '6px 14px' }}
                  onClick={async (e) => {
                    e.stopPropagation();
                    if (!window.confirm(`Delete event "${ev.name}" and all its folders and photos? This cannot be undone.`)) return;
                    setDeletingEvent(true);
                    try {
                      await api.delete(`/api/events/${ev.id}`);
                      setEvents(prev => prev.filter(event => event.id !== ev.id));
                    } finally {
                      setDeletingEvent(false);
                    }
                  }}
                >
                  🗑 Delete
                </button>
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};

export default ClientPage;
