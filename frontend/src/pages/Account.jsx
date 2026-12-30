import { useState } from "react";
import { changePassword } from "../api/services";
import { useAuth } from "../context/auth";
import { useToast } from "../context/toast";
import { displayName, roleLabel } from "../utils/format";
import { PageHeader, Spinner } from "../components/Feedback";
import Icon from "../components/Icon";

function Account() {
  const { user } = useAuth();
  const toast = useToast();
  const [form, setForm] = useState({ current: "", next: "", confirm: "" });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  async function submit(e) {
    e.preventDefault();
    if (!form.current) return setError("Please enter your current password.");
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,100}$/.test(form.next)) return setError("New password must be 8 to 100 characters and contain letters and numbers.");
    if (form.next !== form.confirm) return setError("New passwords do not match.");
    setSaving(true);
    setError("");
    try {
      await changePassword(form.current, form.next);
      toast.success("Password changed.");
      setForm({ current: "", next: "", confirm: "" });
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <>
      <PageHeader title="Account" subtitle="Your details and password." />
      <div className="two-col">
        <section className="card">
          <div className="card-head"><h2>Profile</h2></div>
          <dl className="detail-grid">
            <div><dt>Name</dt><dd>{displayName(user)}</dd></div>
            <div><dt>Username</dt><dd>{user.username}</dd></div>
            <div><dt>Role</dt><dd>{roleLabel(user.role)}</dd></div>
            {user.organizationName && <div><dt>Organization</dt><dd>{user.organizationName}</dd></div>}
            {user.organizationCode && <div><dt>Organization ID</dt><dd>{user.organizationCode}</dd></div>}
          </dl>
        </section>

        <section className="card">
          <div className="card-head"><h2>Change password</h2></div>
          {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
          <form onSubmit={submit} noValidate>
            <div className="field">
              <label htmlFor="pw-current">Current password</label>
              <input id="pw-current" type="password" autoComplete="current-password" value={form.current} onChange={set("current")} />
            </div>
            <div className="field">
              <label htmlFor="pw-new">New password</label>
              <input id="pw-new" type="password" autoComplete="new-password" value={form.next} onChange={set("next")} />
            </div>
            <div className="field">
              <label htmlFor="pw-confirm">Confirm new password</label>
              <input id="pw-confirm" type="password" autoComplete="new-password" value={form.confirm} onChange={set("confirm")} />
            </div>
            <button className="btn btn-primary" type="submit" disabled={saving}>{saving && <Spinner small />} Change password</button>
          </form>
        </section>
      </div>
    </>
  );
}

export default Account;
