import React, { useEffect, useState } from "react";
import { useParams, useLocation, useNavigate } from "react-router-dom";
import api, { getAccessToken } from "../../services/api";
import { compressImage } from "../../services/compressImages";

const FolderPage: React.FC = () => {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();

  const eventId = (location.state as any)?.eventId;

  const [uploadPercent, setUploadPercent] = useState<number>(0);
  const [photos, setPhotos] = useState<any[]>([]);
  const [files, setFiles] = useState<FileList | null>(null);
  const [uploading, setUploading] = useState(false);
  const [previewPhoto, setPreviewPhoto] = useState<any>(null);
  const [previewLoaded, setPreviewLoaded] = useState(false);
  const [visibleCount, setVisibleCount] = useState(12);
  const [uploadProgress, setUploadProgress] = useState<string>("");
  const [deletingPhoto, setDeletingPhoto] = useState(false);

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
      if (window.innerHeight + window.scrollY >= document.body.offsetHeight - 500) {
        setVisibleCount(prev => prev + 12);
      }
    };
    window.addEventListener("scroll", handleScroll);
    return () => window.removeEventListener("scroll", handleScroll);
  }, []);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get("driveConnected")) {
      alert("Google Drive connected successfully!");
      window.history.replaceState({}, "", "/dashboard");
    }
  }, []);

  const ensureDriveConnected = async () => {
    try {
      const res = await api.get("/api/drive/status");
      if (!res.data.connected) {
        const token = getAccessToken();
        window.location.href = `http://localhost:8080/api/drive/connect?token=${token}`;
        return false;
      }
      return true;
    } catch (err) {
      console.error(err);
      alert("Failed to check Google Drive connection");
      return false;
    }
  };

  const filterValidImages = (fileList: FileList): File[] => {
    const ALLOWED_MIME_TYPES = [
      'image/jpeg', 'image/jpg', 'image/png',
      'image/webp', 'image/heic', 'image/heif',
    ];
    const MAX_BYTES = 50 * 1024 * 1024;
    const ALLOWED_EXTENSIONS = ['jpg', 'jpeg', 'png', 'webp', 'heic', 'heif'];

    const rejected: string[] = [];
    const valid: File[] = [];

    Array.from(fileList).forEach(file => {
      if (!ALLOWED_MIME_TYPES.includes(file.type.toLowerCase())) {
        rejected.push(`${file.name} (not an image)`);
        return;
      }
      if (file.size > MAX_BYTES) {
        rejected.push(`${file.name} (exceeds 50MB)`);
        return;
      }
      const ext = file.name.split('.').pop()?.toLowerCase() ?? '';
      if (!ALLOWED_EXTENSIONS.includes(ext)) {
        rejected.push(`${file.name} (suspicious extension)`);
        return;
      }
      valid.push(file);
    });

    if (rejected.length > 0) {
      alert(`Skipped ${rejected.length} file(s):\n\n${rejected.join('\n')}`);
    }
    return valid;
  };

  const uploadPhotos = async () => {
    if (!files || files.length === 0) return;

    const fileArray = filterValidImages(files);
    if (fileArray.length === 0) {
      alert("No valid image files to upload.");
      setUploading(false);
      return;
    }

    const driveReady = await ensureDriveConnected();
    if (!driveReady) return;

    setUploading(true);
    setUploadProgress("");
    setUploadPercent(0);

    const CHUNK_SIZE = 3;
    const DELAY = 500;
    const total = fileArray.length;

    const batchKey = getBatchKey(fileArray);
    const savedChunk = parseInt(localStorage.getItem(batchKey) || "0", 10);

    if (savedChunk > 0) {
      const confirm = window.confirm(
        `It looks like you uploaded ${Math.min(savedChunk * CHUNK_SIZE, total)} / ${total} photos last time. Resume from where you left off?`
      );
      if (!confirm) localStorage.removeItem(batchKey);
    }

    const startChunkIndex = savedChunk > 0
      ? parseInt(localStorage.getItem(batchKey) || "0", 10)
      : 0;

    const startFileIndex = startChunkIndex * CHUNK_SIZE;

    if (startFileIndex >= fileArray.length) {
      alert("All photos in this batch were already uploaded.");
      localStorage.removeItem(batchKey);
      setUploading(false);
      return;
    }

    const firstChunk = fileArray.slice(startFileIndex, startFileIndex + CHUNK_SIZE);
    setUploadProgress(`Compressing ${Math.min(startFileIndex + CHUNK_SIZE, total)} / ${total}...`);

    let nextCompressed: Blob[] = [];
    for (const file of firstChunk) {
      nextCompressed.push(await compressImage(file));
    }

    try {
      for (let i = startFileIndex; i < fileArray.length; i += CHUNK_SIZE) {
        const chunk = fileArray.slice(i, i + CHUNK_SIZE);
        const doneCount = Math.min(i + CHUNK_SIZE, total);
        const currentChunkIndex = Math.floor(i / CHUNK_SIZE);
        const compressedChunk = nextCompressed;

        const nextChunk = fileArray.slice(i + CHUNK_SIZE, i + CHUNK_SIZE * 2);
        let nextCompressPromise: Promise<Blob[]> | null = null;

        if (nextChunk.length > 0) {
          nextCompressPromise = (async () => {
            const blobs: Blob[] = [];
            for (const file of nextChunk) blobs.push(await compressImage(file));
            return blobs;
          })();
        }

        const formData = new FormData();
        formData.append("folderId", id!);
        chunk.forEach(file => formData.append("files", file));
        compressedChunk.forEach((blob, idx) =>
          formData.append("compressed", blob, chunk[idx].name)
        );

        setUploadProgress(`Uploading ${doneCount} / ${total}...`);

        let success = false;
        let retries = 0;

        while (!success && retries < 3) {
          try {
            const response = await api.post("/api/photos/upload", formData, {
              headers: { "Content-Type": "multipart/form-data" }
            });

            const result: string = response.data;
            if (
              result.startsWith("FOLDER_LIMIT_EXCEEDED") ||
              result.startsWith("EVENT_LIMIT_EXCEEDED") ||
              result.startsWith("USER_STORAGE_EXCEEDED")
            ) {
              alert(result.split(":")[1].trim());
              return;
            }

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

        localStorage.setItem(batchKey, String(currentChunkIndex + 1));
        setUploadPercent(Math.round((doneCount / total) * 100));

        if (nextCompressPromise) {
          setUploadProgress(`Compressing ${Math.min(doneCount + CHUNK_SIZE, total)} / ${total}...`);
          nextCompressed = await nextCompressPromise;
        }

        await new Promise(res => setTimeout(res, DELAY));
      }

      localStorage.removeItem(batchKey);
      setUploadPercent(100);
      await new Promise(res => setTimeout(res, 400));
      alert(`Upload complete — ${total} photos uploaded`);
      setFiles(null);
      setUploadProgress("");
      setUploadPercent(0);
      loadPhotos();

    } catch (err) {
      console.error(err);
      alert("Upload failed. Select the same files again to resume from where it stopped.");
    } finally {
      setUploading(false);
      setUploadProgress("");
      setUploadPercent(0);
    }
  };

  const getBatchKey = (files: File[]): string => {
    const names = files.map(f => f.name + f.size).join(",");
    let hash = 0;
    for (let i = 0; i < names.length; i++) {
      hash = (hash << 5) - hash + names.charCodeAt(i);
      hash |= 0;
    }
    return `upload_progress_${id}_${hash}`;
  };

  const handleDownloadAll = () => {
    const token = getAccessToken();
    const url = `http://localhost:8080/api/folders/${id}/download-zip?token=${token}`;
    const link = document.createElement("a");
    link.href = url;
    link.target = "_blank";
    link.rel = "noopener noreferrer";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  return (
    <div className="fade-in">

      {deletingPhoto && (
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
            Deleting photo...
          </p>
          <style>{`@keyframes spin { to { transform: rotate(360deg); } }`}</style>
        </div>
      )}

      {previewPhoto && (
        <div className="image-lightbox" onClick={() => setPreviewPhoto(null)}>
          <div className="lightbox-content" onClick={e => e.stopPropagation()}>
            <button className="lightbox-close" onClick={() => setPreviewPhoto(null)}>×</button>
            {!previewLoaded && (
              <div style={{ color: "white", padding: "2rem" }}>Loading...</div>
            )}
            <img
              src={previewPhoto.compressedUrl}
              alt="Preview"
              onLoad={() => setPreviewLoaded(true)}
              style={{ display: previewLoaded ? "block" : "none" }}
            />
          </div>
        </div>
      )}

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '2rem' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '15px' }}>
          <button
            className="btn-secondary"
            onClick={() => eventId ? navigate(`/event/${eventId}`) : navigate("/dashboard")}
          >
            ← Back
          </button>
          <div>
            <h2 style={{ margin: 0 }}>Studio Manager</h2>
            <div style={{ display: 'flex', gap: '10px', fontSize: '0.85rem', color: 'var(--text-muted)' }}>
              {/* <span>ID: {id}</span> */}
              <span>•</span>
              <span>{photos.length} Assets</span>
            </div>
          </div>
        </div>

        <div style={{ display: 'flex', gap: '10px' }}>
          {files && (
            <button className="btn-primary" onClick={uploadPhotos} disabled={uploading}>
              {uploading ? uploadProgress || "Uploading..." : `Confirm Upload (${files.length})`}
            </button>
          )}
          {photos.length > 0 && !files && (
            <button
              className="btn-secondary"
              onClick={handleDownloadAll}
              style={{ color: 'var(--accent-primary)', borderColor: 'var(--accent-primary)' }}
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
            {files ? `${files.length} files ready` : "Upload Media Assets"}
          </h3>
          <p style={{ color: 'var(--text-muted)', marginTop: '0.5rem' }}>
            {files ? uploadProgress || "Click confirm to save" : "Click to browse images"}
          </p>
          {uploading && (
            <div style={{
              marginTop: '1.5rem',
              background: 'var(--border-subtle)',
              borderRadius: '999px',
              height: '6px',
              overflow: 'hidden',
              width: '100%',
            }}>
              <div style={{
                height: '100%',
                width: `${uploadPercent}%`,
                background: 'var(--accent-primary)',
                borderRadius: '999px',
                transition: 'width 0.3s ease',
              }} />
            </div>
          )}
          {uploading && (
            <p style={{ marginTop: '0.5rem', fontSize: '0.8rem', color: 'var(--accent-primary)' }}>
              {uploadPercent}%
            </p>
          )}
        </label>
      </div>

      <div style={{ borderTop: '1px solid var(--border-subtle)', paddingTop: '2rem' }}>
        <h3 style={{ marginBottom: '1.5rem' }}>Gallery Assets</h3>
        <div className="grid-gallery">
          {photos.slice(0, visibleCount).map((p, index) => (
            // <div key={p.id} className="asset-card">
            //   <img
            //     src={p.compressedUrl}
            //     alt="Asset"
            //     loading={index < 6 ? "eager" : "lazy"}
            //     decoding="async"
            //     style={{ animationDelay: `${index * 50}ms` }}
            //     onClick={() => setPreviewPhoto(p)}
            //   />
            //   <div className="asset-overlay">
            //     <button onClick={() => setPreviewPhoto(p)} className="overlay-action-btn">
            //       View
            //     </button>
            //   </div>
            // </div>
            <div key={p.id} className="asset-card">
              <img
                src={p.compressedUrl}
                alt="Asset"
                loading={index < 6 ? "eager" : "lazy"}
                decoding="async"
                style={{ animationDelay: `${index * 50}ms`, cursor: 'pointer' }}
                onClick={() => setPreviewPhoto(p)}
              />
              <div className="asset-actions">
                <button
                  className="asset-btn asset-btn-view"
                  onClick={() => setPreviewPhoto(p)}
                >
                  👁 View
                </button>
                <button
                  className="asset-btn asset-btn-delete"
                  onClick={async (e) => {
                    e.stopPropagation();
                    if (!window.confirm("Delete this photo? This cannot be undone.")) return;
                    setDeletingPhoto(true);
                    try {
                      await api.delete(`/api/photos/${p.id}`);
                      setPhotos(prev => prev.filter(photo => photo.id !== p.id));
                    } finally {
                      setDeletingPhoto(false);
                    }
                  }}
                >
                  🗑 Delete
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
