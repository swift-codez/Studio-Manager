import React, { useEffect, useState } from "react";
import { useParams, Link } from "react-router-dom";
import api from "../../services/api";

const FolderPage: React.FC = () => {
  const { id } = useParams();

  const [photos, setPhotos] = useState<any[]>([]);
  const [files, setFiles] = useState<FileList | null>(null);
  const [uploading, setUploading] = useState(false);
  const [previewPhoto, setPreviewPhoto] = useState<any>(null);
  const [previewLoaded, setPreviewLoaded] = useState(false);
  const [visibleCount, setVisibleCount] = useState(12);

  const loadPhotos = async () => {
    try {
      const res = await api.get(`/api/photos/folder/${id}`);
      setPhotos(res.data);
    } catch (err) {
      console.error(err);
    }
  };

  useEffect(() => {
    loadPhotos();
  }, [id]);

  useEffect(() => {
    setPreviewLoaded(false);
  }, [previewPhoto]);

  useEffect(() => {
    const handleScroll = () => {
      if (
        window.innerHeight + window.scrollY >= document.body.offsetHeight - 500
      ) {
        setVisibleCount(prev => prev + 12);
      }
    };

    window.addEventListener("scroll", handleScroll);
    return () => window.removeEventListener("scroll", handleScroll);
  }, []);

  const getRealUrl = (url: string) => url.replace(/=s\d+/, "=s0");

  const ensureDriveConnected = async () => {
    try {
      const res = await api.get("/api/drive/status");

      if (!res.data.connected) {
        const token = localStorage.getItem("token");
        window.location.href = `http://localhost:8080/api/drive/connect?token=${token}`, "_blank";
        return false;
      }

      return true;
    } catch (err) {
      console.error(err);
      alert("Failed to check Google Drive connection");
      return false;
    }
  };

  const uploadPhotos = async () => {
    if (!files || files.length === 0) return;

    const driveReady = await ensureDriveConnected();
    if (!driveReady) return;

    setUploading(true);

    const CHUNK_SIZE = 3;
    const DELAY = 400;
    const fileArray = Array.from(files);

    try {
      for (let i = 0; i < fileArray.length; i += CHUNK_SIZE) {
        const chunk = fileArray.slice(i, i + CHUNK_SIZE);

        const formData = new FormData();
        formData.append("folderId", id!);
        chunk.forEach(file => formData.append("files", file));

        let success = false;
        let retries = 0;

        while (!success && retries < 3) {
          try {
            await api.post("/api/photos/upload", formData, {
              headers: { "Content-Type": "multipart/form-data" }
            });
            success = true;
          } catch (err: any) {
            if (err.response?.status === 429) {
              console.warn("429 hit, retrying...");
              await new Promise(res => setTimeout(res, 1000 * (retries + 1)));
              retries++;
            } else {
              throw err;
            }
          }
        }

        await new Promise(res => setTimeout(res, DELAY));
      }

      alert("Upload completed");
      setFiles(null);
      loadPhotos();

    } catch (err) {
      console.error(err);
      alert("Upload failed");
    } finally {
      setUploading(false);
    }
  };

  const handleDownloadAll = () => {
    const token = localStorage.getItem("token");
    const url = `http://localhost:8080/api/folders/${id}/download-zip?token=${token}`;
    const link = document.createElement("a");
    link.href = url;
    link.target = "_blank";
    link.rel = "noopener noreferrer";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  useEffect(() => {
  const params = new URLSearchParams(window.location.search);
  if (params.get("driveConnected")) {
    alert("Google Drive connected successfully!");
    window.history.replaceState({}, "", "/dashboard"); // clean up the URL
  }
}, []);

  return (
    <div className="fade-in">
      {previewPhoto && (
        <div className="image-lightbox" onClick={() => setPreviewPhoto(null)}>
          <div className="lightbox-content" onClick={e => e.stopPropagation()}>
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

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '2rem' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '15px' }}>
          <Link
            to="/dashboard"
            style={{
              background: 'var(--bg-input)',
              width: '40px',
              height: '40px',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              borderRadius: '50%',
              color: 'var(--text-muted)',
              textDecoration: 'none'
            }}
          >
            ←
          </Link>

          <div>
            <h2 style={{ margin: 0 }}>Studio Manager</h2>
            <div style={{ display: 'flex', gap: '10px', fontSize: '0.85rem', color: 'var(--text-muted)' }}>
              <span>ID: {id}</span>
              <span>•</span>
              <span>{photos.length} Assets</span>
            </div>
          </div>
        </div>

        <div style={{ display: 'flex', gap: '10px' }}>
          {files && (
            <button
              className="btn-primary"
              onClick={uploadPhotos}
              disabled={uploading}
            >
              {uploading
                ? "Uploading..."
                : `Confirm Upload (${files.length})`}
            </button>
          )}

          {photos.length > 0 && !files && (
            <button
              className="btn-secondary"
              onClick={handleDownloadAll}
              style={{
                color: 'var(--accent-primary)',
                borderColor: 'var(--accent-primary)'
              }}
            >
              ⬇ Download All
            </button>
          )}
        </div>
      </div>

      <div style={{ marginBottom: '3rem' }}>
        <input
          type="file"
          multiple
          id="file-upload"
          style={{ display: 'none' }}
          onChange={e => setFiles(e.target.files)}
        />

        <label
          htmlFor="file-upload"
          style={{
            display: 'block',
            border: '2px dashed var(--border-subtle)',
            padding: '3rem',
            textAlign: 'center',
            borderRadius: '24px',
            cursor: 'pointer',
            background: 'rgba(59, 130, 246, 0.02)',
          }}
        >
          <div style={{ fontSize: '3rem', marginBottom: '1rem' }}>☁️</div>

          <h3 style={{ margin: 0 }}>
            {files
              ? `${files.length} files ready`
              : "Upload Media Assets"}
          </h3>

          <p style={{ color: 'var(--text-muted)', marginTop: '0.5rem' }}>
            {files
              ? "Click confirm to save"
              : "Click to browse images"}
          </p>
        </label>
      </div>

      <div style={{ borderTop: '1px solid var(--border-subtle)', paddingTop: '2rem' }}>
        <h3 style={{ marginBottom: '1.5rem' }}>Gallery Assets</h3>

        <div className="grid-gallery">
          {photos.slice(0, visibleCount).map((p, index) => (
            <div key={p.id} className="asset-card">
              <img
                src={getRealUrl(p.compressedUrl)}
                alt="Asset"
                style={{ animationDelay: `${index * 50}ms` }}
                onClick={() => setPreviewPhoto(p)}
                loading="lazy"
              />

              <div className="asset-overlay">
                <button
                  onClick={() => setPreviewPhoto(p)}
                  className="overlay-action-btn"
                >
                  View
                </button>
              </div>
            </div>
          ))}

          {photos.length === 0 && (
            <div style={{
              gridColumn: '1/-1',
              textAlign: 'center',
              padding: '4rem',
              color: 'var(--text-muted)',
              fontStyle: 'italic'
            }}>
              No photos found.
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default FolderPage;