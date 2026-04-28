import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import * as cycleApi from '../../api/cycleApi';
import StatusBadge from '../../components/StatusBadge';

export default function HodDashboard() {
  const { data: cycles, isLoading } = useQuery({ queryKey: ['cycles'], queryFn: () => cycleApi.getAll().then(r => r.data) });

  const pendingReview = cycles?.filter(c => c.status === 'PENDING_HOD') || [];
  const completed = cycles?.filter(c => c.status === 'COMPLETE') || [];

  return (
    <div className="page-container fade-in">
      <div className="page-header"><h1>HOD Dashboard</h1><p>Review and approve verification reports</p></div>

      <div className="grid-3" style={{ marginBottom: 32 }}>
        <div className="stat-card accent"><div className="stat-value">{pendingReview.length}</div><div className="stat-label">Pending Review</div></div>
        <div className="stat-card secondary"><div className="stat-value">{completed.length}</div><div className="stat-label">Approved</div></div>
        <div className="stat-card primary"><div className="stat-value">{cycles?.length || 0}</div><div className="stat-label">Total Cycles</div></div>
      </div>

      {pendingReview.length > 0 && (
        <div className="glass-card" style={{ marginBottom: 24 }}>
          <h3 style={{ marginBottom: 16, color: 'var(--accent)' }}>⏳ Pending Your Approval</h3>
          <table className="data-table">
            <thead><tr><th>Name</th><th>Department</th><th>FY</th><th>Progress</th><th>Action</th></tr></thead>
            <tbody>
              {pendingReview.map(c => (
                <tr key={c.id}>
                  <td style={{ fontWeight: 500 }}>{c.name}</td>
                  <td>{c.department}</td>
                  <td>{c.financialYear}</td>
                  <td>{c.verifiedItems || 0}/{c.totalItems || 0}</td>
                  <td><Link to={`/hod/approve/${c.id}`} className="btn btn-primary btn-sm">Review</Link></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className="glass-card">
        <h3 style={{ marginBottom: 16 }}>All Cycles</h3>
        {isLoading ? <p className="loading-pulse">Loading...</p> : (
          <table className="data-table">
            <thead><tr><th>Name</th><th>Department</th><th>Status</th></tr></thead>
            <tbody>
              {(cycles || []).map(c => (
                <tr key={c.id}><td>{c.name}</td><td>{c.department}</td><td><StatusBadge status={c.status} /></td></tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
