import React, { useEffect, useState } from "react";
import { useParams, Link } from "react-router-dom";
import api from "../../services/api";

const ClientPage: React.FC = () => {
  const { id } = useParams();
  const [events, setEvents] = useState<any[]>([]);
  const [name, setName] = useState("");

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
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '2rem', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <h2 style={{ margin: 0 }}>Client Events</h2>
          <span style={{ color: 'var(--text-muted)' }}>Manage photo sessions and collections</span>
        </div>
        <Link to="/dashboard">
          <button className="btn-secondary">← Dashboard</button>
        </Link>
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
        {events.map(e => (
          <div key={e.id} className="card" style={{ marginBottom: 0, borderLeft: '4px solid var(--accent-primary)' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span style={{ fontSize: '1.1rem', fontWeight: 600 }}>{e.name}</span>
              <Link to={`/event/${e.id}`} style={{ fontSize: '0.9rem', color: 'var(--accent-primary)' }}>
                Manage →
              </Link>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};

export default ClientPage;
