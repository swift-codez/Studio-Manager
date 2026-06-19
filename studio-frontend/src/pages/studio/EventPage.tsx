import React, { useEffect, useState } from "react";
import { useParams, useLocation, useNavigate } from "react-router-dom";
import api from "../../services/api";

const EventPage: React.FC = () => {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();

  // clientId may come from router state (normal navigation) or from the API
  // (direct URL / page refresh — state is in-memory and lost on refresh)
  const [clientId, setClientId] = useState<string | undefined>(
    (location.state as any)?.clientId
  );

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
    if (!clientId) {
      api.get(`/api/events/${id}`)
        .then(res => setClientId(res.data.client?.id))
        .catch(() => {});
    }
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
    await api.post("/api/folders", null, { params: { eventId: id, name } });
    setName("");
    loadFolders();
  };

  const handleBack = () => {
    if (clientId) navigate(`/client/${clientId}`);
    else navigate("/dashboard");
  };

  return (
    <div className="fade-in">

      {/* Deleting overlay */}
      {deletingFolder && (
        <div className="overlay-backdrop">
          <div className="spinner" />
          <p className="overlay-text">Deleting folder…</p>
          <p className="overlay-subtext">This may take a moment</p>
        </div>
      )}

      {/* Page header */}
      <div>
        <button className="btn-back" onClick={handleBack}>
          ← Back to Client
        </button>
        <div className="page-title-row">
          <div>
            <h2 className="page-title">Event Management</h2>
            <p className="page-subtitle">Organize folders and share access with your client</p>
          </div>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(min(380px, 100%), 1fr))', gap: '2rem' }}>

        {/* Left column — folders */}
        <div>
          <div className="card">
            <h3 style={{ marginTop: 0, marginBottom: '1rem' }}>New Folder</h3>
            <div style={{ display: 'flex', gap: '10px' }}>
              <input
                placeholder="Folder name (e.g. Highlights, Day 1)"
                value={name}
                onChange={e => setName(e.target.value)}
                onKeyPress={e => e.key === 'Enter' && createFolder()}
              />
              <button className="btn-primary" onClick={createFolder} style={{ flexShrink: 0 }}>
                Add
              </button>
            </div>
          </div>

          <h3 style={{ margin: '2rem 0 0.75rem 0', display: 'flex', alignItems: 'center', gap: '10px' }}>
            Folders
            {folders.length > 0 && (
              <span style={{ fontSize: '0.8rem', fontWeight: 500, color: 'var(--text-muted)', background: 'var(--bg-input)', padding: '2px 8px', borderRadius: '6px' }}>
                {folders.length}
              </span>
            )}
          </h3>

          {folders.length === 0 ? (
            <div className="folder-empty">
              <span className="folder-empty-icon">📂</span>
              <p style={{ margin: 0, fontWeight: 500 }}>No folders yet</p>
              <p style={{ margin: '0.25rem 0 0 0', fontSize: '0.85rem' }}>Create your first folder above</p>
            </div>
          ) : (
            <div>
              {folders.map(f => (
                <div key={f.id} className="folder-row" onClick={() => navigate(`/folder/${f.id}`, { state: { eventId: id } })}>
                  <span className="folder-row-icon">📂</span>
                  <span className="folder-row-name">{f.name}</span>
                  {f.name.endsWith("-selected") && <span className="badge-selected">✔ Selected</span>}
                  <span className="folder-row-arrow">View →</span>
                  <button
                    className="folder-row-delete"
                    onClick={async e => {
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
                    🗑
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Right column — share access */}
        <div>
          <div className="share-card">
            <h3 className="share-card-title">🚀 Share Access</h3>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginBottom: '1.5rem', marginTop: '0.25rem' }}>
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
              <div style={{ marginTop: '1.75rem', paddingTop: '1.75rem', borderTop: '1px solid var(--border-subtle)' }}>
                <label className="label-text">Public Link</label>
                <div className="link-display">
                  <input value={publicLink} readOnly />
                  <button onClick={copyLink} className="btn-secondary" style={{ flexShrink: 0 }}>Copy</button>
                </div>

                {qrImage && (
                  <div className="qr-wrapper">
                    <div className="qr-inner">
                      <img src={qrImage} alt="QR Code" width="140" />
                    </div>
                    <p style={{ color: 'var(--text-muted)', fontSize: '0.8rem', marginTop: '0.75rem' }}>
                      Scan to open gallery
                    </p>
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
