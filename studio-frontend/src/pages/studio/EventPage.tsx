import React, { useEffect, useState } from "react";
import { useParams, useLocation, useNavigate } from "react-router-dom";
import api from "../../services/api";

const EventPage: React.FC = () => {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();

  const clientId = (location.state as any)?.clientId;

  const [folders, setFolders] = useState<any[]>([]);
  const [name, setName] = useState("");
  const [accessType, setAccessType] = useState("CLIENT");
  const [publicLink, setPublicLink] = useState("");
  const [qrImage, setQrImage] = useState("");
  const [deletingFolder, setDeletingFolder] = useState(false);

  const loadFolders = async () => {
    try {
      const res = await api.get(`/api/folders/event/${id}`);
      setFolders(res.data);
    } catch (error) {
      console.error(error);
    }
  };

  useEffect(() => {
    loadFolders();
  }, [id]);

  const generateAccess = async () => {
    try {
      const tokenRes = await api.post(`/api/access-tokens/generate/${id}/${accessType}`);
      const tokenValue = tokenRes.data.token;

      const link = `${window.location.origin}/public/${tokenValue}`;
      setPublicLink(link);

      const qrRes = await api.post(`/api/qrcode/generate/${tokenRes.data.id}`);
      setQrImage(`data:image/png;base64,${qrRes.data}`);
    } catch (err) {
      console.error(err);
      alert("Access generation failed");
    }
  };

  const copyLink = () => {
    navigator.clipboard.writeText(publicLink);
    alert("Link copied to clipboard");
  };

  const createFolder = async () => {
    if (!name) return;
    await api.post("/api/folders", null, {
      params: { eventId: id, name }
    });
    setName("");
    loadFolders();
  };

  return (
    <div className="fade-in">

      {deletingFolder && (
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
            Deleting folder...
          </p>
          <p style={{ color: 'rgba(255,255,255,0.5)', fontSize: '0.85rem', margin: 0 }}>
            This may take a moment
          </p>
          <style>{`@keyframes spin { to { transform: rotate(360deg); } }`}</style>
        </div>
      )}

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '2rem' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
          <button
            className="btn-secondary"
            onClick={() => clientId ? navigate(`/client/${clientId}`) : navigate("/dashboard")}
          >
            ← Back
          </button>
          {/* <div style={{ background: 'rgba(59, 130, 246, 0.1)', padding: '5px 15px', borderRadius: '20px', color: '#3b82f6', border: '1px solid rgba(59, 130, 246, 0.2)', fontSize: '0.8rem' }}>
            ID: {id}
          </div> */}
        </div>
        <div>
          <h2 style={{ margin: 0 }}>Event Management</h2>
          <span style={{ color: 'var(--text-muted)' }}>Organize folders and share access</span>
        </div>

      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(min(400px, 100%), 1fr))', gap: '2rem' }}>
        <div>
          <div className="card">
            <h3 style={{ marginTop: 0 }}>New Folder</h3>
            <div style={{ display: 'flex', gap: '10px', marginTop: '1rem' }}>
              <input
                placeholder="Folder Name (e.g. Highlights, Day 1)"
                value={name}
                onChange={e => setName(e.target.value)}
              />
              <button className="btn-primary" onClick={createFolder}>Add</button>
            </div>
          </div>

          <h3 style={{ margin: '2rem 0 1rem 0' }}>Folders</h3>
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            {folders.map(f => (
              <div
                key={f.id}
                className="card"
                style={{ padding: '1rem 1.5rem', display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderLeft: '4px solid var(--accent-primary)', marginBottom: 0 }}
              >
                <span
                  style={{ fontWeight: 600, fontSize: '1.1rem', color: 'var(--text-main)', cursor: 'pointer', flex: 1 }}
                  onClick={() => navigate(`/folder/${f.id}`, { state: { eventId: id } })}
                >
                  📂 {f.name}
                </span>
                {f.name.endsWith("-selected") && <span className="badge-selected">✔ Selected</span>}
                <button
                  className="btn-secondary"
                  style={{ marginLeft: '1rem', color: '#fca5a5', borderColor: 'rgba(239,68,68,0.3)', fontSize: '0.85rem', padding: '6px 14px' }}
                  onClick={async (e) => {
                    e.stopPropagation();
                    if (!window.confirm(`Delete folder "${f.name}" and all its photos? This cannot be undone.`)) return;
                    setDeletingFolder(true);
                    try {
                      await api.delete(`/api/folders/${f.id}`);
                      setFolders(prev => prev.filter(folder => folder.id !== f.id));
                    } finally {
                      setDeletingFolder(false);
                    }
                  }}
                >
                  🗑 Delete
                </button>
              </div>
            ))}
          </div>
        </div>

        <div>
          <div className="card" style={{ border: '1px solid var(--accent-primary)', boxShadow: 'var(--accent-glow)' }}>
            <h3 style={{ marginTop: 0, color: 'var(--accent-primary)' }}>🚀 Share Access</h3>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginBottom: '1.5rem' }}>
              Create a secure gallery link for your client.
            </p>

            <div style={{ marginBottom: '1.5rem' }}>
              <label className="label-text">Access Type</label>
              <select value={accessType} onChange={e => setAccessType(e.target.value)}>
                <option value="CLIENT">Client (Selection Mode)</option>
                <option value="SELF" disabled>Selfie (coming soon)</option>
                <option value="FULL" disabled>Full (coming soon)</option>
              </select>
            </div>

            <button className="btn-primary" style={{ width: '100%' }} onClick={generateAccess}>
              Generate Link & QR Code
            </button>

            {publicLink && (
              <div style={{ marginTop: '2rem', paddingTop: '2rem', borderTop: '1px solid var(--border-subtle)' }}>
                <label className="label-text">Public Link</label>
                <div style={{ display: 'flex', gap: '10px', marginBottom: '1.5rem' }}>
                  <input value={publicLink} readOnly style={{ color: '#3b82f6', background: 'rgba(59, 130, 246, 0.1)' }} />
                  <button onClick={copyLink} className="btn-secondary">Copy</button>
                </div>
                {qrImage && (
                  <div style={{ textAlign: 'center' }}>
                    <div style={{ background: 'white', padding: '10px', borderRadius: '8px', display: 'inline-block' }}>
                      <img src={qrImage} alt="QR Code" width="140" />
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};

export default EventPage;
