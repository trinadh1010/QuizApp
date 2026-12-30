import { useState } from "react";
import { createGroup, getGroups, regenerateGroupCode, updateGroup } from "../../api/services";
import { useAuth } from "../../context/auth";
import { useToast } from "../../context/toast";
import { useAsync } from "../../utils/useAsync";
import { formatDate } from "../../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../../components/Feedback";
import { ConfirmDialog, Modal } from "../../components/Modal";
import Icon from "../../components/Icon";

function GroupModal({ group, onClose, onSaved }) {
  const toast = useToast();
  const [name, setName] = useState(group?.name || "");
  const [autoApprove, setAutoApprove] = useState(group ? group.autoApprove : true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  async function submit(e) {
    e.preventDefault();
    if (!name.trim()) return setError("Please enter a name.");
    setSaving(true);
    try {
      if (group) await updateGroup(group.id, { name: name.trim(), autoApprove });
      else await createGroup({ name: name.trim(), autoApprove });
      toast.success(group ? "Group updated." : "Group created.");
      onSaved();
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  return (
    <Modal
      title={group ? "Group settings" : "New group"}
      onClose={saving ? () => {} : onClose}
      footer={<>
        <button className="btn btn-secondary" onClick={onClose} disabled={saving}>Cancel</button>
        <button className="btn btn-primary" type="submit" form="group-form" disabled={saving}>{saving && <Spinner small />} Save</button>
      </>}
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form id="group-form" onSubmit={submit} noValidate>
        <div className="field"><label htmlFor="g-name">Group name</label><input id="g-name" value={name} onChange={(e) => setName(e.target.value)} maxLength={150} autoFocus /></div>
        <label className="check">
          <input type="checkbox" checked={autoApprove} onChange={(e) => setAutoApprove(e.target.checked)} />
          <span>Students join at once with the code<small>Turn this off to approve every student yourself on the Requests page.</small></span>
        </label>
      </form>
    </Modal>
  );
}

/** A private tutor's learning groups and their invite codes. */
function Groups() {
  const { user, switchWorkspace } = useAuth();
  const toast = useToast();
  const { data, loading, error, reload } = useAsync(getGroups);
  const [editing, setEditing] = useState(null);
  const [renew, setRenew] = useState(null);
  const [busy, setBusy] = useState(false);

  async function copy(code) {
    try {
      await navigator.clipboard.writeText(code);
      toast.success("Code copied.");
    } catch {
      toast.error("Could not copy. Select the code and copy it by hand.");
    }
  }

  async function confirmRenew() {
    setBusy(true);
    try {
      await regenerateGroupCode(renew.id);
      toast.success("New code created. The old one no longer works.");
      setRenew(null);
      reload();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusy(false);
    }
  }

  if (loading && !data) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  return (
    <>
      <PageHeader
        title="My groups"
        subtitle="Private learning groups. They are not listed anywhere: students need the code to join."
        actions={<button className="btn btn-primary" onClick={() => setEditing({})}><Icon name="plus" size={18} /> New group</button>}
      />
      {data.length === 0 ? (
        <div className="card"><EmptyState icon="layers" title="No groups" text="Create your first group." /></div>
      ) : (
        <div className="quiz-grid">
          {data.map((g) => (
            <article key={g.id} className="card group-card">
              <h3>{g.name}</h3>
              <p className="muted">{g.studentCount} student{g.studentCount === 1 ? "" : "s"} · created {formatDate(g.createdAt)}</p>
              <p className="group-code"><span className="muted">Invite code</span><br /><code>{g.code}</code></p>
              <p><span className={`badge badge-${g.autoApprove ? "success" : "warning"}`}>{g.autoApprove ? "Students join at once" : "You approve each student"}</span></p>
              <div className="row-actions">
                <button className="btn btn-secondary btn-sm" onClick={() => copy(g.code)}>Copy code</button>
                <button className="btn btn-secondary btn-sm" onClick={() => setRenew(g)}>New code</button>
                <button className="btn btn-secondary btn-sm" onClick={() => setEditing(g)}>Settings</button>
                {g.id !== user.organizationId && (
                  <button className="btn btn-primary btn-sm" onClick={() => switchWorkspace(g.id).catch((err) => toast.error(err.message))}>Open</button>
                )}
              </div>
            </article>
          ))}
        </div>
      )}
      {editing && <GroupModal group={editing.id ? editing : null} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); reload(); }} />}
      {renew && (
        <ConfirmDialog
          title="Create a new code?"
          message={`The old code of "${renew.name}" stops working at once. Students who are already in the group stay.`}
          confirmLabel="Create new code"
          busy={busy}
          onConfirm={confirmRenew}
          onCancel={() => setRenew(null)}
        />
      )}
    </>
  );
}

export default Groups;
