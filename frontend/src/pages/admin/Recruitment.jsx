import { useState } from "react";
import { closePosting, createPosting, getPostings, getRecruitment, reopenPosting, setRecruitment, updatePosting } from "../../api/services";
import { useToast } from "../../context/toast";
import { useAsync } from "../../utils/useAsync";
import { formatDate } from "../../utils/format";
import { Link } from "react-router-dom";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../../components/Feedback";
import { Modal } from "../../components/Modal";
import Icon from "../../components/Icon";

function PostingModal({ posting, onClose, onSaved }) {
  const toast = useToast();
  const [form, setForm] = useState({
    title: posting?.title || "",
    subject: posting?.subject || "",
    description: posting?.description || "",
    openings: posting?.openings || 1,
    deadline: posting?.deadline || "",
  });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  async function submit(e) {
    e.preventDefault();
    if (!form.title.trim()) return setError("Please enter a title.");
    setSaving(true);
    setError("");
    const body = { ...form, openings: Number(form.openings) || 1, deadline: form.deadline || null };
    try {
      if (posting) await updatePosting(posting.id, body);
      else await createPosting(body);
      toast.success(posting ? "Posting updated." : "Posting published.");
      onSaved();
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  return (
    <Modal
      title={posting ? "Edit position" : "New teaching position"}
      onClose={saving ? () => {} : onClose}
      footer={<>
        <button className="btn btn-secondary" onClick={onClose} disabled={saving}>Cancel</button>
        <button className="btn btn-primary" type="submit" form="posting-form" disabled={saving}>{saving && <Spinner small />} {posting ? "Save" : "Publish"}</button>
      </>}
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form id="posting-form" onSubmit={submit} noValidate>
        <div className="field"><label htmlFor="jp-title">Title</label><input id="jp-title" value={form.title} onChange={set("title")} placeholder="e.g. Mathematics lecturer" maxLength={150} autoFocus /></div>
        <div className="field-row">
          <div className="field"><label htmlFor="jp-subject">Subject</label><input id="jp-subject" value={form.subject} onChange={set("subject")} maxLength={100} /></div>
          <div className="field"><label htmlFor="jp-openings">Openings</label><input id="jp-openings" type="number" min="1" max="1000" value={form.openings} onChange={set("openings")} /></div>
        </div>
        <div className="field"><label htmlFor="jp-deadline">Apply by (optional)</label><input id="jp-deadline" type="date" value={form.deadline} onChange={set("deadline")} /></div>
        <div className="field"><label htmlFor="jp-desc">Description</label><textarea id="jp-desc" rows={4} maxLength={2000} value={form.description} onChange={set("description")} placeholder="Qualifications you expect, timings, salary range..." /></div>
      </form>
    </Modal>
  );
}

function CloseModal({ posting, onClose, onDone }) {
  const toast = useToast();
  const [rejectRemaining, setRejectRemaining] = useState(true);
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);

  async function confirm() {
    setBusy(true);
    try {
      await closePosting(posting.id, rejectRemaining, reason);
      toast.success(rejectRemaining ? "Position closed. Remaining applicants were informed." : "Position closed.");
      onDone();
    } catch (err) {
      toast.error(err.message);
      setBusy(false);
    }
  }

  return (
    <Modal
      title={`Close "${posting.title}"`}
      onClose={busy ? () => {} : onClose}
      footer={<>
        <button className="btn btn-secondary" onClick={onClose} disabled={busy}>Cancel</button>
        <button className="btn btn-primary" onClick={confirm} disabled={busy}>{busy && <Spinner small />} Close position</button>
      </>}
    >
      <p className="confirm-text">The position will no longer be shown to teachers. {posting.pendingApplications} application(s) are still waiting.</p>
      <p className="hint form-note">Tip: accept the teachers you want from the Requests page first, then close the position and decline everyone else in one step.</p>
      <label className="check">
        <input type="checkbox" checked={rejectRemaining} onChange={(e) => setRejectRemaining(e.target.checked)} />
        <span>Decline all applications that are still waiting</span>
      </label>
      {rejectRemaining && (
        <div className="field">
          <label htmlFor="close-reason">Message to the declined applicants (optional)</label>
          <input id="close-reason" value={reason} onChange={(e) => setReason(e.target.value)} placeholder="The position has been filled." maxLength={900} />
        </div>
      )}
    </Modal>
  );
}

/** Teacher recruitment: switch it on or off and publish positions. */
function Recruitment() {
  const toast = useToast();
  const { data, loading, error, reload } = useAsync(async () => {
    const [status, postings] = await Promise.all([getRecruitment(), getPostings()]);
    return { status, postings };
  });
  const [editing, setEditing] = useState(null);
  const [closing, setClosing] = useState(null);
  const [busy, setBusy] = useState(false);

  async function toggle(enabled) {
    setBusy(true);
    try {
      await setRecruitment(enabled);
      toast.success(enabled ? "Recruitment is on. Teachers can see your open positions." : "Recruitment is off. Your positions are hidden from teachers.");
      reload();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function reopen(p) {
    try {
      await reopenPosting(p.id);
      reload();
    } catch (err) {
      toast.error(err.message);
    }
  }

  if (loading && !data) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;
  const { status, postings } = data;

  return (
    <>
      <PageHeader title="Recruitment" subtitle="Publish teaching positions and review applications." actions={status.enabled && <button className="btn btn-primary" onClick={() => setEditing({})}><Icon name="plus" size={18} /> New position</button>} />

      <section className="card recruit-switch">
        <div>
          <h2>{status.enabled ? "Recruitment is ON" : "Recruitment is OFF"}</h2>
          <p className="muted">{status.enabled ? "Teachers looking for work can see your organization and your open positions." : "Your organization is not shown to teachers. Turn it on when you are hiring."}</p>
        </div>
        <button className={`btn ${status.enabled ? "btn-secondary" : "btn-primary"}`} onClick={() => toggle(!status.enabled)} disabled={busy}>{busy && <Spinner small />} {status.enabled ? "Turn off" : "Turn on"}</button>
      </section>

      <section className="card">
        <div className="card-head"><h2>Positions</h2><Link to="/admin/requests" className="link">Review applications</Link></div>
        {postings.length === 0 ? (
          <EmptyState icon="zap" title="No positions yet" text={status.enabled ? "Publish your first position." : "Turn recruitment on, then publish a position."} />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead><tr><th>Position</th><th>Openings</th><th>Applications</th><th>Status</th><th>Posted</th><th className="col-actions" /></tr></thead>
              <tbody>
                {postings.map((p) => (
                  <tr key={p.id}>
                    <td data-label="Position"><strong>{p.title}</strong>{p.subject && <div className="muted">{p.subject}</div>}</td>
                    <td data-label="Openings">{p.openings ?? "-"}</td>
                    <td data-label="Applications">{p.pendingApplications} waiting / {p.totalApplications} total</td>
                    <td data-label="Status"><span className={`badge badge-${p.status === "OPEN" ? "success" : "primary"}`}>{p.status === "OPEN" ? "Open" : "Closed"}</span></td>
                    <td data-label="Posted">{formatDate(p.createdAt)}</td>
                    <td className="col-actions">
                      <div className="row-actions">
                        <button className="icon-btn" onClick={() => setEditing(p)} aria-label={`Edit ${p.title}`} title="Edit"><Icon name="edit" size={18} /></button>
                        {p.status === "OPEN"
                          ? <button className="btn btn-secondary btn-sm" onClick={() => setClosing(p)}>Close</button>
                          : <button className="btn btn-secondary btn-sm" onClick={() => reopen(p)}>Reopen</button>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {editing && <PostingModal posting={editing.id ? editing : null} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); reload(); }} />}
      {closing && <CloseModal posting={closing} onClose={() => setClosing(null)} onDone={() => { setClosing(null); reload(); }} />}
    </>
  );
}

export default Recruitment;
