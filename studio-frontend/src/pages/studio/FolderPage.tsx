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
  const [folder, setFolder] = useState<any>(null);
  const [files, setFiles] = useState<FileList | null>(null);
  const [uploading, setUploading] = useState(false);
  const [previewPhoto, setPreviewPhoto] = useState<any>(null);
  const [previewLoaded, setPreviewLoaded] = useState(false);
  const [uploadProgress, setUploadProgress] = useState<string>("");
  const [deletingPhoto, setDeletingPhoto] = useState(false);
  const [page, setPage] = useState(0);
  const [hasMore, setHasMore] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const PAGE_SIZE = 20;

  // A "selected-photos" folder is one whose parentFolder is non-null
  // (created automatically when a client finalises their selection).
  // These folders are read-only — no upload, no download-all.
  const isSelectedFolder = folder?.parentFolder !== null && folder?.parentFolder !== undefined;

  const loadPhotosPage = async (pageNum: number, replace = false) => {
    if (loadingMore) return;
    setLoadingMore(true);
    try {
      const res = await api.get(`/api/photos/folder/${id}/paged?page=${pageNum}&size=${PAGE_SIZE}`);
      const { content, last } = res.data;
      setPhotos(prev => replace ? content : [...prev, ...content]);
      setHasMore(!last);
      setPage(pageNum);
    } catch (err) {
      console.error(err);
    } finally {
      setLoadingMore(false);
    }
  };

  // After upload/delete, reload from page 0
  const loadPhotos = () => {
    setPhotos([]);
    setPage(0);
    setHasMore(true);
    loadPhotosPage(0, true);
  };

  useEffect(() => {
    loadPhotosPage(0, true);
    api.get(`/api/folders/${id}`).then(res => setFolder(res.data)).catch(console.error);
  }, [id]);

  useEffect(() => {
    setPreviewLoaded(false);
  }, [previewPhoto]);

  useEffect(() => {
    const handleScroll = () => {
      if (window.innerHeight + window.scrollY >= document.body.offsetHeight - 400 && hasMore && !loadingMore) {
        loadPhotosPage(page + 1);
      }
    };
    window.addEventListener("scroll", handleScroll);
    return () => window.removeEventListener("scroll", handleScroll);
  }, [page, hasMore, loadingMore]);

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
        window.location.href = `${import.meta.env.VITE_API_URL}/api/drive/connect?token=${token}`;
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
            await api.post("/api/photos/upload", formData, {
              headers: { "Content-Type": "multipart/form-data" }
            });
            success = true;
          } catch (err: any) {
            const status = err.response?.status;
            // 409 Conflict = folder/event photo count limit
            // 413 Payload Too Large = per-user storage limit or per-file size
            // 415 Unsupported Media Type = invalid image (bad magic bytes)
            if (status === 409 || status === 413 || status === 415) {
              const msg = err.response?.data?.message ?? err.response?.data ?? "Upload limit reached.";
              alert(msg);
              return;
            }
            if (status === 429) {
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

  const handleDownloadAll = async () => {
    try {
      const res = await api.get(`/api/folders/${id}/download-zip`, {
        responseType: "blob",
      });
      const blob = new Blob([res.data], { type: "application/zip" });
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = `folder-${id}.zip`;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
      URL.revokeObjectURL(url);
    } catch (err) {
      console.error(err);
      alert("Download failed. Please try again.");
    }
  };

  return (
    <div className="fade-in">

      {deletingPhoto && (
        <div className="overlay-backdrop">
          <div className="spinner" />
          <p className="overlay-text">Deleting photo…</p>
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

      {/* Page header */}
      <div>
        <button
          className="btn-back"
          onClick={() => eventId ? navigate(`/event/${eventId}`) : navigate("/dashboard")}
        >
          ← Back to Event
        </button>
        <div className="page-title-row">
          <div>
            <h2 className="page-title">Studio Manager</h2>
            <p className="page-subtitle">
              {photos.length} asset{photos.length !== 1 ? 's' : ''} loaded{hasMore ? '…' : ' (all)'}
            </p>
          </div>
          <div className="page-actions">
            {!isSelectedFolder && files && (
              <button className="btn-primary" onClick={uploadPhotos} disabled={uploading}>
                {uploading ? uploadProgress || "Uploading…" : `Upload (${files.length})`}
              </button>
            )}
            {isSelectedFolder && photos.length > 0 && (
              <button
                className="btn-secondary"
                onClick={handleDownloadAll}
                style={{ color: 'var(--accent-primary)', borderColor: 'rgba(59,130,246,0.4)' }}
              >
                ⬇ Download All
              </button>
            )}
          </div>
        </div>
      </div>

<div style={{ marginBottom: '3rem', display: isSelectedFolder ? 'none' : undefined }}>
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
          {photos.map((p, index) => (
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
          {photos.length === 0 && !loadingMore && (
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
        {loadingMore && (
          <div style={{ textAlign: 'center', padding: '2rem', color: 'var(--text-muted)' }}>
            Loading more…
          </div>
        )}
        {!hasMore && photos.length > 0 && (
          <div style={{ textAlign: 'center', padding: '1.5rem', color: 'var(--text-muted)', fontSize: '0.85rem' }}>
            All {photos.length} photos loaded
          </div>
        )}
      </div>
    </div>
  );
};

export default FolderPage;
