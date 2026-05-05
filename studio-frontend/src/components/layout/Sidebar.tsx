import React from 'react';
import { Link, useLocation } from 'react-router-dom';

interface SidebarItemProps {
  to: string;
  label: string;
  icon?: string;
  collapsed?: boolean;
  onClick?: () => void;
}

const SidebarItem: React.FC<SidebarItemProps> = ({ to, label, icon, collapsed, onClick }) => {
  const location = useLocation();
  const isActive = location.pathname === to;

  return (
    <Link
      to={to}
      onClick={onClick}
      title={collapsed ? label : ""}
      style={{
        padding: collapsed ? '12px 0' : '12px 16px',
        borderRadius: '12px',
        textDecoration: 'none',
        color: isActive ? 'var(--text-main)' : 'var(--text-muted)',
        background: isActive ? 'var(--accent-gradient)' : 'transparent',
        fontSize: '0.95rem',
        display: 'flex',
        alignItems: 'center',
        justifyContent: collapsed ? 'center' : 'flex-start',
        gap: collapsed ? '0' : '12px',
        transition: 'var(--transition)',
        fontWeight: isActive ? '600' : '500',
        marginBottom: '4px',
        boxShadow: isActive ? '0 4px 12px rgba(59, 130, 246, 0.25)' : 'none',
        width: '100%'
      }}
      className="sidebar-link"
    >
      <span style={{ fontSize: '1.2rem', opacity: isActive ? 1 : 0.7 }}>{icon}</span>
      {!collapsed && <span className="sidebar-label">{label}</span>}
    </Link>
  );
};

interface SidebarSectionProps {
  title: string;
  children: React.ReactNode;
  collapsed?: boolean;
}

const SidebarSection: React.FC<SidebarSectionProps> = ({ title, children, collapsed }) => (
  
  <div style={{ marginBottom: collapsed ? '1rem' : '1.75rem' }}>
    {!collapsed && (
      <div style={{
        fontSize: '0.65rem',
        fontWeight: 800,
        color: 'var(--text-muted)',
        marginBottom: '0.75rem',
        paddingLeft: '12px',
        textTransform: 'uppercase',
        letterSpacing: '0.12em',
        opacity: 0.5
      }}>
        {title}
      </div>
    )}
    <div style={{ display: 'flex', flexDirection: 'column', alignItems: collapsed ? 'center' : 'stretch' }}>
      {children}
    </div>
  </div>
);

interface SidebarProps {
  isOpen: boolean;
  onClose: () => void;
  isCollapsed: boolean;
  onToggleCollapse: () => void;
}

const Sidebar: React.FC<SidebarProps> = ({ isOpen, onClose, isCollapsed, onToggleCollapse }) => {
  const photographerId = localStorage.getItem("photographerId");
  return (
    <>
      <div className={`sidebar-overlay ${isOpen ? 'visible' : ''}`} onClick={onClose} />
      <aside className={`sidebar ${isOpen ? 'open' : ''} ${isCollapsed ? 'collapsed' : ''}`}>
        <div style={{ 
          padding: isCollapsed ? '0' : '0 1.5rem', 
          height: 'var(--navbar-height)', 
          display: 'flex', 
          alignItems: 'center', 
          borderBottom: '1px solid var(--border-subtle)',
          justifyContent: isCollapsed ? 'center' : 'space-between'
        }}>
          {!isCollapsed && (
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
              <span style={{ fontSize: '1.2rem' }}>📸</span>
              <h3 style={{ margin: 0, color: 'var(--text-main)', fontSize: '1rem', fontWeight: 800, letterSpacing: '-0.02em' }}>STUDIO OPS</h3>
            </div>
          )}
          
          <button 
            className="collapse-toggle-btn" 
            onClick={onToggleCollapse} 
            title={isCollapsed ? "Expand Menu" : "Collapse Menu"}
          >
            {isCollapsed ? (
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round">
                <polyline points="9 18 15 12 9 6"></polyline>
              </svg>
            ) : (
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round">
                <line x1="18" y1="6" x2="6" y2="18"></line>
                <line x1="6" y1="6" x2="18" y2="18"></line>
              </svg>
            )}
          </button>
        </div>

        <div style={{ padding: isCollapsed ? '1rem 0.5rem' : '1.5rem 1rem', overflowY: 'auto', flex: 1 }}>
          <SidebarSection title="Management" collapsed={isCollapsed}>
            <SidebarItem to="/dashboard" label="Overview" icon="🏠" collapsed={isCollapsed} onClick={onClose} />
            <SidebarItem to="/studio/orders" label="Print Orders" icon="🖼️" collapsed={isCollapsed} onClick={onClose} />
          </SidebarSection>

          <SidebarSection title="Studio" collapsed={isCollapsed}>
            <SidebarItem to="/studio/quotations" label="Quotations" icon="📄" collapsed={isCollapsed} onClick={onClose} />
            <SidebarItem to="/studio/bills" label="Invoices" icon="🧾" collapsed={isCollapsed} onClick={onClose} />
          </SidebarSection>

          <SidebarSection title="Finance" collapsed={isCollapsed}>
            <SidebarItem to="/studio/expenses" label="Expenses" icon="💸" collapsed={isCollapsed} onClick={onClose} />
            <SidebarItem to="/studio/revenue" label="Revenue" icon="📊" collapsed={isCollapsed} onClick={onClose} />
          </SidebarSection>

          <SidebarSection title="System" collapsed={isCollapsed}>
            <SidebarItem to={`/profile/${photographerId}`} label="Settings" icon="⚙️" collapsed={isCollapsed} onClick={onClose} />
            <SidebarItem to="/support" label="Support" icon="💬" collapsed={isCollapsed} onClick={onClose} />
          </SidebarSection>
        </div>

        {!isCollapsed && (
          <div style={{ 
            padding: '1.25rem', 
            borderTop: '1px solid var(--border-subtle)', 
            fontSize: '0.7rem', 
            color: 'var(--text-muted)',
            background: 'rgba(0,0,0,0.1)'
          }}>
            <div style={{ fontWeight: 600, color: 'var(--text-main)', marginBottom: '4px' }}>StudioPro Business</div>
            <div>Build v1.4.0</div>
          </div>
        )}
      </aside>

      <style>{`
        .collapse-toggle-btn {
          background: var(--bg-input);
          border: 1px solid var(--border-subtle);
          color: var(--text-muted);
          border-radius: 8px;
          cursor: pointer;
          display: flex;
          align-items: center;
          justify-content: center;
          width: 28px;
          height: 28px;
          transition: var(--transition);
        }
        .collapse-toggle-btn:hover {
          color: var(--accent-primary);
          border-color: var(--accent-primary);
          background: rgba(59, 130, 246, 0.1);
        }
        @media (max-width: 1024px) {
          .collapse-toggle-btn { display: none; }
          .sidebar-label { display: block !important; }
        }
      `}</style>
    </>
  );
};

export default Sidebar;
