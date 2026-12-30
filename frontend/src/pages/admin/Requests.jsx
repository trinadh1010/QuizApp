import { useState } from "react";
import { acceptRequest, downloadApplicantDocument, getApplicantProfile, getOwnerRequests, rejectRequest } from "../../api/services";
import { useToast } from "../../context/toast";
import { useAsync } from "../../utils/useAsync";
import { docTypeLabel, formatDate, requestStatusInfo, saveBlob } from "../../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../../components/Feedback";
import { Modal } from "../../components/Modal";
import Icon from "../../components/Icon";

const STATUS_TABS = [
  { value: "PENDING", label: "Waiting" },
  { value: "ACCEPTED", label: "Accepted" },
  { value: "REJECTED", label: "Declined" },
  { value: "", label: "All" },
];

function TeacherDetails({ userId }) {
  const toast = useToast();
  const { data, loading, error } = useAsync(() => getApplicantProfile(userId), [userId]);

  async function download(doc) {
    try {
      saveBlob(await downloadApplicantDocument(userId, doc.id), doc.fileName);
    } catch (err) {
      toast.error(err.message);
    }
  }

  if (loading) return <PageLoader />;
  if (error) return <p className="muted">{error}</p>;
  return (
    <div className="detail-grid">
      <div><span className="muted">Qualification</span><br />{data.qualification || "-"}</div>
      <div><span className="muted">Experience</span><br />{data.experienceYears ?? "-"}{data.experienceYears != null ? " years" : ""}</div>
      <div><span className="muted">Subjects</span><br />{data.subjects || "-"}</div>
      <div><span className="muted">Phone</span><br />{data.phone || "-"}</div>
      <div className="cell-wide"><span className="muted">About</span><br />{data.bio || "-"}</div>
      <div className="cell-wide">
        <span className="muted">Certificates and documents</span>
        {data.documents.length === 0 ? <p>None uploaded.</p> : (
          <ul className="doc-list">
            {data.documents.map((d) => (
              <li key={d.id} className="doc-row">
                <span><strong>{d.title || d.fileName}</strong> <small className="muted">{docTypeLabel(d.type)}</small></span>
                <button className="btn btn-secondary btn-sm" onClick={() => download(d)}><Icon name="download" size={16} /> Open</button>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}

function ReviewModal({ request, onClose, onDone }) {
  const toast = useToast();
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState("");
  const pending = request.status === "PENDING";

  async function decide(kind) {
    setBusy(kind);
    try {
      if (kind === "accept") await acceptRequest(request.id);
      else await rejectRequest(request.id, reason);
      toast.success(kind === "accept" ? "Accepted. They are now a member." : "Request declined.");
      onDone();
    } catch (err) {
      toast.error(err.message);
      setBusy("");
    }
  }

  return (
    <Modal
      title={`${request.fullName || request.username}`}
      wide
      onClose={busy ? () => {} : onClose}
      footer={pending ? (
        <>
          <button className="btn btn-danger" onClick={() => decide("reject")} disabled={!!busy}>{busy === "reject" && <Spinner small />} Decline</button>
          <button className="btn btn-primary" onClick={() => decide("accept")} disabled={!!busy}>{busy === "accept" && <Spinner small />} Accept</button>
        </>
      ) : <button className="btn btn-secondary" onClick={onClose}>Close</button>}
    >
      <p className="muted">{request.role === "TEACHER" ? "Teacher" : "Student"} · {request.email || request.username} · sent {formatDate(request.createdAt)}</p>
      {request.jobTitle && <p><span className="badge badge-primary">Applied for: {request.jobTitle}</span></p>}
      {request.message && <blockquote className="request-message">{request.message}</blockquote>}
      {request.role === "TEACHER" && <TeacherDetails userId={request.userId} />}
      {!pending && request.decisionReason && <p><strong>Reason given:</strong> {request.decisionReason}</p>}
      {pending && (
        <div className="field">
          <label htmlFor="decline-reason">Reason if you decline (optional, the applicant sees it)</label>
          <textarea id="decline-reason" rows={2} maxLength={900} value={reason} onChange={(e) => setReason(e.target.value)} />
        </div>
      )}
    </Modal>
  );
}

/** The owner's inbox: join requests and job applications. */
function Requests() {
  const [status, setStatus] = useState("PENDING");
  const [role, setRole] = useState("");
  const { data, loading, error, reload } = useAsync(() => getOwnerRequests(status, role), [status, role]);
  const [reviewing, setReviewing] = useState(null);

  return (
    <>
      <PageHeader title="Requests" subtitle="Teachers and students who asked to join, and applications for your job postings." />
      <div className="filter-tabs" role="tablist" aria-label="Filter by status">
        {STATUS_TABS.map((t) => (
          <button key={t.label} role="tab" aria-selected={status === t.value} className={`filter-tab${status === t.value ? " active" : ""}`} onClick={() => setStatus(t.value)}>{t.label}</button>
        ))}
      </div>
      <div className="card">
        <div className="toolbar">
          <label>Show{" "}
            <select value={role} onChange={(e) => setRole(e.target.value)} aria-label="Filter by role">
              <option value="">Teachers and students</option>
              <option value="TEACHER">Teachers only</option>
              <option value="STUDENT">Students only</option>
            </select>
          </label>
        </div>
        {loading && !data ? <PageLoader /> : error ? <ErrorState message={error} onRetry={reload} /> : data.length === 0 ? (
          <EmptyState icon="clock" title="Nothing here" text="New requests appear here and in your notifications." />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead><tr><th>Person</th><th>Type</th><th>For</th><th>Status</th><th>Sent</th><th className="col-actions" /></tr></thead>
              <tbody>
                {data.map((r) => {
                  const info = requestStatusInfo(r.status);
                  return (
                    <tr key={r.id}>
                      <td data-label="Person"><strong>{r.fullName || r.username}</strong><div className="muted">{r.email || r.username}</div></td>
                      <td data-label="Type">{r.role === "TEACHER" ? "Teacher" : "Student"}</td>
                      <td data-label="For">{r.jobTitle ? `Job: ${r.jobTitle}` : "Membership"}</td>
                      <td data-label="Status"><span className={`badge badge-${info.tone}`}>{info.label}</span></td>
                      <td data-label="Sent">{formatDate(r.createdAt)}</td>
                      <td className="col-actions"><button className="btn btn-secondary btn-sm" onClick={() => setReviewing(r)}>{r.status === "PENDING" ? "Review" : "Open"}</button></td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
      {reviewing && <ReviewModal request={reviewing} onClose={() => setReviewing(null)} onDone={() => { setReviewing(null); reload(); }} />}
    </>
  );
}

export default Requests;
