import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { getOrganizations } from "../../api/services";
import { useAsync } from "../../utils/useAsync";
import { formatDate, statusInfo, typeLabel } from "../../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader } from "../../components/Feedback";
import Icon from "../../components/Icon";

const FILTERS = [
  { value: "", label: "All" },
  { value: "PENDING", label: "Pending" },
  { value: "ACTIVE", label: "Active" },
  { value: "SUSPENDED", label: "Suspended" },
  { value: "DEACTIVATED", label: "Deactivated" },
  { value: "REJECTED", label: "Rejected" },
];

function Organizations() {
  const [status, setStatus] = useState("");
  const [search, setSearch] = useState("");
  const [kind, setKind] = useState("INSTITUTION");
  const { data, loading, error, reload } = useAsync(() => getOrganizations(status, kind), [status, kind]);

  const visible = useMemo(() => {
    const term = search.trim().toLowerCase();
    return (data || []).filter(
      (o) => !term || [o.name, o.orgCode, o.adminName, o.officialEmail].some((v) => v && v.toLowerCase().includes(term))
    );
  }, [data, search]);

  return (
    <>
      <PageHeader title="Organizations" subtitle="Review registration requests and manage every organization on the platform." />

      <div className="filter-tabs" role="tablist" aria-label="Filter by status">
        {FILTERS.map((f) => (
          <button key={f.value} role="tab" aria-selected={status === f.value} className={`filter-tab${status === f.value ? " active" : ""}`} onClick={() => setStatus(f.value)}>
            {f.label}
          </button>
        ))}
      </div>

      <div className="card">
        <div className="toolbar">
          <label className="search">
            <Icon name="search" size={18} />
            <input type="search" placeholder="Search by name, code, administrator or email" value={search} onChange={(e) => setSearch(e.target.value)} aria-label="Search organizations" />
          </label>
          <select value={kind} onChange={(e) => setKind(e.target.value)} aria-label="Institutions or private groups">
            <option value="INSTITUTION">Institutions</option>
            <option value="GROUP">Private groups</option>
            <option value="">Both</option>
          </select>
        </div>

        {loading && !data ? (
          <PageLoader />
        ) : error ? (
          <ErrorState message={error} onRetry={reload} />
        ) : visible.length === 0 ? (
          <EmptyState icon="building" title="No organizations found" text="Registration requests will appear here as soon as an organization registers." />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr><th>Organization</th><th>Type</th><th>Administrator</th><th>Status</th><th>Registered</th><th className="col-actions" /></tr>
              </thead>
              <tbody>
                {visible.map((o) => {
                  const info = statusInfo(o.status);
                  return (
                    <tr key={o.id}>
                      <td data-label="Organization"><strong>{o.name}</strong>{o.kind === "GROUP" && <span className="badge badge-primary" style={{ marginLeft: 6 }}>Group</span>}{o.orgCode && <span className="muted"> · {o.orgCode}</span>}</td>
                      <td data-label="Type">{typeLabel(o.type)}</td>
                      <td data-label="Administrator">{o.adminName || "-"}</td>
                      <td data-label="Status"><span className={`badge badge-${info.tone}`}>{info.label}</span></td>
                      <td data-label="Registered">{formatDate(o.createdAt)}</td>
                      <td className="col-actions"><Link className="btn btn-secondary btn-sm" to={`/platform/organizations/${o.id}`}>{o.status === "PENDING" ? "Review" : "Open"}</Link></td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </>
  );
}

export default Organizations;
