import React, { useEffect, useState, useCallback } from "react";
import { useParams, useNavigate } from "react-router-dom";
import Cropper from "react-easy-crop";
import api from "../../services/api";

// ── Types ──────────────────────────────────────────────────────────────────
type Profile = {
  id: number;
  userName?: string;
  studioName?: string;
  socialmediaUrl?: string;
  profilePicture?: string;
};

interface CroppedAreaPixels {
  x: number;
  y: number;
  width: number;
  height: number;
}

// ── Crop Utility ───────────────────────────────────────────────────────────
const createImage = (url: string): Promise<HTMLImageElement> =>
  new Promise((resolve, reject) => {
    const image = new Image();
    image.addEventListener("load", () => resolve(image));
    image.addEventListener("error", (e) => reject(e));
    image.setAttribute("crossOrigin", "anonymous");
    image.src = url;
  });

const getCroppedImg = async (
  imageSrc: string,
  croppedAreaPixels: CroppedAreaPixels
): Promise<File> => {
  const image = await createImage(imageSrc);
  const canvas = document.createElement("canvas");
  const ctx = canvas.getContext("2d")!;

  const size = Math.min(croppedAreaPixels.width, croppedAreaPixels.height);
  canvas.width = size;
  canvas.height = size;

  ctx.beginPath();
  ctx.arc(size / 2, size / 2, size / 2, 0, Math.PI * 2);
  ctx.clip();

  ctx.drawImage(
    image,
    croppedAreaPixels.x,
    croppedAreaPixels.y,
    croppedAreaPixels.width,
    croppedAreaPixels.height,
    0,
    0,
    size,
    size
  );

  return new Promise((resolve, reject) => {
    canvas.toBlob(
      (blob) => {
        if (!blob) return reject(new Error("Canvas is empty"));
        resolve(new File([blob], "profile-picture.jpg", { type: "image/jpeg" }));
      },
      "image/jpeg",
      0.92
    );
  });
};

// ── Cropper Modal ──────────────────────────────────────────────────────────
interface CropperModalProps {
  onDone: (file: File, previewUrl: string) => void;
  onCancel: () => void;
}

const CropperModal: React.FC<CropperModalProps> = ({ onDone, onCancel }) => {
  const [imageSrc, setImageSrc] = useState<string | null>(null);
  const [crop, setCrop] = useState({ x: 0, y: 0 });
  const [zoom, setZoom] = useState(1);
  const [croppedAreaPixels, setCroppedAreaPixels] = useState<CroppedAreaPixels | null>(null);
  const [processing, setProcessing] = useState(false);

  const onFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => setImageSrc(reader.result as string);
    reader.readAsDataURL(file);
  };

  const onCropComplete = useCallback((_: unknown, pixels: CroppedAreaPixels) => {
    setCroppedAreaPixels(pixels);
  }, []);

  const handleConfirm = async () => {
    if (!imageSrc || !croppedAreaPixels) return;
    try {
      setProcessing(true);
      const file = await getCroppedImg(imageSrc, croppedAreaPixels);
      onDone(file, URL.createObjectURL(file));
    } catch (e) {
      console.error(e);
    } finally {
      setProcessing(false);
    }
  };

  return (
    <div className="cropper-overlay">
      <div className="cropper-modal">
        {!imageSrc ? (
          // STEP 1 — Pick file
          <div className="cropper-upload-step">
            <div className="cropper-upload-icon">📷</div>
            <p className="cropper-upload-hint">Choose a photo from your device</p>
            <label className="btn-primary cropper-file-label">
              Browse Files
              <input
                type="file"
                accept="image/*"
                onChange={onFileChange}
                style={{ display: "none" }}
              />
            </label>
            <button
              className="btn-secondary"
              onClick={onCancel}
              style={{ marginTop: "0.75rem", width: "100%" }}
            >
              Cancel
            </button>
          </div>
        ) : (
          // STEP 2 — Crop
          <>
            <div className="cropper-header">
              <h3 style={{ margin: 0 }}>Adjust your photo</h3>
              <p className="cropper-subtext">Scroll to zoom · Drag to reposition</p>
            </div>

            <div className="cropper-area">
              <Cropper
                image={imageSrc}
                crop={crop}
                zoom={zoom}
                aspect={1}
                cropShape="round"
                showGrid={false}
                onCropChange={setCrop}
                onZoomChange={setZoom}
                onCropComplete={onCropComplete}
              />
            </div>

            <div className="cropper-zoom-row">
              <span className="cropper-zoom-label">Zoom</span>
              <input
                type="range"
                min={1}
                max={3}
                step={0.01}
                value={zoom}
                onChange={(e) => setZoom(Number(e.target.value))}
                className="cropper-zoom-slider"
              />
            </div>

            <div className="cropper-actions">
              <button
                className="btn-secondary"
                onClick={() => setImageSrc(null)}
                disabled={processing}
                style={{ flex: 1 }}
              >
                ← Back
              </button>
              <button
                className="btn-primary"
                onClick={handleConfirm}
                disabled={processing}
                style={{ flex: 1 }}
              >
                {processing ? "Processing..." : "Use Photo"}
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
};

// ── Main Page ──────────────────────────────────────────────────────────────
const ProfilePage: React.FC = () => {
  const { id } = useParams();
  const navigate = useNavigate();

  const [profile, setProfile] = useState<Profile | null>(null);
  const [loading, setLoading] = useState(false);

  const [userName, setUserName] = useState("");
  const [studioName, setStudioName] = useState("");
  const [socialUrl, setSocialUrl] = useState("");
  const [picture, setPicture] = useState("");
  const [previewPicture, setPreviewPicture] = useState("");

  const [pictureFile, setPictureFile] = useState<File | null>(null);
  const [showCropper, setShowCropper] = useState(false);

  const [editMode, setEditMode] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  // ── Load Profile ───────────────────────────────────────────────────────
  const loadProfile = async () => {
    try {
      setLoading(true);
      const res = await api.get(`/api/profile/${id}`);
      setProfile(res.data);
      setUserName(res.data.userName || "");
      setStudioName(res.data.studioName || "");
      setSocialUrl(res.data.socialmediaUrl || "");
      setPicture(res.data.profilePicture || "");
      setPreviewPicture(res.data.profilePicture || "");
    } catch (err) {
      console.error(err);
      alert("Failed to load profile");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (id) loadProfile();
  }, [id]);

  // ── Update Functions ───────────────────────────────────────────────────
  const updateUsername = async () => {
    try {
      setSaving(true);
      await api.put(`/api/profile/${id}/username`, null, { params: { name: userName } });
      alert("Username updated successfully");
      setEditMode(null);
    } catch {
      alert("Failed to update username");
    } finally {
      setSaving(false);
    }
  };

  const updateStudio = async () => {
    try {
      setSaving(true);
      await api.put(`/api/profile/${id}/studio`, null, { params: { name: studioName } });
      alert("Studio name updated successfully");
      setEditMode(null);
    } catch {
      alert("Failed to update studio");
    } finally {
      setSaving(false);
    }
  };

  const updateSocial = async () => {
    try {
      setSaving(true);
      await api.put(`/api/profile/${id}/social`, null, { params: { url: socialUrl } });
      alert("Social URL updated successfully");
      setEditMode(null);
    } catch {
      alert("Failed to update social URL");
    } finally {
      setSaving(false);
    }
  };

  const updatePicture = async (file: File) => {
    try {
      setSaving(true);
      const formData = new FormData();
      formData.append("file", file);
      const res = await api.put(`/api/profile/${id}/picture`, formData, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      setProfile(res.data);
      setPicture(res.data.profilePicture || "");
      setPreviewPicture(res.data.profilePicture || "");
      setPictureFile(null);
    } catch {
      alert("Failed to update profile picture");
    } finally {
      setSaving(false);
    }
  };

  // ── Guards ─────────────────────────────────────────────────────────────
  if (loading) {
    return (
      <div style={{ padding: "2rem", textAlign: "center" }}>
        <p style={{ color: "var(--text-muted)" }}>Loading profile...</p>
      </div>
    );
  }

  if (!profile) {
    return (
      <div style={{ padding: "2rem", textAlign: "center" }}>
        <p style={{ color: "var(--text-muted)" }}>Profile not found</p>
      </div>
    );
  }

  // ── Render ─────────────────────────────────────────────────────────────
  return (
    <div className="fade-in" style={{ maxWidth: "900px", margin: "0 auto", padding: "2rem" }}>

      {/* Cropper Modal */}
      {showCropper && (
        <CropperModal
          onCancel={() => setShowCropper(false)}
          onDone={(file, previewUrl) => {
            setPictureFile(file);
            setPreviewPicture(previewUrl);
            setShowCropper(false);
          }}
        />
      )}

      {/* HEADER */}
      <div style={{ marginBottom: "3rem" }}>
        <button
          onClick={() => navigate(-1)}
          style={{
            background: "none",
            border: "none",
            color: "var(--text-muted)",
            cursor: "pointer",
            fontSize: "1.2rem",
            marginBottom: "1rem",
            padding: 0,
          }}
        >
          ← Back
        </button>
        <h1 style={{ margin: "0 0 0.5rem 0", fontSize: "2rem", fontWeight: 800 }}>
          Profile Settings
        </h1>
        <p style={{ color: "var(--text-muted)", margin: 0 }}>
          Customize your profile and studio information
        </p>
      </div>

      {/* PROFILE PICTURE */}
      <div className="card" style={{ marginBottom: "2rem", padding: "2rem" }}>
        <h3 style={{ marginTop: 0, marginBottom: "1.5rem" }}>Profile Picture</h3>

        <div style={{ display: "flex", gap: "2rem", flexWrap: "wrap", alignItems: "flex-start" }}>

          {/* PREVIEW */}
          <div style={{ flex: "0 0 200px", textAlign: "center" }}>
            <div className="profile-picture-ring">
              {previewPicture ? (
                <img
                  src={previewPicture}
                  alt="Profile"
                  style={{ width: "100%", height: "100%", objectFit: "cover" }}
                  onError={() => setPreviewPicture("")}
                />
              ) : (
                <div style={{ fontSize: "3rem" }}>📸</div>
              )}
            </div>
            {pictureFile && (
              <p style={{ fontSize: "0.8rem", color: "var(--accent-primary)", margin: "0.5rem 0 0" }}>
                Ready to save
              </p>
            )}
          </div>

          {/* ACTIONS */}
          <div style={{ flex: "1", minWidth: "250px", display: "flex", flexDirection: "column", gap: "0.75rem" }}>
            <button
              className="btn-secondary"
              onClick={() => setShowCropper(true)}
              style={{ width: "100%" }}
            >
              {picture ? "Change Picture" : "Upload Picture"}
            </button>

            {pictureFile && (
              <>
                <button
                  className="btn-primary"
                  onClick={() => updatePicture(pictureFile)}
                  disabled={saving}
                  style={{ width: "100%" }}
                >
                  {saving ? "Uploading..." : "Save Picture"}
                </button>
                <button
                  className="btn-secondary"
                  onClick={() => {
                    setPictureFile(null);
                    setPreviewPicture(profile.profilePicture || "");
                  }}
                  disabled={saving}
                  style={{ width: "100%" }}
                >
                  Discard
                </button>
              </>
            )}
          </div>
        </div>
      </div>

      {/* PROFILE INFO */}
      <div style={{ display: "grid", gap: "1.5rem" }}>

        {/* USERNAME */}
        <div className="card" style={{ padding: "1.5rem" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1rem" }}>
            <h3 style={{ margin: 0 }}>Username</h3>
            {editMode !== "username" && (
              <button
                className="btn-secondary"
                onClick={() => setEditMode("username")}
                style={{ padding: "6px 12px", fontSize: "0.85rem" }}
              >
                Edit
              </button>
            )}
          </div>
          {editMode === "username" ? (
            <div>
              <input
                placeholder="Enter your username"
                value={userName}
                onChange={(e) => setUserName(e.target.value)}
                style={{ marginBottom: "1rem" }}
              />
              <div style={{ display: "flex", gap: "10px" }}>
                <button className="btn-primary" onClick={updateUsername} disabled={saving} style={{ flex: 1 }}>
                  {saving ? "Saving..." : "Save"}
                </button>
                <button className="btn-secondary" onClick={() => { setEditMode(null); setUserName(profile.userName || ""); }} disabled={saving} style={{ flex: 1 }}>
                  Cancel
                </button>
              </div>
            </div>
          ) : (
            <p style={{ margin: 0, fontSize: "1.1rem", fontWeight: 500 }}>{userName || "Not set"}</p>
          )}
        </div>

        {/* STUDIO NAME */}
        <div className="card" style={{ padding: "1.5rem" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1rem" }}>
            <h3 style={{ margin: 0 }}>Studio Name</h3>
            {editMode !== "studio" && (
              <button
                className="btn-secondary"
                onClick={() => setEditMode("studio")}
                style={{ padding: "6px 12px", fontSize: "0.85rem" }}
              >
                Edit
              </button>
            )}
          </div>
          {editMode === "studio" ? (
            <div>
              <input
                placeholder="Enter your studio name"
                value={studioName}
                onChange={(e) => setStudioName(e.target.value)}
                style={{ marginBottom: "1rem" }}
              />
              <div style={{ display: "flex", gap: "10px" }}>
                <button className="btn-primary" onClick={updateStudio} disabled={saving} style={{ flex: 1 }}>
                  {saving ? "Saving..." : "Save"}
                </button>
                <button className="btn-secondary" onClick={() => { setEditMode(null); setStudioName(profile.studioName || ""); }} disabled={saving} style={{ flex: 1 }}>
                  Cancel
                </button>
              </div>
            </div>
          ) : (
            <p style={{ margin: 0, fontSize: "1.1rem", fontWeight: 500 }}>{studioName || "Not set"}</p>
          )}
        </div>

        {/* SOCIAL URL */}
        <div className="card" style={{ padding: "1.5rem" }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "1rem" }}>
            <h3 style={{ margin: 0 }}>Social Media URL</h3>
            {editMode !== "social" && (
              <button
                className="btn-secondary"
                onClick={() => setEditMode("social")}
                style={{ padding: "6px 12px", fontSize: "0.85rem" }}
              >
                Edit
              </button>
            )}
          </div>
          {editMode === "social" ? (
            <div>
              <input
                type="url"
                placeholder="https://instagram.com/yourprofile"
                value={socialUrl}
                onChange={(e) => setSocialUrl(e.target.value)}
                style={{ marginBottom: "1rem" }}
              />
              <div style={{ display: "flex", gap: "10px" }}>
                <button className="btn-primary" onClick={updateSocial} disabled={saving} style={{ flex: 1 }}>
                  {saving ? "Saving..." : "Save"}
                </button>
                <button className="btn-secondary" onClick={() => { setEditMode(null); setSocialUrl(profile.socialmediaUrl || ""); }} disabled={saving} style={{ flex: 1 }}>
                  Cancel
                </button>
              </div>
            </div>
          ) : (
            <p style={{ margin: 0, fontSize: "1.1rem", fontWeight: 500 }}>
              {socialUrl ? (
                <a href={socialUrl} target="_blank" rel="noopener noreferrer" style={{ color: "var(--accent-primary)", textDecoration: "none" }}>
                  {socialUrl}
                </a>
              ) : "Not set"}
            </p>
          )}
        </div>

      </div>
    </div>
  );
};

export default ProfilePage;