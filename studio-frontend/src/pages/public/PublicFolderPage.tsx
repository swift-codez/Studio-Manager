import React, { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import api from "../../services/api";

const PublicFolderPage: React.FC = () => {
  const { folderId, token } = useParams();

  const [photos, setPhotos] = useState<any[]>([]);
  const [selectionMode, setSelectionMode] = useState(false);
  const [selections, setSelections] = useState<Record<number, string>>({});
  const [folder, setFolder] = useState<any>(null);
  const [accessType, setAccessType] = useState<string | null>(null);
  const [previewPhoto, setPreviewPhoto] = useState<any>(null);
  const [previewLoaded, setPreviewLoaded] = useState(false);
  const [visibleCount, setVisibleCount] = useState(1);

  useEffect(() => {
    const fetchData = async () => {
      try {
        const folderRes = await api.get(`/api/folders/${folderId}`);
        setFolder(folderRes.data);

        const accessRes = await api.get(`/api/public/${token}`);
        setAccessType(accessRes.data.accessType);

        const photosRes = await api.get(
          `/api/public/folder/${token}/${folderId}`
        );
        setPhotos(photosRes.data);

        const selRes = await api.get(
          `/api/selections/folder/${folderId}/${token}`
        );

        const map: Record<number, string> = {};
        selRes.data.forEach((s: any) => {
          map[s.photo.id] = s.status;
        });
        setSelections(map);
      } catch (err) {
        console.error(err);
      }
    };

    fetchData();
  }, [folderId, token]);

  useEffect(() => {
    const handleScroll = () => {
      const nearBottom =
        window.innerHeight + window.scrollY >=
        document.body.offsetHeight - 500;

      if (nearBottom) {
        setVisibleCount((prev) => prev + 12);
      }
    };

    window.addEventListener("scroll", handleScroll);
    return () => window.removeEventListener("scroll", handleScroll);
  }, []);

  // Reset loaded state when preview photo changes
  useEffect(() => {
    setPreviewLoaded(false);
  }, [previewPhoto]);

  const getRealUrl = (url: string) => url.replace(/=s\d+/, "=s0");

  const canSelect =
    accessType === "CLIENT" && !folder?.name?.endsWith("-selected");

  const saveSelection = async (photoId: number, status: string) => {
    try {
      await api.post("/api/selections", null, {
        params: { photoId, token, status },
      });
      setSelections((prev) => ({ ...prev, [photoId]: status }));
    } catch (err) {
      alert("Action failed");
    }
  };

  const finalizeSelection = async () => {
    try {
      await api.post(`/api/selections/finalize/${folderId}/${token}`);
      alert("Selection finalized!");
      setSelectionMode(false);
    } catch (err) {
      alert("Finalize failed");
    }
  };

  return (
    <div className="fade-in">
      {/* PREVIEW */}
      {previewPhoto && (
        <div className="image-lightbox" onClick={() => setPreviewPhoto(null)}>
          <div
            className="lightbox-content"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              className="lightbox-close"
              onClick={() => setPreviewPhoto(null)}
            >
              ×
            </button>

            {!previewLoaded && (
              <div style={{ color: "white", padding: "2rem" }}>Loading...</div>
            )}

            <img
              src={getRealUrl(previewPhoto.originalUrl)}
              alt="Preview"
              onLoad={() => setPreviewLoaded(true)}
              style={{ display: previewLoaded ? "block" : "none" }}
            />
          </div>
        </div>
      )}

      {/* HEADER */}
      <div
        style={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          marginBottom: "2rem",
        }}
      >
        <div>
          <h2 style={{ margin: 0 }}>Gallery</h2>
          <span style={{ color: "var(--text-muted)" }}>
            {photos.length} Photos
          </span>
        </div>

        {canSelect && (
          <div style={{ display: "flex", gap: "10px" }}>
            {!selectionMode ? (
              <button
                className="btn-secondary"
                onClick={() => setSelectionMode(true)}
              >
                {Object.values(selections).includes("SELECTED")
                  ? "Refine Selection"
                  : "Start Selection"}
              </button>
            ) : (
              <button className="btn-primary" onClick={finalizeSelection}>
                Finish & Save
              </button>
            )}
          </div>
        )}
      </div>

      {/* GRID */}
      <div className="grid-gallery">
        {photos.slice(0, visibleCount).map((p) => {
          const isSelected = selections[p.id] === "SELECTED";
          const isSkipped = selections[p.id] === "SKIPPED";

          return (
            <div
              key={p.id}
              className="photo-item"
              style={{
                border: isSelected
                  ? "2px solid #10b981"
                  : "1px solid var(--border-subtle)",
                opacity: isSkipped ? 0.5 : 1,
              }}
            >
              <div
                style={{
                  position: "relative",
                  width: "100%",
                  cursor: "zoom-in",
                }}
                onClick={() => setPreviewPhoto(p)}
              >
                <img
                  src={getRealUrl(p.compressedUrl)}
                  alt="Asset"
                  loading="lazy"
                />
              </div>

              <div
                style={{
                  padding: "16px",
                  display: "flex",
                  flexDirection: "column",
                  gap: "12px",
                }}
              >
                {selectionMode ? (
                  <div style={{ display: "flex", gap: "8px" }}>
                    <button
                      onClick={() => saveSelection(p.id, "SELECTED")}
                      style={{
                        flex: 1,
                        padding: "10px",
                        background: isSelected
                          ? "#10b981"
                          : "var(--bg-input)",
                        color: "white",
                        border: "none",
                        borderRadius: "8px",
                        cursor: "pointer",
                        fontWeight: "600",
                        fontSize: "0.8rem",
                      }}
                    >
                      {isSelected ? "✓ Selected" : "Select"}
                    </button>

                    <button
                      onClick={() => saveSelection(p.id, "SKIPPED")}
                      style={{
                        flex: 1,
                        padding: "10px",
                        background: isSkipped
                          ? "#4b5563"
                          : "var(--bg-input)",
                        color: "white",
                        border: "none",
                        borderRadius: "8px",
                        cursor: "pointer",
                        fontWeight: "600",
                        fontSize: "0.8rem",
                      }}
                    >
                      Skip
                    </button>
                  </div>
                ) : (
                  <div style={{ textAlign: "center" }}>
                    {isSelected && (
                      <div className="badge-selected">
                        ✔ Selection Confirmed
                      </div>
                    )}
                  </div>
                )}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};

export default PublicFolderPage;
