import React, { useEffect, useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import api from "../../services/api";

type Profile = {
  id: number;
  userName?: string;
  studioName?: string;
  socialmediaUrl?: string;
  profilePicture?: string;
};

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

  const [editMode, setEditMode] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  // LOAD PROFILE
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

  // UPDATE PICTURE PREVIEW
  const handlePictureChange = (url: string) => {
    setPicture(url);
    setPreviewPicture(url);
  };

  // UPDATE FUNCTIONS
  const updateUsername = async () => {
    try {
      setSaving(true);
      await api.put(`/api/profile/${id}/username`, null, {
        params: { name: userName },
      });
      alert("Username updated successfully");
      setEditMode(null);
    } catch (err) {
      alert("Failed to update username");
    } finally {
      setSaving(false);
    }
  };

  const updateStudio = async () => {
    try {
      setSaving(true);
      await api.put(`/api/profile/${id}/studio`, null, {
        params: { name: studioName },
      });
      alert("Studio name updated successfully");
      setEditMode(null);
    } catch (err) {
      alert("Failed to update studio");
    } finally {
      setSaving(false);
    }
  };

  const updateSocial = async () => {
    try {
      setSaving(true);
      await api.put(`/api/profile/${id}/social`, null, {
        params: { url: socialUrl },
      });
      alert("Social URL updated successfully");
      setEditMode(null);
    } catch (err) {
      alert("Failed to update social URL");
    } finally {
      setSaving(false);
    }
  };

  const updatePicture = async () => {
    try {
      setSaving(true);
      await api.put(`/api/profile/${id}/picture`, null, {
        params: { url: picture },
      });
      alert("Profile picture updated successfully");
      setEditMode(null);
    } catch (err) {
      alert("Failed to update profile picture");
    } finally {
      setSaving(false);
    }
  };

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

  return (
    <div className="fade-in" style={{ maxWidth: "900px", margin: "0 auto", padding: "2rem" }}>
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

      {/* PROFILE PICTURE SECTION */}
      <div className="card" style={{ marginBottom: "2rem", padding: "2rem" }}>
        <h3 style={{ marginTop: 0, marginBottom: "1.5rem" }}>Profile Picture</h3>

        <div
          style={{
            display: "flex",
            gap: "2rem",
            flexWrap: "wrap",
            alignItems: "flex-start",
          }}
        >
          {/* PREVIEW */}
          <div style={{ flex: "0 0 200px", textAlign: "center" }}>
            <div
              style={{
                width: "180px",
                height: "180px",
                borderRadius: "50%",
                background: "var(--bg-input)",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                overflow: "hidden",
                border: "3px solid var(--border-subtle)",
                margin: "0 auto 1rem",
              }}
            >
              {previewPicture ? (
                <img
                  src={previewPicture}
                  alt="Profile"
                  style={{
                    width: "100%",
                    height: "100%",
                    objectFit: "cover",
                  }}
                  onError={() => setPreviewPicture("")}
                />
              ) : (
                <div style={{ fontSize: "3rem" }}>📸</div>
              )}
            </div>
            {previewPicture && (
              <p style={{ fontSize: "0.8rem", color: "var(--text-muted)", margin: 0 }}>
                Preview
              </p>
            )}
          </div>

          {/* INPUT */}
          <div style={{ flex: "1", minWidth: "250px" }}>
            {editMode === "picture" ? (
              <div>
                <label className="label-text">Image URL</label>
                <input
                  type="url"
                  placeholder="https://example.com/image.jpg"
                  value={picture}
                  onChange={(e) => handlePictureChange(e.target.value)}
                  style={{ marginBottom: "1rem" }}
                />
                <p
                  style={{
                    fontSize: "0.8rem",
                    color: "var(--text-muted)",
                    marginBottom: "1rem",
                  }}
                >
                  Paste a valid image URL. Preview updates automatically.
                </p>
                <div style={{ display: "flex", gap: "10px" }}>
                  <button
                    className="btn-primary"
                    onClick={updatePicture}
                    disabled={saving}
                    style={{ flex: 1 }}
                  >
                    {saving ? "Saving..." : "Save Picture"}
                  </button>
                  <button
                    className="btn-secondary"
                    onClick={() => {
                      setEditMode(null);
                      setPicture(profile.profilePicture || "");
                      setPreviewPicture(profile.profilePicture || "");
                    }}
                    disabled={saving}
                    style={{ flex: 1 }}
                  >
                    Cancel
                  </button>
                </div>
              </div>
            ) : (
              <div>
                <p style={{ color: "var(--text-muted)", marginBottom: "1rem" }}>
                  {picture ? "Picture set" : "No picture yet"}
                </p>
                <button
                  className="btn-secondary"
                  onClick={() => setEditMode("picture")}
                  style={{ width: "100%" }}
                >
                  {picture ? "Change Picture" : "Add Picture"}
                </button>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* PROFILE INFO SECTIONS */}
      <div style={{ display: "grid", gap: "1.5rem" }}>
        {/* USERNAME */}
        <div className="card" style={{ padding: "1.5rem" }}>
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              marginBottom: "1rem",
            }}
          >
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
                <button
                  className="btn-primary"
                  onClick={updateUsername}
                  disabled={saving}
                  style={{ flex: 1 }}
                >
                  {saving ? "Saving..." : "Save"}
                </button>
                <button
                  className="btn-secondary"
                  onClick={() => {
                    setEditMode(null);
                    setUserName(profile.userName || "");
                  }}
                  disabled={saving}
                  style={{ flex: 1 }}
                >
                  Cancel
                </button>
              </div>
            </div>
          ) : (
            <p style={{ margin: 0, fontSize: "1.1rem", fontWeight: 500 }}>
              {userName || "Not set"}
            </p>
          )}
        </div>

        {/* STUDIO NAME */}
        <div className="card" style={{ padding: "1.5rem" }}>
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              marginBottom: "1rem",
            }}
          >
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
                <button
                  className="btn-primary"
                  onClick={updateStudio}
                  disabled={saving}
                  style={{ flex: 1 }}
                >
                  {saving ? "Saving..." : "Save"}
                </button>
                <button
                  className="btn-secondary"
                  onClick={() => {
                    setEditMode(null);
                    setStudioName(profile.studioName || "");
                  }}
                  disabled={saving}
                  style={{ flex: 1 }}
                >
                  Cancel
                </button>
              </div>
            </div>
          ) : (
            <p style={{ margin: 0, fontSize: "1.1rem", fontWeight: 500 }}>
              {studioName || "Not set"}
            </p>
          )}
        </div>

        {/* SOCIAL URL */}
        <div className="card" style={{ padding: "1.5rem" }}>
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
              marginBottom: "1rem",
            }}
          >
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
                <button
                  className="btn-primary"
                  onClick={updateSocial}
                  disabled={saving}
                  style={{ flex: 1 }}
                >
                  {saving ? "Saving..." : "Save"}
                </button>
                <button
                  className="btn-secondary"
                  onClick={() => {
                    setEditMode(null);
                    setSocialUrl(profile.socialmediaUrl || "");
                  }}
                  disabled={saving}
                  style={{ flex: 1 }}
                >
                  Cancel
                </button>
              </div>
            </div>
          ) : (
            <p style={{ margin: 0, fontSize: "1.1rem", fontWeight: 500 }}>
              {socialUrl ? (
                <a
                  href={socialUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  style={{ color: "var(--accent-primary)", textDecoration: "none" }}
                >
                  {socialUrl}
                </a>
              ) : (
                "Not set"
              )}
            </p>
          )}
        </div>
      </div>
    </div>
  );
};

export default ProfilePage;