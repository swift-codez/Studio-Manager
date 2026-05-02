import React, { useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import api from "../../services/api";

const ClientRegisterPage: React.FC = () => {

  const { token } = useParams();
  const navigate = useNavigate();

  const [name,setName] = useState("");
  const [phone,setPhone] = useState("");
  const [email,setEmail] = useState("");

  const register = async () => {

    if(!name || !phone || !email){
      alert("Please fill all fields");
      return;
    }

    try{

      await api.post("/api/public/register",{
        name,
        phone,
        email,
        token
      });

      localStorage.setItem("gallery_registered","true");

      navigate(`/public/${token}/follow`);

    }catch(err){
      console.error(err);
      alert("Registration failed");
    }

  };

  return (
    <div className="auth-wrapper">
      <div className="login-card">
        <div className="register-brand-side">
          <div className="brand-content">
            <div style={{ marginBottom: '1rem', background: 'rgba(255,255,255,0.2)', width: 'fit-content', padding: '8px 12px', borderRadius: '8px' }}>
              📸 StudioPro Gallery
            </div>
            <h1 style={{ fontSize: '2.5rem', fontWeight: 'bold', lineHeight: '1.2', margin: 0 }}>
              Access your<br /> private gallery.
            </h1>
            <p style={{ opacity: 0.8, marginTop: '1rem' }}>
              Please register to view and download your professional photos.
            </p>
          </div>
        </div>

        <div className="login-form-side">
          <div>
            <h2 style={{ margin: 0 }}>Register to View</h2>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginTop: '0.5rem' }}>
              Enter your details to continue to the gallery.
            </p>
          </div>

          <div style={{ marginTop: '2rem' }}>
            <div style={{ marginBottom: '1.5rem' }}>
              <label className="label-text">Full Name</label>
              <input
                placeholder="John Doe"
                value={name}
                onChange={(e)=>setName(e.target.value)}
              />
            </div>

            <div style={{ marginBottom: '1.5rem' }}>
              <label className="label-text">Phone Number</label>
              <input
                placeholder="+1 (555) 000-0000"
                value={phone}
                onChange={(e)=>setPhone(e.target.value)}
              />
            </div>

            <div style={{ marginBottom: '1.5rem' }}>
              <label className="label-text">Email Address</label>
              <input
                placeholder="john@example.com"
                value={email}
                onChange={(e)=>setEmail(e.target.value)}
              />
            </div>

            <button className="btn-primary" style={{ width: '100%', marginTop: '1rem' }} onClick={register}>
              Continue to Gallery
            </button>
          </div>

          <div style={{ marginTop: '2rem', textAlign: 'center', borderTop: '1px solid var(--border-subtle)', paddingTop: '2rem' }}>
            <p style={{ color: 'var(--text-muted)', fontSize: '0.85rem' }}>
              By continuing, you agree to our terms of service and privacy policy.
            </p>
          </div>
        </div>
      </div>
    </div>
  );

};

export default ClientRegisterPage;
