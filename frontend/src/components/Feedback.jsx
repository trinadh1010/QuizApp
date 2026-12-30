import Icon from "./Icon";

export function Spinner({ small = false }) {
  return <span className={`spinner${small ? " spinner-sm" : ""}`} role="status" aria-label="Loading" />;
}

export function PageLoader({ label = "Loading..." }) {
  return (
    <div className="page-loader">
      <Spinner />
      <span>{label}</span>
    </div>
  );
}

export function EmptyState({ icon = "layers", title, text, action }) {
  return (
    <div className="empty-state">
      <div className="empty-icon">
        <Icon name={icon} size={28} />
      </div>
      <h3>{title}</h3>
      {text && <p>{text}</p>}
      {action}
    </div>
  );
}

export function ErrorState({ message, onRetry }) {
  return (
    <div className="empty-state">
      <div className="empty-icon empty-icon-danger">
        <Icon name="alert" size={28} />
      </div>
      <h3>Could not load this page</h3>
      <p>{message}</p>
      {onRetry && (
        <button className="btn btn-secondary" onClick={onRetry}>
          <Icon name="refresh" size={16} /> Try again
        </button>
      )}
    </div>
  );
}

export function PageHeader({ title, subtitle, actions }) {
  return (
    <div className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle && <p>{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </div>
  );
}

export function StatCard({ icon, label, value, tone = "primary" }) {
  return (
    <div className="stat-card">
      <div className={`stat-icon tone-${tone}`}>
        <Icon name={icon} size={20} />
      </div>
      <div>
        <div className="stat-value">{value}</div>
        <div className="stat-label">{label}</div>
      </div>
    </div>
  );
}
