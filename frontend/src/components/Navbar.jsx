import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

const NAV_LINKS = {
  ADMIN: [
    { to: '/admin', label: 'Dashboard' },
    { to: '/admin/upload-inventory', label: 'Upload' },
    { to: '/admin/manage-inventory', label: 'Inventory' },
    { to: '/admin/assign-roles', label: 'Roles' },
  ],
  COORDINATOR: [
    { to: '/coordinator', label: 'Dashboard' },
    { to: '/coordinator/create-cycle', label: 'New Cycle' },
  ],
  VERIFIER: [
    { to: '/verifier', label: 'Dashboard' },
  ],
  CUSTODIAN: [
    { to: '/custodian', label: 'Dashboard' },
  ],
  HOD: [
    { to: '/hod', label: 'Dashboard' },
  ],
};

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  if (!user) return null;

  const links = NAV_LINKS[user.role] || [];

  const handleLogout = () => { logout(); navigate('/login'); };

  return (
    <nav className="navbar">
      <div className="navbar-brand">
        <div className="brand-icon">✓</div>
        <span>AssetVerify</span>
      </div>

      <div className="navbar-links">
        {links.map((link) => (
          <NavLink key={link.to} to={link.to} end className={({ isActive }) => isActive ? 'active' : ''}>
            {link.label}
          </NavLink>
        ))}
      </div>

      <div className="navbar-user">
        <span className={`user-badge role-${user.role.toLowerCase()}`}>{user.role}</span>
        <span style={{ fontSize: 14, color: 'var(--text-secondary)' }}>{user.fullName || user.username}</span>
        <button className="btn btn-ghost btn-sm" onClick={handleLogout}>Logout</button>
      </div>
    </nav>
  );
}
