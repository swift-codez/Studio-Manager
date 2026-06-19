import React, { useEffect, useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import api from "../../services/api";

const PublicFolderPage: React.FC = () => {
  const { folderId, token } = useParams();
  const navigate = useNavigate();

  const [photos, setPhotos] = useState<any[]>([]);
  const [selectionMode, setSelectionMode] = useState(false);
  const [selections, setSelections] = useState<Record<number, string>>({});
  const [folder, setFolder] = useState<any>(null);
  const [accessType, setAccessType] = useState<string | null>(null);
  const [previewPhoto, setPreviewPhoto] = useState<any>(null);
  const [previewLoaded, setPreviewLoaded] = useState(false);
  const [visibleCount, setVisibleCount] = useState(12);

  useEffect(() => {
    const fetchData = async () => {
      try {
        const [folderRes, accessRes, photosRes, selRes] = await Promise.all([
          api.get(`/api/folders/${folderId}`),
          api.get(`/api/public/${token}`),
          api.get(`/api/public/folder/${token}/${folderId}`),
          api.get(`/api/selections/folder/${folderId}/${token}`),
        ]);

        setFolder(folderRes.data);
        setAccessType(accessRes.data.accessType);
        setPhotos(photosRes.data);

        const map: Record<number, string> = {};
        selRes.data.forEach((s: any) => { map[s.photo.id] = s.status; });
        setSelections(map);
      } catch (err) {
        console.error(err);
      }
    };
    fetchData();
  }, [folderId, token]);

  useEffect(() => {
    const handleScroll = () => {
      if (window.innerHeight + window.scrollY >= document.body.offsetHeight - 500) {
        setVisibleCount(prev => prev + 12);
      }
    };
    window.addEventListener("scroll", handleScroll);
    return () => window.removeEventListener("scroll", handleScroll);
  }, []);

  useEffect(() => { setPreviewLoaded(false); }, [previewPhoto]);

  const canSelect = accessType === "CLIENT" && folder?.parentFolder === null;

  const selectedCount = Object.values(selections).filter(s => s === "SELECTED").length;

  const saveSelection = async (photoId: number, status: string) => {
    try {
      await api.post("/api/selections", null, { params: { photoId, token, status } });
      setSelections(prev => ({ ...prev, [photoId]: status }));
    } catch {
      alert("Action failed");
    }
  };

  const finalizeSelection = async () => {
    try {
      await api.post(`/api/selections/finalize/${folderId}/${token}`);
      alert("Selection saved!");
      setSelectionMode(false);
    } catch {
      alert("Finalize failed");
    }
  };

  return (
    <div className="fade-in">

      {/* Lightbox */}
      {previewPhoto && (
        <div className="image-lightbox" onClick={() => setPreviewPhoto(null)}>
          <div className="lightbox-content" onClick={e => e.stopPropagation()}>
            <button className="lightbox-close" onClick={() => setPreviewPhoto(null)}>×</button>
            {!previewLoaded && <div style={{ color: "white", padding: "2rem" }}>Loading…</div>}
            <img
              src={previewPhoto.compressedUrl}
              alt="Preview"
              onLoad={() => setPreviewLoaded(true)}
              style={{ display: previewLoaded ? "block" : "none" }}
            />
          </div>
        </div>
      )}

      {/* Back */}
      <button className="btn-back" onClick={() => navigate(`/public/${token}/gallery`)}>
        ← Back to Gallery
      </button>

      {/* Header */}
      <div className="page-title-row">
        <div>
          <h2 className="page-title">{folder?.name ?? "Gallery"}</h2>
          <p className="page-subtitle">{photos.length} photo{photos.length !== 1 ? 's' : ''}</p>
        </div>

        {canSelect && (
          <div className="page-actions">
            {selectionMode ? (
              <button className="btn-primary" onClick={finalizeSelection}>
                ✓ Save Selection ({selectedCount})
              </button>
            ) : (
              <button className="btn-secondary" onClick={() => setSelectionMode(true)}>
                {selectedCount > 0 ? `Refine Selection (${selectedCount})` : "Start Selection"}
              </button>
            )}
            {selectionMode && (
              <button className="btn-secondary" onClick={() => setSelectionMode(false)}>
                Cancel
              </button>
            )}
          </div>
        )}
      </div>

      {/* Gallery */}
      <div className="grid-gallery">
        {photos.slice(0, visibleCount).map(p => {
          const isSelected = selections[p.id] === "SELECTED";
          const isSkipped  = selections[p.id] === "SKIPPED";

          return (
            <div
              key={p.id}
              className="photo-item"
              style={{
                border: isSelected ? "2px solid #10b981" : "1px solid var(--border-subtle)",
                opacity: isSkipped ? 0.45 : 1,
              }}
            >
              <div style={{ position: "relative", width: "100%", cursor: "zoom-in" }} onClick={() => setPreviewPhoto(p)}>
                <img src={p.compressedUrl} alt="Photo" />
                {isSelected && (
                  <div style={{
                    position: 'absolute', top: '8px', right: '8px',
                    background: '#10b981', borderRadius: '50%',
                    width: '28px', height: '28px',
                    display: 'flex', alignItems: 'center', justifyContent: 'center',
                    fontSize: '14px', color: 'white', fontWeight: 700,
                    boxShadow: '0 2px 8px rgba(16,185,129,0.5)',
                  }}>
                    ✓
                  </div>
                )}
              </div>

              {selectionMode && (
                <div style={{ padding: "10px", display: "flex", gap: "8px" }}>
                  <button
                    className={`selection-btn selection-btn-select ${isSelected ? 'active' : ''}`}
                    onClick={() => saveSelection(p.id, "SELECTED")}
                  >
                    {isSelected ? "✓ Selected" : "Select"}
                  </button>
                  <button
                    className={`selection-btn selection-btn-skip ${isSkipped ? 'active' : ''}`}
                    onClick={() => saveSelection(p.id, "SKIPPED")}
                  >
                    Skip
                  </button>
                </div>
              )}

              {!selectionMode && isSelected && (
                <div style={{ padding: "8px 10px", textAlign: "center" }}>
                  <span className="badge-selected">✔ Selected</span>
                </div>
              )}
            </div>
          );
        })}

        {photos.length === 0 && (
          <div className="gallery-empty">No photos in this folder yet.</div>
        )}
      </div>
    </div>
  );
};

export default PublicFolderPage;
