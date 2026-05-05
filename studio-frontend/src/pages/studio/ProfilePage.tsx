import React, { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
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

  const [profile, setProfile] = useState<Profile | null>(null);

  const [userName, setUserName] = useState("");
  const [studioName, setStudioName] = useState("");
  const [socialUrl, setSocialUrl] = useState("");
  const [picture, setPicture] = useState("");

  // ✅ LOAD PROFILE
  const loadProfile = async () => {
    try {
      const res = await api.get(`/api/profile/${id}`);
      setProfile(res.data);

      setUserName(res.data.userName || "");
      setStudioName(res.data.studioName || "");
      setSocialUrl(res.data.socialmediaUrl || "");
      setPicture(res.data.profilePicture || "");
    } catch (err) {
      console.error(err);
      alert("Failed to load profile");
    }
  };

  useEffect(() => {
    if (id) loadProfile();
  }, [id]);

  // ✅ UPDATE FUNCTIONS

  const updateUsername = async () => {
    await api.put(`/api/profile/${id}/username`, null, {
      params: { name: userName },
    });
    alert("Username updated");
  };

  const updateStudio = async () => {
    await api.put(`/api/profile/${id}/studio`, null, {
      params: { name: studioName },
    });
    alert("Studio updated");
  };

  const updateSocial = async () => {
    await api.put(`/api/profile/${id}/social`, null, {
      params: { url: socialUrl },
    });
    alert("Social updated");
  };

  const updatePicture = async () => {
    await api.put(`/api/profile/${id}/picture`, null, {
      params: { url: picture },
    });
    alert("Picture updated");
  };

  if (!profile) return <div>Loading...</div>;

  return (
    <div style={{ padding: "2rem" }}>
      <h2>Profile Settings</h2>

      <div>
        <input value={userName} onChange={(e) => setUserName(e.target.value)} placeholder="Username" />
        <button onClick={updateUsername}>Update</button>
      </div>

      <div>
        <input value={studioName} onChange={(e) => setStudioName(e.target.value)} placeholder="Studio Name" />
        <button onClick={updateStudio}>Update</button>
      </div>

      <div>
        <input value={socialUrl} onChange={(e) => setSocialUrl(e.target.value)} placeholder="Social URL" />
        <button onClick={updateSocial}>Update</button>
      </div>

      <div>
        <input value={picture} onChange={(e) => setPicture(e.target.value)} placeholder="Profile Picture URL" />
        <button onClick={updatePicture}>Update</button>
      </div>
    </div>
  );
};

export default ProfilePage;