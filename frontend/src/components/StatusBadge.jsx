const STATUS_STYLES = {
  NOT_VERIFIED: { bg: 'rgba(255,255,255,0.06)', color: 'var(--text-secondary)', label: 'Not Verified' },
  AVAILABLE: { bg: 'var(--secondary-glow)', color: 'var(--secondary)', label: 'Available' },
  COULDNT_LOCATE: { bg: 'var(--danger-glow)', color: 'var(--danger)', label: "Couldn't Locate" },
  OBSOLETE_UNSERVICEABLE: { bg: 'var(--accent-glow)', color: 'var(--accent)', label: 'Obsolete' },
  RELOCATED: { bg: 'rgba(133,183,235,0.15)', color: 'var(--info)', label: 'Relocated' },
  DRAFT: { bg: 'rgba(255,255,255,0.06)', color: 'var(--text-secondary)', label: 'Draft' },
  IN_PROGRESS: { bg: 'var(--primary-glow)', color: 'var(--primary-light)', label: 'In Progress' },
  PENDING_HOD: { bg: 'var(--accent-glow)', color: 'var(--accent)', label: 'Pending HOD' },
  PENDING_ADMIN: { bg: 'var(--primary-glow)', color: 'var(--primary-light)', label: 'Pending Admin' },
  COMPLETE: { bg: 'var(--secondary-glow)', color: 'var(--secondary)', label: 'Complete' },
  OPEN: { bg: 'var(--danger-glow)', color: 'var(--danger)', label: 'Open' },
  RESOLVED: { bg: 'var(--secondary-glow)', color: 'var(--secondary)', label: 'Resolved' },
  REJECTED: { bg: 'var(--accent-glow)', color: 'var(--accent)', label: 'Rejected' },
};

export default function StatusBadge({ status }) {
  const style = STATUS_STYLES[status] || { bg: 'rgba(255,255,255,0.06)', color: 'var(--text-muted)', label: status };
  return (
    <span style={{
      display: 'inline-block', padding: '4px 12px', borderRadius: 20, fontSize: 11,
      fontWeight: 600, textTransform: 'uppercase', letterSpacing: 0.5,
      background: style.bg, color: style.color, whiteSpace: 'nowrap',
    }}>
      {style.label}
    </span>
  );
}
