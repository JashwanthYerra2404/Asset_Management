import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import * as cycleApi from '../../api/cycleApi';
import StatusBadge from '../../components/StatusBadge';

export default function CoordinatorDashboard() {
  const queryClient = useQueryClient();
  const { data: cycles, isLoading } = useQuery({ queryKey: ['cycles'], queryFn: () => cycleApi.getAll().then(r => r.data) });

  const deleteMutation = useMutation({
    mutationFn: (id) => cycleApi.remove(id),
    onSuccess: () => queryClient.invalidateQueries(['cycles']),
  });

  const handleDelete = (id) => {
    if (window.confirm('Are you sure you want to delete this cycle? This will delete all associated verification tasks as well.')) {
      deleteMutation.mutate(id);
    }
  };

  const active = cycles?.filter(c => c.status === 'IN_PROGRESS').length || 0;
  const pendingHod = cycles?.filter(c => c.status === 'PENDING_HOD').length || 0;
  const complete = cycles?.filter(c => c.status === 'COMPLETE').length || 0;

  return (
    <div className="page-container fade-in">
      <div className="page-header">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <div><h1>Coordinator Dashboard</h1><p>Manage verification cycles</p></div>
          <Link to="/coordinator/create-cycle" className="btn btn-primary">+ New Cycle</Link>
        </div>
      </div>

      <div className="grid-3" style={{ marginBottom: 32 }}>
        <div className="stat-card primary"><div className="stat-value">{active}</div><div className="stat-label">Active Cycles</div></div>
        <div className="stat-card accent"><div className="stat-value">{pendingHod}</div><div className="stat-label">Pending HOD</div></div>
        <div className="stat-card secondary"><div className="stat-value">{complete}</div><div className="stat-label">Completed</div></div>
      </div>

      <div className="glass-card">
        <h3 style={{ marginBottom: 16 }}>All Cycles</h3>
        {isLoading ? <p className="loading-pulse">Loading...</p> : !cycles?.length ? (
          <div className="empty-state"><div className="empty-icon">📋</div><h3>No cycles yet</h3><p>Create your first verification cycle</p></div>
        ) : (
          <table className="data-table">
            <thead><tr><th>Name</th><th>Department</th><th>FY</th><th>Progress</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>
              {cycles.map(c => (
                <tr key={c.id}>
                  <td style={{ fontWeight: 500 }}>{c.name}</td>
                  <td>{c.department || '—'}</td>
                  <td>{c.financialYear}</td>
                  <td>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                      <div className="progress-bar" style={{ width: 80 }}>
                        <div className="progress-fill" style={{ width: `${c.totalItems ? (c.verifiedItems / c.totalItems) * 100 : 0}%` }} />
                      </div>
                      <span style={{ fontSize: 12, color: 'var(--text-muted)' }}>{c.verifiedItems || 0}/{c.totalItems || 0}</span>
                    </div>
                  </td>
                  <td><StatusBadge status={c.status} /></td>
                  <td>
                    <div style={{ display: 'flex', gap: 8 }}>
                      <Link to={`/coordinator/review-batch/${c.id}`} className="btn btn-ghost btn-sm">Review</Link>
                      <button className="btn btn-danger btn-sm" onClick={() => handleDelete(c.id)} disabled={deleteMutation.isPending}>Delete</button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
