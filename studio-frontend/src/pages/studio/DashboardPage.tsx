import React, { useEffect, useState } from "react";
import api from "../../services/api";
import { Link, useNavigate } from "react-router-dom";

const DashboardPage: React.FC = () => {
  const navigate = useNavigate();
  const [clients, setClients] = useState<any[]>([]);
  const [name, setName] = useState("");
  const [mode, setMode] = useState<"CLIENT" | "STUDIO">("CLIENT");

  const loadClients = async () => {
    try {
      const res = await api.get("/api/clients");
      setClients(res.data);
    } catch (error) {
      console.error("Failed to load clients", error);
    }
  };

  useEffect(() => {
    loadClients();
  }, []);

  const createClient = async () => {
    if (!name.trim()) return;
    try {
      await api.post("/api/clients", { name });
      setName("");
      loadClients();
    } catch (error) {
      console.error("Failed to create client", error);
    }
  };

  return (
    <div className="fade-in">
      <header style={{ marginBottom: '2.5rem' }}>
        <h1 style={{ margin: '0 0 0.5rem 0', fontSize: '1.75rem', fontWeight: 800 }}>Overview</h1>
        <p style={{ color: 'var(--text-muted)', margin: 0, fontSize: '0.95rem' }}>
          Welcome back to your photography command center.
        </p>
      </header>

      <div className="tab-container">
        <button
          className={`tab-btn ${mode === "CLIENT" ? "active" : ""}`}
          onClick={() => setMode("CLIENT")}
        >
          <span>👥</span> Clients
        </button>
        <button
          className={`tab-btn ${mode === "STUDIO" ? "active" : ""}`}
          onClick={() => setMode("STUDIO")}
        >
          <span>💼</span> Business
        </button>
      </div>

      {mode === "CLIENT" && (
        <div>
          <section className="card" style={{ padding: '2rem' }}>
            <h3 style={{ marginTop: 0, marginBottom: '1rem', fontSize: '1.25rem' }}>Quick Add Client</h3>
            <div style={{ display: "flex", gap: "12px", flexWrap: 'wrap' }}>
              <input
                placeholder="Client Name (e.g. Anderson Family)"
                value={name}
                onChange={e => setName(e.target.value)}
                style={{ flex: '1 1 250px' }}
                onKeyPress={e => e.key === 'Enter' && createClient()}
              />
              <button
                className="btn-primary"
                onClick={createClient}
                style={{ flex: '0 0 auto' }}
              >
                Create Profile
              </button>
            </div>
          </section>

          <h3 style={{ margin: "2.5rem 0 1.25rem 0", display: 'flex', alignItems: 'center', gap: '10px' }}>
            Active Clients
            <span style={{ fontSize: '0.85rem', fontWeight: 500, color: 'var(--text-muted)', background: 'var(--bg-input)', padding: '2px 8px', borderRadius: '6px' }}>
              {clients.length}
            </span>
          </h3>

          <div style={{ display: "grid", gap: "1.25rem", gridTemplateColumns: "repeat(auto-fill, minmax(320px, 1fr))" }}>
            {clients.map(c => (
              <div key={c.id} className="card" style={{ 
                display: "flex", 
                justifyContent: "space-between", 
                alignItems: "center", 
                borderLeft: '4px solid var(--accent-primary)', 
                marginBottom: 0,
                padding: '1.25rem 1.5rem'
              }}>
                <div>
                  <div style={{ fontWeight: 700, fontSize: "1.1rem", marginBottom: '4px' }}>{c.name}</div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>ID: {c.id}</div>
                </div>
                <Link to={`/client/${c.id}`} style={{ 
                  textDecoration: 'none',
                  background: 'rgba(59, 130, 246, 0.1)',
                  color: 'var(--accent-primary)',
                  padding: '8px 16px',
                  borderRadius: '8px',
                  fontSize: '0.85rem',
                  fontWeight: 600,
                  transition: 'var(--transition)'
                }} className="view-link">
                  View →
                </Link>
              </div>
            ))}
            {clients.length === 0 && (
              <div style={{ 
                gridColumn: '1/-1', 
                textAlign: 'center', 
                padding: '4rem 2rem', 
                background: 'var(--bg-input)', 
                borderRadius: '20px', 
                border: '2px dashed var(--border-subtle)',
                color: 'var(--text-muted)'
              }}>
                <div style={{ fontSize: '2.5rem', marginBottom: '1rem' }}>📭</div>
                <p style={{ margin: 0, fontWeight: 500 }}>No clients found.</p>
              </div>
            )}
          </div>
        </div>
      )}

      {mode === "STUDIO" && (
        <div style={{ display: 'grid', gap: '1.5rem', gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))' }}>
          {[
            { icon: "📄", title: "Quotations", desc: "Build professional pricing packages.", path: "/studio/quotations" },
            { icon: "🧾", title: "Invoices", desc: "Track payments and overdue accounts.", path: "/studio/bills" },
            { icon: "💸", title: "Expenses", desc: "Log equipment and travel costs.", path: "/studio/expenses" },
            { icon: "📊", title: "Revenue", desc: "Projected vs actual studio income.", path: "/studio/revenue" }
          ].map((item, idx) => (
            <div 
              key={idx} 
              className="card" 
              onClick={() => navigate(item.path)}
              style={{ display: 'flex', flexDirection: 'column', gap: '12px', cursor: 'pointer', transition: 'var(--transition)' }}
            >
              <div style={{ fontSize: '2.25rem' }}>{item.icon}</div>
              <h4 style={{ margin: 0, fontSize: '1.2rem' }}>{item.title}</h4>
              <p style={{ color: "var(--text-muted)", fontSize: '0.9rem', flex: 1, lineHeight: 1.5 }}>{item.desc}</p>
              <div style={{ fontSize: '0.85rem', color: 'var(--accent-primary)', fontWeight: 600 }}>Manage {item.title} →</div>
            </div>
          ))}
        </div>
      )}

      <style>{`
        .view-link:hover {
          background: var(--accent-primary) !important;
          color: white !important;
        }
        .card:hover {
          border-color: var(--accent-primary);
          transform: translateY(-2px);
        }
      `}</style>
    </div>
  );
};

export default DashboardPage;
