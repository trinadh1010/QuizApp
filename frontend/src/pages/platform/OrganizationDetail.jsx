import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import {
  activateOrganization, approveOrganization, deactivateOrganization, downloadDocument,
  getOrganization, rejectOrganization, suspendOrganization,
} from "../../api/services";
import { useToast } from "../../context/toast";
import { useAsync } from "../../utils/useAsync";
import { formatDate, statusInfo, typeLabel } from "../../utils/format";
import { ErrorState, PageHeader, PageLoader, Spinner } from "../../components/Feedback";
import { Modal } from "../../components/Modal";
import Icon from "../../components/Icon";

const DOC_LABELS = {
  ID_PROOF: "ID proof",
  AUTHORIZATION_LETTER: "Authorization letter",
  ORGANIZATION_CERTIFICATE: "Registration certificate",
  OTHER: "Other document",
};

const ACTIONS = {
  approve: { title: "Approve organization", button: "Approve", reasonLabel: "Review notes (optional)", required: false, run: approveOrganization, done: "Organization approved. Its administrator can log in now.",
    text: "This creates the organization ID and lets the administrator log in. Make sure you have checked the documents." },
  reject: { title: "Reject registration", button: "Reject", reasonLabel: "Reason (shown to the applicant)", required: true, danger: true, run: rejectOrganization, done: "Registration rejected." },
  suspend: { title: "Suspend organization", button: "Suspend", reasonLabel: "Reason", required: true, danger: true, run: suspendOrganization, done: "Organization suspended. Nobody in it can log in.",
    text: "Everyone in this organization is locked out immediately. Data is kept." },
  deactivate: { title: "Deactivate organization", button: "Deactivate", reasonLabel: "Reason", required: true, danger: true, run: deactivateOrganization, done: "Organization deactivated." },
  activate: { title: "Activate organization", button: "Activate", reasonLabel: "", required: false, run: (id) => activateOrganization(id), done: "Organization activated.",
    text: "Everyone in this organization can log in again." },
};

function ActionModal({ id, action, onClose, onDone }) {
  const toast = useToast();
  const config = ACTIONS[action];
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function submit(e) {
    e.preventDefault();
    if (config.required && !reason.trim()) return setError("Please enter a reason.");
    setBusy(true);
    setError("");
    try {
      await config.run(id, reason.trim());
      toast.success(config.done);
      onDone();
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  }

  return (
    <Modal
      title={config.title}
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <button className="btn btn-secondary" onClick={onClose} disabled={busy}>Cancel</button>
          <button className={`btn ${config.danger ? "btn-danger" : "btn-primary"}`} type="submit" form="org-action-form" disabled={busy}>
            {busy && <Spinner small />} {config.button}
          </button>
        </>
      }
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form id="org-action-form" onSubmit={submit} noValidate>
        {config.text && <p className="confirm-text">{config.text}</p>}
        {config.reasonLabel && (
          <div className="field">
            <label htmlFor="org-reason">{config.reasonLabel}</label>
            <textarea id="org-reason" rows={3} value={reason} onChange={(e) => setReason(e.target.value)} autoFocus />
          </div>
        )}
      </form>
    </Modal>
  );
}

function OrganizationDetail() {
  const { id } = useParams();
  const toast = useToast();
  const { data, loading, error, reload } = useAsync(() => getOrganization(id), [id]);
  const [action, setAction] = useState(null);
  const [downloading, setDownloading] = useState(null);

  async function openDocument(doc) {
    setDownloading(doc.id);
    try {
      // The file needs the login token, so it is fetched here and saved from memory
      const blob = await downloadDocument(id, doc.id);
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = doc.fileName || "document";
      document.body.appendChild(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 10000);
    } catch (err) {
      toast.error(err.message);
    } finally {
      setDownloading(null);
    }
  }

  if (loading && !data) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const { organization: org, admin, verification, teacherCount, studentCount, quizCount } = data;
  const info = statusInfo(org.status);

  const buttons = {
    PENDING: ["approve", "reject"],
    ACTIVE: ["suspend", "deactivate"],
    SUSPENDED: ["activate", "deactivate"],
    DEACTIVATED: ["activate"],
    REJECTED: [],
  }[org.status] || [];

  return (
    <>
      <Link to="/platform/organizations" className="back-link"><Icon name="arrowLeft" size={16} /> All organizations</Link>
      <PageHeader
        title={org.name}
        subtitle={`${typeLabel(org.type)}${org.orgCode ? ` · Organization ID ${org.orgCode}` : " · No organization ID yet (assigned on approval)"}`}
        actions={buttons.map((a) => (
          <button key={a} className={`btn ${ACTIONS[a].danger ? "btn-danger" : "btn-primary"}`} onClick={() => setAction(a)}>
            {ACTIONS[a].button}
          </button>
        ))}
      />

      {org.statusReason && (
        <div className="notice"><strong>{info.label}:</strong> {org.statusReason}</div>
      )}

      <div className="two-col">
        <section className="card">
          <div className="card-head"><h2>Organization</h2><span className={`badge badge-${info.tone}`}>{info.label}</span></div>
          <dl className="detail-grid">
            <div><dt>Official email</dt><dd>{org.officialEmail}</dd></div>
            <div><dt>Contact number</dt><dd>{org.contactNumber}</dd></div>
            <div><dt>Address</dt><dd>{org.address}</dd></div>
            <div><dt>Registered</dt><dd>{formatDate(org.createdAt)}</dd></div>
            <div><dt>Teachers</dt><dd>{teacherCount}</dd></div>
            <div><dt>Students</dt><dd>{studentCount}</dd></div>
            <div><dt>Quizzes</dt><dd>{quizCount}</dd></div>
          </dl>
        </section>

        <section className="card">
          <div className="card-head"><h2>Applicant</h2></div>
          <dl className="detail-grid">
            <div><dt>Full name</dt><dd>{verification?.applicantFullName || admin?.fullName || "-"}</dd></div>
            <div><dt>Designation</dt><dd>{verification?.applicantDesignation || "-"}</dd></div>
            <div><dt>Username</dt><dd>{admin?.username || "-"}</dd></div>
            <div><dt>Account</dt><dd>{admin ? (admin.active ? "Active" : "Not active") : "-"}</dd></div>
          </dl>
        </section>
      </div>

      <section className="card" style={{ marginTop: 20 }}>
        <div className="card-head"><h2>Verification</h2></div>
        {verification ? (
          <>
            <p className="hint">
              Verification method: {verification.verificationProvider || "manual review"}.
              {" "}Uploaded documents are not checked automatically. Compare them with the organization's official records before approving.
              {verification.providerResult ? ` Provider note: ${verification.providerResult}` : ""}
            </p>
            {verification.reviewedBy && (
              <p className="hint">Reviewed by {verification.reviewedBy} on {formatDate(verification.reviewedAt)}{verification.reviewNotes ? `: ${verification.reviewNotes}` : ""}</p>
            )}
            {(verification.documents || []).length === 0 ? (
              <p className="muted">No documents were uploaded.</p>
            ) : (
              verification.documents.map((doc) => (
                <div className="doc-row" key={doc.id}>
                  <div>
                    <strong>{DOC_LABELS[doc.documentType] || doc.documentType}</strong>
                    <span className="muted">{doc.fileName} · {Math.max(1, Math.round((doc.sizeBytes || 0) / 1024))} KB</span>
                  </div>
                  <button className="btn btn-secondary btn-sm" onClick={() => openDocument(doc)} disabled={downloading === doc.id}>
                    {downloading === doc.id ? <Spinner small /> : <Icon name="download" size={16} />} Download
                  </button>
                </div>
              ))
            )}
          </>
        ) : (
          <p className="muted">This organization has no verification record (it was created before approvals existed).</p>
        )}
      </section>

      {action && (
        <ActionModal
          id={org.id}
          action={action}
          onClose={() => setAction(null)}
          onDone={() => {
            setAction(null);
            reload();
          }}
        />
      )}
    </>
  );
}

export default OrganizationDetail;
