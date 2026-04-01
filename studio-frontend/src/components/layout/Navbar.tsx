
import React from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';

interface NavbarProps {
  onMenuClick: () => void;
}

const Navbar: React.FC<NavbarProps> = ({ onMenuClick }) => {
  const navigate = useNavigate();
  const location = useLocation();

  const handleLogout = () => {
    localStorage.removeItem('token');
    navigate('/login');
  };

  // useLocation().pathname correctly returns the current route (e.g., /public/TOKEN)
  // regardless of whether the app is using BrowserRouter or HashRouter.
  const isPublic = location.pathname.includes('/public');

  return (
    <nav className="navbar">
      <div style={{ display: 'flex', alignItems: 'center' }}>
        {!isPublic && (
          <button className="global-menu-btn" onClick={onMenuClick} aria-label="Toggle Menu">
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
              <line x1="3" y1="12" x2="21" y2="12"></line>
              <line x1="3" y1="6" x2="21" y2="6"></line>
              <line x1="3" y1="18" x2="21" y2="18"></line>
            </svg>
          </button>
        )}
        <Link to={isPublic ? "#" : "/dashboard"} className="navbar-logo">
          <span style={{ fontSize: '1.5rem' }}>📸</span>
          <span>StudioPro</span>
        </Link>
      </div>

      {!isPublic && (
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
          <button className="btn-secondary" onClick={handleLogout} style={{ padding: '0.6rem 1rem', fontSize: '0.85rem' }}>
            <span className="desktop-only">Log Out</span>
            <span className="mobile-only" style={{ display: 'none' }}>Logout</span>
          </button>
        </div>
      )}

      <style>{`
        @media (max-width: 640px) {
          .desktop-only { display: none; }
          .mobile-only { display: inline; }
        }
      `}</style>
    </nav>
  );
};

export default Navbar;
