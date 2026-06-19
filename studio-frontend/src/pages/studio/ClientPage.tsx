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
    await api.post("/api/events", null, { params: { clientId: id, name } });
    setName("");
    loadEvents();
  };

  return (
    <div className="fade-in">

      {/* Deleting overlay */}
      {deletingEvent && (
        <div className="overlay-backdrop">
          <div className="spinner" />
          <p className="overlay-text">Deleting event…</p>
          <p className="overlay-subtext">Removing all folders and photos</p>
        </div>
      )}

      {/* Page header */}
      <div>
        <button className="btn-back" onClick={() => navigate("/dashboard")}>
          ← Dashboard
        </button>
        <div className="page-title-row">
          <div>
            <h2 className="page-title">Client Events</h2>
            <p className="page-subtitle">Manage photo sessions and collections</p>
          </div>
        </div>
      </div>

      {/* Create event */}
      <div className="card">
        <h3 style={{ marginTop: 0, marginBottom: '1rem' }}>Create New Event</h3>
        <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
          <input
            placeholder="Event name (e.g. Wedding, Pre-shoot)"
            value={name}
            onChange={e => setName(e.target.value)}
            onKeyPress={e => e.key === 'Enter' && createEvent()}
            style={{ flex: '1 1 220px' }}
          />
          <button className="btn-primary" onClick={createEvent} style={{ flexShrink: 0 }}>
            Add Event
          </button>
        </div>
      </div>

      {/* Events list */}
      <h3 style={{ margin: '2rem 0 0.75rem 0', display: 'flex', alignItems: 'center', gap: '10px' }}>
        Events
        {events.length > 0 && (
          <span style={{ fontSize: '0.8rem', fontWeight: 500, color: 'var(--text-muted)', background: 'var(--bg-input)', padding: '2px 8px', borderRadius: '6px' }}>
            {events.length}
          </span>
        )}
      </h3>

      {events.length === 0 ? (
        <div style={{ textAlign: 'center', padding: '4rem 2rem', background: 'var(--bg-input)', borderRadius: '20px', border: '2px dashed var(--border-subtle)', color: 'var(--text-muted)' }}>
          <div style={{ fontSize: '2.5rem', marginBottom: '0.75rem' }}>🗓</div>
          <p style={{ margin: 0, fontWeight: 500 }}>No events yet</p>
          <p style={{ margin: '0.25rem 0 0', fontSize: '0.85rem' }}>Create your first event above</p>
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))', gap: '1rem' }}>
          {events.map(ev => (
            <div
              key={ev.id}
              className="card"
              style={{
                marginBottom: 0,
                borderLeft: '3px solid var(--accent-primary)',
                display: 'flex',
                flexDirection: 'column',
                gap: '1rem',
                padding: '1.25rem 1.5rem',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: '0.5rem' }}>
                <div>
                  <div style={{ fontWeight: 700, fontSize: '1.05rem', marginBottom: '4px' }}>
                    📸 {ev.name}
                  </div>
                  {ev.createdAt && (
                    <div style={{ fontSize: '0.78rem', color: 'var(--text-muted)' }}>
                      {new Date(ev.createdAt).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })}
                    </div>
                  )}
                </div>
              </div>

              <div style={{ display: 'flex', gap: '8px', marginTop: 'auto' }}>
                <Link
                  to={`/event/${ev.id}`}
                  state={{ clientId: id }}
                  style={{
                    flex: 1,
                    textAlign: 'center',
                    textDecoration: 'none',
                    background: 'rgba(59, 130, 246, 0.1)',
                    color: 'var(--accent-primary)',
                    padding: '8px 12px',
                    borderRadius: '8px',
                    fontSize: '0.85rem',
                    fontWeight: 600,
                    border: '1px solid rgba(59, 130, 246, 0.2)',
                    transition: 'var(--transition)',
                  }}
                  className="event-manage-link"
                >
                  Manage →
                </Link>
                <button
                  style={{
                    background: 'rgba(239, 68, 68, 0.08)',
                    color: '#fca5a5',
                    border: '1px solid rgba(239,68,68,0.2)',
                    borderRadius: '8px',
                    padding: '8px 12px',
                    fontSize: '0.82rem',
                    fontWeight: 600,
                    cursor: 'pointer',
                    fontFamily: 'inherit',
                    transition: 'var(--transition)',
                  }}
                  onClick={async e => {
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
                  🗑
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      <style>{`
        .event-manage-link:hover {
          background: var(--accent-primary) !important;
          color: white !important;
        }
      `}</style>
    </div>
  );
};

export default ClientPage;
