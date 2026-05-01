import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import * as inventoryApi from '../../api/inventoryApi';
import * as cycleApi from '../../api/cycleApi';
import * as reportApi from '../../api/reportApi';
import StatusBadge from '../../components/StatusBadge';

export default function AdminDashboard() {
  const { data: items } = useQuery({ queryKey: ['inventory'], queryFn: () => inventoryApi.getAll().then(r => r.data) });
  const { data: cycles } = useQuery({ queryKey: ['cycles'], queryFn: () => cycleApi.getAll().then(r => r.data).catch(() => []) });

  const totalItems = items?.length || 0;
  const available = items?.filter(i => i.status === 'AVAILABLE').length || 0;
  const issues = items?.filter(i => i.status !== 'AVAILABLE' && i.status !== 'NOT_VERIFIED').length || 0;
  const pendingCycles = cycles?.filter(c => c.status === 'PENDING_ADMIN') || [];
  const completedCycles = cycles?.filter(c => c.status === 'COMPLETE') || [];
  const activeCycles = cycles?.filter(c => c.status !== 'COMPLETE').length || 0;

  const handleDownloadPdf = async (cycleId, cycleName) => {
    try {
      const { data } = await reportApi.downloadPdf(cycleId);
      const url = window.URL.createObjectURL(new Blob([data]));
      const link = document.createElement('a');
      link.href = url;
      link.download = `${cycleName || 'report-' + cycleId}.pdf`;
      link.click();
      window.URL.revokeObjectURL(url);
    } catch {
      alert('Failed to download PDF report.');
    }
  };

  return (
    <div className="page-container fade-in">
      <div className="page-header">
        <h1>Admin Dashboard</h1>
        <p>System overview and management</p>
      </div>

      <div className="grid-4" style={{ marginBottom: 32 }}>
        <div className="stat-card primary">
          <div className="stat-value">{totalItems}</div>
          <div className="stat-label">Total Assets</div>
        </div>
        <div className="stat-card secondary">
          <div className="stat-value">{available}</div>
          <div className="stat-label">Available</div>
        </div>
        <div className="stat-card danger">
          <div className="stat-value">{issues}</div>
          <div className="stat-label">Issues Found</div>
        </div>
        <div className="stat-card accent">
          <div className="stat-value">{activeCycles}</div>
          <div className="stat-label">Active Cycles</div>
        </div>
      </div>

      {pendingCycles.length > 0 && (
        <div className="glass-card" style={{ marginBottom: 32, borderLeft: '4px solid var(--primary)' }}>
          <h3 style={{ marginBottom: 16 }}>📋 Reports Awaiting Your Approval</h3>
          <table className="data-table">
            <thead><tr><th>Cycle</th><th>Department</th><th>FY</th><th>Items</th><th>Action</th></tr></thead>
            <tbody>
              {pendingCycles.map(c => (
                <tr key={c.id}>
                  <td style={{ fontWeight: 500 }}>{c.name}</td>
                  <td>{c.department}</td>
                  <td>{c.financialYear}</td>
                  <td>{c.totalItems}</td>
                  <td><Link to={`/admin/review/${c.id}`} className="btn btn-primary btn-sm">Review & Finalize</Link></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="grid-3" style={{ marginBottom: 32 }}>
        <Link to="/admin/upload-inventory" className="glass-card" style={{ textDecoration: 'none' }}>
          <div style={{ fontSize: 32, marginBottom: 12 }}>📦</div>
          <h3 style={{ marginBottom: 4 }}>Upload Inventory</h3>
          <p style={{ color: 'var(--text-muted)', fontSize: 14 }}>Bulk Excel upload or add items individually</p>
        </Link>
        <Link to="/admin/manage-inventory" className="glass-card" style={{ textDecoration: 'none' }}>
          <div style={{ fontSize: 32, marginBottom: 12 }}>🔗</div>
          <h3 style={{ marginBottom: 4 }}>Manage Inventory</h3>
          <p style={{ color: 'var(--text-muted)', fontSize: 14 }}>View items and assign custodians</p>
        </Link>
        <Link to="/admin/assign-roles" className="glass-card" style={{ textDecoration: 'none' }}>
          <div style={{ fontSize: 32, marginBottom: 12 }}>👥</div>
          <h3 style={{ marginBottom: 4 }}>Manage Roles</h3>
          <p style={{ color: 'var(--text-muted)', fontSize: 14 }}>Assign roles to users individually or in bulk</p>
        </Link>
      </div>

      {completedCycles.length > 0 && (
        <div className="glass-card" style={{ marginBottom: 32, borderLeft: '4px solid var(--secondary)' }}>
          <h3 style={{ marginBottom: 4 }}>📁 Completed Reports Archive</h3>
          <p style={{ color: 'var(--text-muted)', fontSize: 13, marginBottom: 16 }}>Finalized and cryptographically sealed verification reports</p>
          <table className="data-table">
            <thead><tr><th>Cycle</th><th>Department</th><th>FY</th><th>Items</th><th>Verified</th><th>Status</th><th>Report</th></tr></thead>
            <tbody>
              {completedCycles.map(c => (
                <tr key={c.id}>
                  <td style={{ fontWeight: 500 }}>{c.name}</td>
                  <td>{c.department}</td>
                  <td>{c.financialYear}</td>
                  <td>{c.totalItems}</td>
                  <td>{c.verifiedItems || 0}</td>
                  <td><StatusBadge status={c.status} /></td>
                  <td>
                    <button className="btn btn-ghost btn-sm" onClick={() => handleDownloadPdf(c.id, c.name)}>
                      📄 Download PDF
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {items && items.length > 0 && (
        <div className="glass-card">
          <h3 style={{ marginBottom: 16 }}>Recent Inventory Items</h3>
          <table className="data-table">
            <thead><tr><th>Asset Tag</th><th>Name</th><th>Department</th><th>Status</th></tr></thead>
            <tbody>
              {items.slice(0, 8).map(item => (
                <tr key={item.id}>
                  <td style={{ fontWeight: 500, fontFamily: 'monospace', fontSize: 13 }}>{item.assetTagNumber}</td>
                  <td>{item.assetName}</td>
                  <td>{item.department || '—'}</td>
                  <td><StatusBadge status={item.status} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
