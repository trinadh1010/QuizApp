import { useMemo, useState } from "react";
import { useAsync } from "../utils/useAsync";
import { formatDate } from "../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader } from "./Feedback";
import Icon from "./Icon";

function label(action) {
  return action.toLowerCase().replace(/_/g, " ");
}

/** Audit log table. `loader` fetches the entries (platform-wide or one organization). */
function ActivityLog({ title, subtitle, loader }) {
  const { data, loading, error, reload } = useAsync(loader);
  const [search, setSearch] = useState("");

  const visible = useMemo(() => {
    const term = search.trim().toLowerCase();
    return (data || []).filter(
      (e) =>
        !term ||
        [e.actorUsername, e.action, e.details, e.targetType].some((v) => v && String(v).toLowerCase().includes(term))
    );
  }, [data, search]);

  if (loading) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  return (
    <>
      <PageHeader title={title} subtitle={subtitle} />
      <div className="card">
        <div className="toolbar">
          <label className="search">
            <Icon name="search" size={18} />
            <input type="search" placeholder="Search activity" value={search} onChange={(e) => setSearch(e.target.value)} aria-label="Search activity" />
          </label>
        </div>
        {visible.length === 0 ? (
          <EmptyState icon="history" title="No activity found" text="Important actions such as logins, approvals and changes appear here." />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr><th>When</th><th>Who</th><th>Action</th><th>Details</th></tr>
              </thead>
              <tbody>
                {visible.map((e) => (
                  <tr key={e.id}>
                    <td data-label="When">{formatDate(e.createdAt)}</td>
                    <td data-label="Who">{e.actorUsername}{e.actorRole ? <span className="muted"> · {e.actorRole.toLowerCase().replace("_", " ")}</span> : null}</td>
                    <td data-label="Action"><span className="badge badge-primary">{label(e.action)}</span></td>
                    <td data-label="Details" className="cell-wide">{e.details || "-"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </>
  );
}

export default ActivityLog;
