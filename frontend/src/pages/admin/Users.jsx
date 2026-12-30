import { useMemo, useState } from "react";
import { createOrgUser, getOrgUsers, removeOrgUser, setOrgUserActive, updateOrgUser } from "../../api/services";
import { useAuth } from "../../context/auth";
import { useToast } from "../../context/toast";
import { useAsync } from "../../utils/useAsync";
import { PERMISSIONS, formatDate } from "../../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../../components/Feedback";
import { ConfirmDialog, Modal } from "../../components/Modal";
import Icon from "../../components/Icon";

const DEFAULT_PERMISSIONS = ["CREATE_QUIZ", "MANAGE_QUESTIONS", "VIEW_RESULTS"];

function UserModal({ role, person, onClose, onSaved }) {
  const toast = useToast();
  const editing = !!person;
  const isTeacher = role === "TEACHER";
  const noun = isTeacher ? "teacher" : "student";

  const [form, setForm] = useState({
    username: person?.username || "",
    fullName: person?.fullName || "",
    email: person?.email || "",
    password: "",
  });
  const [permissions, setPermissions] = useState(person ? person.permissions : DEFAULT_PERMISSIONS);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));
  const togglePermission = (value) =>
    setPermissions((list) => (list.includes(value) ? list.filter((p) => p !== value) : [...list, value]));

  async function submit(e) {
    e.preventDefault();
    if (!form.fullName.trim()) return setError("Please enter the full name.");
    if (form.email.trim() && !/^\S+@\S+\.\S+$/.test(form.email.trim())) return setError("Email is not valid.");
    if (!editing && !/^[A-Za-z0-9._-]{3,50}$/.test(form.username.trim()))
      return setError("Username must be 3 to 50 characters: letters, numbers, dot, underscore or hyphen.");
    const passwordRule = /^(?=.*[A-Za-z])(?=.*\d).{8,100}$/;
    if (!editing && !passwordRule.test(form.password)) return setError("Password must be 8 to 100 characters and contain letters and numbers.");
    if (editing && form.password && !passwordRule.test(form.password)) return setError("New password must be 8 to 100 characters and contain letters and numbers.");

    setSaving(true);
    setError("");
    try {
      if (editing) {
        await updateOrgUser(person.id, {
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          password: form.password,
          permissions: isTeacher ? permissions : null,
        });
        toast.success("Changes saved.");
      } else {
        await createOrgUser({
          username: form.username.trim(),
          password: form.password,
          fullName: form.fullName.trim(),
          email: form.email.trim(),
          role,
          permissions: isTeacher ? permissions : null,
        });
        toast.success(`${isTeacher ? "Teacher" : "Student"} added.`);
      }
      onSaved();
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  return (
    <Modal
      title={editing ? `Edit ${noun}` : `Add ${noun}`}
      onClose={saving ? () => {} : onClose}
      footer={
        <>
          <button className="btn btn-secondary" onClick={onClose} disabled={saving}>Cancel</button>
          <button className="btn btn-primary" type="submit" form="user-form" disabled={saving}>{saving && <Spinner small />} {editing ? "Save changes" : `Add ${noun}`}</button>
        </>
      }
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form id="user-form" onSubmit={submit} noValidate>
        <div className="field">
          <label htmlFor="u-name">Full name</label>
          <input id="u-name" value={form.fullName} onChange={set("fullName")} autoFocus />
        </div>
        <div className="field-row">
          <div className="field">
            <label htmlFor="u-username">Username</label>
            <input id="u-username" value={form.username} onChange={set("username")} disabled={editing} autoComplete="off" />
          </div>
          <div className="field">
            <label htmlFor="u-email">Email (optional)</label>
            <input id="u-email" type="email" value={form.email} onChange={set("email")} />
          </div>
        </div>
        <div className="field">
          <label htmlFor="u-password">{editing ? "New password (leave empty to keep the current one)" : "Password"}</label>
          <input id="u-password" type="text" autoComplete="off" value={form.password} onChange={set("password")} placeholder="Letters and numbers, 8 or more" />
          {!editing && <p className="hint">Share this password with the {noun}. They can change it from their Account page.</p>}
        </div>
        {isTeacher && (
          <fieldset className="field">
            <legend>Permissions</legend>
            <div className="checks">
              {PERMISSIONS.map((p) => (
                <label className="check" key={p.value}>
                  <input type="checkbox" checked={permissions.includes(p.value)} onChange={() => togglePermission(p.value)} />
                  <span>{p.label}<small>{p.text}</small></span>
                </label>
              ))}
            </div>
          </fieldset>
        )}
      </form>
    </Modal>
  );
}

/** Teachers or students of the organization (administrator only). */
function Users({ role }) {
  const { user } = useAuth();
  const toast = useToast();
  const isTeacher = role === "TEACHER";
  const { data, loading, error, reload } = useAsync(() => getOrgUsers(role), [role]);

  const [editing, setEditing] = useState(null); // null closed, {} new, person edit
  const [toggle, setToggle] = useState(null);
  const [removing, setRemoving] = useState(null);
  const [busy, setBusy] = useState(false);
  const [search, setSearch] = useState("");

  const visible = useMemo(() => {
    const term = search.trim().toLowerCase();
    return (data || []).filter((u) => !term || [u.fullName, u.username, u.email].some((v) => v && v.toLowerCase().includes(term)));
  }, [data, search]);

  async function confirmToggle() {
    setBusy(true);
    try {
      await setOrgUserActive(toggle.id, !toggle.active);
      toast.success(toggle.active ? "Account deactivated." : "Account activated.");
      setToggle(null);
      reload();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function confirmRemove() {
    setBusy(true);
    try {
      await removeOrgUser(removing.id);
      toast.success("Removed from your organization.");
      setRemoving(null);
      reload();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusy(false);
    }
  }

  if (loading && !data) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const noun = isTeacher ? "teacher" : "student";

  return (
    <>
      <PageHeader
        title={isTeacher ? "Teachers" : "Students"}
        subtitle={isTeacher ? "Add teachers, or accept them from Requests, and decide what each of them may do." : "Add students, or accept them from Requests, and keep their accounts up to date."}
        actions={<button className="btn btn-primary" onClick={() => setEditing({})}><Icon name="plus" size={18} /> Add {noun}</button>}
      />

      <div className="card">
        <div className="toolbar">
          <label className="search">
            <Icon name="search" size={18} />
            <input type="search" placeholder={`Search ${noun}s`} value={search} onChange={(e) => setSearch(e.target.value)} aria-label={`Search ${noun}s`} />
          </label>
        </div>

        {visible.length === 0 ? (
          <EmptyState
            icon="users"
            title={data.length === 0 ? `No ${noun}s yet` : "Nothing matches your search"}
            text={data.length === 0 ? `Add your first ${noun} to get started.` : "Try a different name."}
            action={data.length === 0 && <button className="btn btn-primary" onClick={() => setEditing({})}>Add {noun}</button>}
          />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr><th>Name</th><th>Username</th>{isTeacher && <th>Permissions</th>}<th>Status</th><th>Added</th><th className="col-actions" /></tr>
              </thead>
              <tbody>
                {visible.map((u) => (
                  <tr key={u.id}>
                    <td data-label="Name"><strong>{u.fullName || u.username}</strong>{u.email && <div className="muted">{u.email}</div>}</td>
                    <td data-label="Username">{u.username}</td>
                    {isTeacher && (
                      <td data-label="Permissions">
                        {u.permissions.length === 0 ? <span className="muted">None</span> : u.permissions.map((p) => (
                          <span key={p} className="badge badge-primary" style={{ marginRight: 4 }}>{PERMISSIONS.find((x) => x.value === p)?.label || p}</span>
                        ))}
                      </td>
                    )}
                    <td data-label="Status"><span className={`badge badge-${u.active ? "success" : "danger"}`}>{u.active ? "Active" : "Deactivated"}</span></td>
                    <td data-label="Added">{formatDate(u.createdAt)}</td>
                    <td className="col-actions">
                      <div className="row-actions">
                        <button className="icon-btn" onClick={() => setEditing(u)} aria-label={`Edit ${u.username}`} title="Edit"><Icon name="edit" size={18} /></button>
                        {u.id !== user.userId && (
                          <button className="btn btn-secondary btn-sm" onClick={() => setToggle(u)}>{u.active ? "Deactivate" : "Activate"}</button>
                        )}
                        {u.id !== user.userId && (
                          <button className="icon-btn icon-btn-danger" onClick={() => setRemoving(u)} aria-label={`Remove ${u.username}`} title="Remove from organization"><Icon name="trash" size={18} /></button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {editing && (
        <UserModal
          role={role}
          person={editing.id ? editing : null}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            reload();
          }}
        />
      )}

      {removing && (
        <ConfirmDialog
          title={`Remove ${noun}?`}
          message={`${removing.fullName || removing.username} will be taken out of your organization and its courses. Their account and the quizzes they made stay. They can send a new request later.`}
          confirmLabel="Remove"
          danger
          busy={busy}
          onConfirm={confirmRemove}
          onCancel={() => setRemoving(null)}
        />
      )}

      {toggle && (
        <ConfirmDialog
          title={toggle.active ? "Deactivate account?" : "Activate account?"}
          message={toggle.active ? `${toggle.fullName || toggle.username} will be logged out and cannot log in until you activate the account again. Their data is kept.` : `${toggle.fullName || toggle.username} will be able to log in again.`}
          confirmLabel={toggle.active ? "Deactivate" : "Activate"}
          danger={toggle.active}
          busy={busy}
          onConfirm={confirmToggle}
          onCancel={() => setToggle(null)}
        />
      )}
    </>
  );
}

export default Users;
