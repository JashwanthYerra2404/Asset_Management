import { useState, useMemo } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import * as inventoryApi from '../../api/inventoryApi';
import * as verificationApi from '../../api/verificationApi';
import StatusBadge from '../../components/StatusBadge';

export default function CustodianDashboard() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const [selectedTasks, setSelectedTasks] = useState([]);

  const { data: items, isLoading: isItemsLoading } = useQuery({ 
    queryKey: ['my-items'], 
    queryFn: () => inventoryApi.getByCustodian(user.userId).then(r => r.data).catch(() => []) 
  });

  const { data: tasks, isLoading: isTasksLoading } = useQuery({
    queryKey: ['my-tasks', user.userId],
    queryFn: () => verificationApi.getByCustodian(user.userId).then(r => r.data).catch(() => [])
  });

  const bulkAcceptMutation = useMutation({
    mutationFn: (taskIds) => verificationApi.bulkAccept(taskIds),
    onSuccess: () => {
      queryClient.invalidateQueries(['my-tasks']);
      setSelectedTasks([]);
      alert('Selected assets have been successfully accepted!');
    },
    onError: (err) => {
      alert(err.response?.data?.error || 'Failed to bulk accept assets');
    }
  });

  const taskMap = useMemo(() => {
    const map = new Map();
    if (tasks) {
      tasks.forEach(t => {
        const existing = map.get(t.inventoryItemId);
        if (!existing || t.id > existing.id) {
          map.set(t.inventoryItemId, t);
        }
      });
    }
    return map;
  }, [tasks]);

  const toggleSelection = (taskId) => {
    setSelectedTasks(prev => 
      prev.includes(taskId) ? prev.filter(id => id !== taskId) : [...prev, taskId]
    );
  };

  const isLoading = isItemsLoading || isTasksLoading;

  const selectableTasksCount = items?.filter(i => {
    const t = taskMap.get(i.id);
    return t && t.submitted && t.custodianAccepted === null;
  }).length || 0;

  const handleSelectAll = (e) => {
    if (e.target.checked) {
      const selectableIds = items.map(i => taskMap.get(i.id))
        .filter(t => t && t.submitted && t.custodianAccepted === null)
        .map(t => t.id);
      setSelectedTasks(selectableIds);
    } else {
      setSelectedTasks([]);
    }
  };

  const handleBulkAccept = () => {
    if (selectedTasks.length === 0) return;
    if (window.confirm(`Are you sure you want to accept the verification for ${selectedTasks.length} assets?`)) {
      bulkAcceptMutation.mutate(selectedTasks);
    }
  };

  return (
    <div className="page-container fade-in">
      <div className="page-header"><h1>Custodian Dashboard</h1><p>Your assigned assets</p></div>

      <div className="grid-3" style={{ marginBottom: 32 }}>
        <div className="stat-card primary"><div className="stat-value">{items?.length || 0}</div><div className="stat-label">My Assets</div></div>
        <div className="stat-card secondary"><div className="stat-value">{items?.filter(i => i.status === 'AVAILABLE').length || 0}</div><div className="stat-label">Available</div></div>
        <div className="stat-card danger"><div className="stat-value">{items?.filter(i => i.status !== 'AVAILABLE' && i.status !== 'NOT_VERIFIED').length || 0}</div><div className="stat-label">Issues</div></div>
      </div>

      <div className="glass-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
          <h3 style={{ margin: 0 }}>My Assets</h3>
          <button
            className="btn btn-primary btn-sm"
            disabled={selectedTasks.length === 0 || bulkAcceptMutation.isPending}
            onClick={handleBulkAccept}
          >
            {bulkAcceptMutation.isPending ? 'Accepting...' : `Bulk Accept Selected (${selectedTasks.length})`}
          </button>
        </div>
        {isLoading ? <p className="loading-pulse">Loading...</p> : !items?.length ? (
          <div className="empty-state"><div className="empty-icon">📦</div><h3>No assets assigned</h3></div>
        ) : (
          <table className="data-table">
            <thead>
              <tr>
                <th style={{ width: 40, textAlign: 'center' }}>
                  <input
                    type="checkbox"
                    onChange={handleSelectAll}
                    checked={selectedTasks.length > 0 && selectedTasks.length === selectableTasksCount}
                    disabled={selectableTasksCount === 0}
                    style={{ accentColor: 'var(--primary)', width: 16, height: 16, cursor: 'pointer' }}
                  />
                </th>
                <th>Tag</th>
                <th>Name</th>
                <th>Location</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {items.map(i => {
                const task = taskMap.get(i.id);
                const isReviewable = task && task.submitted && task.custodianAccepted === null;
                const isReviewed = task && task.custodianAccepted !== null;
                const isPendingVerification = !task || !task.submitted;

                return (
                  <tr key={i.id}>
                    <td style={{ textAlign: 'center' }}>
                      <input
                        type="checkbox"
                        checked={task ? selectedTasks.includes(task.id) : false}
                        onChange={() => task && toggleSelection(task.id)}
                        disabled={!isReviewable}
                        style={{ accentColor: 'var(--primary)', width: 16, height: 16, cursor: isReviewable ? 'pointer' : 'not-allowed' }}
                      />
                    </td>
                    <td style={{ fontFamily: 'monospace', fontSize: 13 }}>{i.assetTagNumber}</td>
                    <td>{i.assetName}</td>
                    <td>{i.assetLocation || '—'}</td>
                    <td><StatusBadge status={i.status} /></td>
                    <td>
                      {isReviewed ? (
                        <span style={{ fontSize: 12, color: 'var(--text-muted)' }}>Reviewed</span>
                      ) : isPendingVerification ? (
                        <span style={{ fontSize: 12, color: 'var(--text-muted)' }}>Pending Verification</span>
                      ) : (
                        <Link to={`/custodian/review/${i.id}`} className="btn btn-ghost btn-sm">Review</Link>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
