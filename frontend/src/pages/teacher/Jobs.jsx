import { useState } from "react";
import { Link } from "react-router-dom";
import { getJobs, sendJoinRequest } from "../../api/services";
import { useToast } from "../../context/toast";
import { useAsync } from "../../utils/useAsync";
import { typeLabel } from "../../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../../components/Feedback";
import { Modal } from "../../components/Modal";
import Icon from "../../components/Icon";

/** Teaching positions published by organizations that are recruiting. */
function Jobs() {
  const toast = useToast();
  const [search, setSearch] = useState("");
  const [term, setTerm] = useState("");
  const { data, loading, error, reload } = useAsync(() => getJobs(term), [term]);
  const [applying, setApplying] = useState(null);
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  async function apply() {
    setBusy(true);
    try {
      await sendJoinRequest({ jobPostingId: applying.id, message });
      toast.success("Application sent. The organization has been notified.");
      setApplying(null);
      setMessage("");
      reload();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <PageHeader title="Find a teaching job" subtitle="Organizations that are hiring. Your profile and certificates are shared when you apply." />
      <div className="card">
        <form className="toolbar" onSubmit={(e) => { e.preventDefault(); setTerm(search.trim()); }}>
          <label className="search">
            <Icon name="search" size={18} />
            <input type="search" placeholder="Search by subject, title or organization" value={search} onChange={(e) => setSearch(e.target.value)} aria-label="Search jobs" />
          </label>
          <button className="btn btn-secondary" type="submit">Search</button>
        </form>

        {loading && !data ? <PageLoader /> : error ? <ErrorState message={error} onRetry={reload} /> : data.length === 0 ? (
          <EmptyState icon="search" title="No open positions" text="Check again later, or join an organization directly with its ID from My requests." action={<Link to="/my-requests" className="btn btn-secondary">My requests</Link>} />
        ) : (
          <ul className="job-list">
            {data.map((j) => (
              <li key={j.id} className="job-card">
                <div>
                  <h3>{j.title}</h3>
                  <p className="muted">{j.organizationName} · {typeLabel(j.organizationType)}{j.address ? ` · ${j.address}` : ""}</p>
                  <p>{j.subject && <span className="badge badge-primary">{j.subject}</span>}{" "}
                    {j.openings ? <span className="badge badge-success">{j.openings} opening{j.openings > 1 ? "s" : ""}</span> : null}{" "}
                    {j.deadline && <span className="badge badge-warning">Apply by {j.deadline}</span>}</p>
                  {j.description && <p className="job-text">{j.description}</p>}
                </div>
                <div>
                  {j.applied ? <span className="badge badge-warning">Application sent</span> : <button className="btn btn-primary" onClick={() => setApplying(j)}>Apply</button>}
                </div>
              </li>
            ))}
          </ul>
        )}
      </div>

      {applying && (
        <Modal
          title={`Apply: ${applying.title}`}
          onClose={busy ? () => {} : () => setApplying(null)}
          footer={<>
            <button className="btn btn-secondary" onClick={() => setApplying(null)} disabled={busy}>Cancel</button>
            <button className="btn btn-primary" onClick={apply} disabled={busy}>{busy && <Spinner small />} Send application</button>
          </>}
        >
          <p className="confirm-text">{applying.organizationName} will see your profile and certificates. You need at least one uploaded document on <Link to="/teacher/profile">your profile</Link>.</p>
          <div className="field">
            <label htmlFor="apply-msg">Message (optional)</label>
            <textarea id="apply-msg" rows={4} maxLength={600} value={message} onChange={(e) => setMessage(e.target.value)} />
          </div>
        </Modal>
      )}
    </>
  );
}

export default Jobs;
