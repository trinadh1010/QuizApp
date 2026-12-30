import { useState } from "react";
import { Link } from "react-router-dom";
import { getOrgAdmins, resetOrgAdminPassword, setOrgAdminActive } from "../../api/services";
import { useToast } from "../../context/toast";
import { useAsync } from "../../utils/useAsync";
import { statusInfo } from "../../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../../components/Feedback";
import { ConfirmDialog, Modal } from "../../components/Modal";
import Icon from "../../components/Icon";

function ResetModal({ admin, onClose }) {
  const toast = useToast();
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function submit(e) {
    e.preventDefault();
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,100}$/.test(password)) {
      return setError("Password must be 8 to 100 characters and contain letters and numbers.");
    }
    setBusy(true);
    setError("");
    try {
      await resetOrgAdminPassword(admin.id, password);
      toast.success("Password reset. Share it with the administrator through a safe channel.");
      onClose();
    } catch (err) {
      setError(err.message);
      setBusy(false);
    }
  }

  return (
    <Modal
      title={`Reset password for ${admin.username}`}
      onClose={busy ? () => {} : onClose}
      footer={
        <>
          <button className="btn btn-secondary" onClick={onClose} disabled={busy}>Cancel</button>
          <button className="btn btn-primary" type="submit" form="reset-form" disabled={busy}>{busy && <Spinner small />} Reset password</button>
        </>
      }
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form id="reset-form" onSubmit={submit} noValidate>
        <div className="field">
          <label htmlFor="new-admin-password">New password</label>
          <input id="new-admin-password" type="text" autoComplete="off" value={password} onChange={(e) => setPassword(e.target.value)} autoFocus />
          <p className="hint">The administrator is logged out everywhere and should change this password after logging in.</p>
        </div>
      </form>
    </Modal>
  );
}

function OrgAdmins() {
  const toast = useToast();
  const { data, loading, error, reload } = useAsync(getOrgAdmins);
  const [toggle, setToggle] = useState(null);
  const [resetting, setResetting] = useState(null);
  const [busy, setBusy] = useState(false);

  async function confirmToggle() {
    setBusy(true);
    try {
      await setOrgAdminActive(toggle.id, !toggle.active);
      toast.success(toggle.active ? "Administrator deactivated." : "Administrator activated.");
      setToggle(null);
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
      <PageHeader title="Organization administrators" subtitle="The principal or owner account of each organization." />
      <div className="card">
        {data.length === 0 ? (
          <EmptyState icon="shield" title="No administrators yet" text="They appear here after an organization registers." />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead><tr><th>Administrator</th><th>Organization</th><th>Account</th><th className="col-actions" /></tr></thead>
              <tbody>
                {data.map((a) => {
                  const info = statusInfo(a.organizationStatus);
                  return (
                    <tr key={a.id}>
                      <td data-label="Administrator"><strong>{a.fullName || a.username}</strong><span className="muted"> · {a.username}</span></td>
                      <td data-label="Organization">
                        <Link className="link" to={`/platform/organizations/${a.organizationId}`}>{a.organizationName}</Link>{" "}
                        <span className={`badge badge-${info.tone}`}>{info.label}</span>
                      </td>
                      <td data-label="Account"><span className={`badge badge-${a.active ? "success" : "danger"}`}>{a.active ? "Active" : "Not active"}</span></td>
                      <td className="col-actions">
                        <div className="row-actions">
                          <button className="btn btn-secondary btn-sm" onClick={() => setResetting(a)}>Reset password</button>
                          {(a.active || a.organizationStatus === "ACTIVE") && (
                            <button className="btn btn-secondary btn-sm" onClick={() => setToggle(a)}>{a.active ? "Deactivate" : "Activate"}</button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {toggle && (
        <ConfirmDialog
          title={toggle.active ? "Deactivate administrator?" : "Activate administrator?"}
          message={toggle.active ? `${toggle.username} will not be able to log in until you activate the account again.` : `${toggle.username} will be able to log in again.`}
          confirmLabel={toggle.active ? "Deactivate" : "Activate"}
          danger={toggle.active}
          busy={busy}
          onConfirm={confirmToggle}
          onCancel={() => setToggle(null)}
        />
      )}
      {resetting && <ResetModal admin={resetting} onClose={() => setResetting(null)} />}
    </>
  );
}

export default OrgAdmins;
