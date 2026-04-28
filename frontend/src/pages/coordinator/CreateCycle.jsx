import { useForm } from 'react-hook-form';
import { useMutation } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext';
import * as cycleApi from '../../api/cycleApi';
import { useState } from 'react';
import { DEPARTMENTS } from '../../constants/departments';

export default function CreateCycle() {
  const { register, handleSubmit, formState: { errors } } = useForm();
  const { user } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState('');

  const mutation = useMutation({
    mutationFn: (data) => cycleApi.create({ ...data, createdBy: user.userId }),
    onSuccess: () => navigate('/coordinator'),
    onError: (err) => setError(err.response?.data?.error || 'Failed to create cycle'),
  });

  return (
    <div className="page-container fade-in">
      <div className="page-header"><h1>Create Verification Cycle</h1><p>Define scope and time period</p></div>
      <div className="glass-card" style={{ maxWidth: 640 }}>
        <form onSubmit={handleSubmit((data) => mutation.mutate(data))}>
          <div className="form-group"><label className="form-label">Cycle Name *</label><input className="form-input" placeholder="e.g., FY 2024-25 CSE Verification" {...register('name', { required: 'Required' })} />{errors.name && <div className="form-error">{errors.name.message}</div>}</div>
          <div className="grid-2">
            <div className="form-group"><label className="form-label">Financial Year *</label><input className="form-input" placeholder="2024-25" {...register('financialYear', { required: 'Required' })} /></div>
            <div className="form-group"><label className="form-label">Department *</label><select className="form-select" {...register('department', { required: 'Required' })}><option value="">Select department</option>{DEPARTMENTS.map(d => <option key={d} value={d}>{d}</option>)}</select>{errors.department && <div className="form-error">{errors.department.message}</div>}</div>
            <div className="form-group"><label className="form-label">Start Date</label><input type="date" className="form-input" {...register('startDate')} /></div>
            <div className="form-group"><label className="form-label">End Date</label><input type="date" className="form-input" {...register('endDate')} /></div>
          </div>
          {error && <div className="form-error" style={{ marginBottom: 16 }}>{error}</div>}
          <button type="submit" className="btn btn-primary" disabled={mutation.isPending}>{mutation.isPending ? 'Creating...' : 'Create Cycle'}</button>
        </form>
      </div>
    </div>
  );
}
