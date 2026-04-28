import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import * as inventoryApi from '../../api/inventoryApi';
import FileUpload from '../../components/FileUpload';

export default function UploadInventory() {
  const [mode, setMode] = useState('bulk');
  const [result, setResult] = useState(null);
  const queryClient = useQueryClient();
  const { register, handleSubmit, reset, formState: { errors } } = useForm();

  const bulkMutation = useMutation({
    mutationFn: (file) => inventoryApi.bulkUpload(file),
    onSuccess: (res) => { setResult(res.data); queryClient.invalidateQueries(['inventory']); },
    onError: (err) => setResult({ error: err.response?.data?.error || 'Upload failed' }),
  });

  const singleMutation = useMutation({
    mutationFn: (data) => inventoryApi.create(data),
    onSuccess: () => { setResult({ message: 'Item created successfully' }); reset(); queryClient.invalidateQueries(['inventory']); },
    onError: (err) => setResult({ error: err.response?.data?.error || 'Creation failed' }),
  });

  const onSingleSubmit = (data) => singleMutation.mutate({ ...data, totalQty: parseInt(data.totalQty) || 1 });

  return (
    <div className="page-container fade-in">
      <div className="page-header">
        <h1>Upload Inventory</h1>
        <p>Add assets via Excel upload or manual entry</p>
      </div>

      <div style={{ display: 'flex', gap: 8, marginBottom: 24 }}>
        <button className={`btn ${mode === 'bulk' ? 'btn-primary' : 'btn-ghost'}`} onClick={() => setMode('bulk')}>Bulk Upload</button>
        <button className={`btn ${mode === 'single' ? 'btn-primary' : 'btn-ghost'}`} onClick={() => setMode('single')}>Single Entry</button>
      </div>

      {result && (
        <div className="glass-card" style={{ marginBottom: 24, borderColor: result.error ? 'var(--danger)' : 'var(--secondary)' }}>
          {result.error ? <span style={{ color: 'var(--danger)' }}>❌ {result.error}</span> : <span style={{ color: 'var(--secondary)' }}>✅ {result.message || `Imported ${result.count} items`}</span>}
        </div>
      )}

      {mode === 'bulk' ? (
        <div className="glass-card">
          <h3 style={{ marginBottom: 16 }}>Excel Upload</h3>
          <p style={{ color: 'var(--text-muted)', fontSize: 13, marginBottom: 20 }}>Columns: Sl.No | Asset Tag Number | Asset Name | Total Qty | Supplier Name | Dept | Funds from | Indentor | PO Number | Location | Warranty | Present Location | Remarks | Comments</p>
          <FileUpload label="Drop your Excel file here" accept=".xlsx,.xls" onFileSelect={(file) => bulkMutation.mutate(file)} />
          {bulkMutation.isPending && <p className="loading-pulse" style={{ marginTop: 16, textAlign: 'center' }}>Uploading...</p>}
        </div>
      ) : (
        <div className="glass-card">
          <h3 style={{ marginBottom: 20 }}>Add Single Item</h3>
          <form onSubmit={handleSubmit(onSingleSubmit)}>
            <div className="grid-2">
              <div className="form-group">
                <label className="form-label">Asset Tag Number *</label>
                <input className="form-input" {...register('assetTagNumber', { required: 'Required' })} />
                {errors.assetTagNumber && <div className="form-error">{errors.assetTagNumber.message}</div>}
              </div>
              <div className="form-group">
                <label className="form-label">Asset Name *</label>
                <input className="form-input" {...register('assetName', { required: 'Required' })} />
                {errors.assetName && <div className="form-error">{errors.assetName.message}</div>}
              </div>
              <div className="form-group"><label className="form-label">Total Qty</label><input type="number" className="form-input" {...register('totalQty')} /></div>
              <div className="form-group"><label className="form-label">Supplier Name</label><input className="form-input" {...register('supplierName')} /></div>
              <div className="form-group"><label className="form-label">Department</label><input className="form-input" {...register('department')} /></div>
              <div className="form-group"><label className="form-label">Funds From</label><input className="form-input" {...register('fundsFrom')} /></div>
              <div className="form-group"><label className="form-label">Indentor Name</label><input className="form-input" {...register('indentorName')} /></div>
              <div className="form-group"><label className="form-label">PO Number</label><input className="form-input" {...register('poNumber')} /></div>
              <div className="form-group"><label className="form-label">Asset Location</label><input className="form-input" {...register('assetLocation')} /></div>
              <div className="form-group"><label className="form-label">Warranty Details</label><input className="form-input" {...register('warrantyDetails')} /></div>
            </div>
            <button type="submit" className="btn btn-primary" style={{ marginTop: 8 }} disabled={singleMutation.isPending}>
              {singleMutation.isPending ? 'Creating...' : 'Add Item'}
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
