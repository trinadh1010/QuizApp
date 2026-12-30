import { useState } from "react";
import { Link } from "react-router-dom";
import { getMyRequests, sendJoinRequest, withdrawRequest } from "../api/services";
import { useAuth } from "../context/auth";
import { useToast } from "../context/toast";
import { useAsync } from "../utils/useAsync";
import { formatDate, requestStatusInfo } from "../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../components/Feedback";
import Icon from "../components/Icon";

/** Join an organization or group with its code, and follow the requests already sent. */
function MyRequests() {
  const { user, refreshUser } = useAuth();
  const toast = useToast();
  const isTeacher = user.role === "TEACHER";
  const { data, loading, error, reload } = useAsync(getMyRequests);
  const [code, setCode] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    if (!code.trim()) return toast.error("Enter the code you were given.");
    setBusy(true);
    try {
      const result = await sendJoinRequest({ code: code.trim(), message });
      if (result.status === "ACCEPTED") {
        toast.success(`You joined ${result.organizationName}.`);
        await refreshUser();
      } else {
        toast.success(`Request sent to ${result.organizationName}. You will get a notification when it is answered.`);
      }
      setCode("");
      setMessage("");
      reload();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function withdraw(id) {
    try {
      await withdrawRequest(id);
      toast.success("Request withdrawn.");
      reload();
    } catch (err) {
      toast.error(err.message);
    }
  }

  return (
    <>
      <PageHeader title={isTeacher ? "My requests" : "Join a group or organization"} subtitle={isTeacher ? "Ask an organization to add you as a teacher." : "Enter the code your teacher or organization gave you."} />

      <div className="two-col">
        <section className="card">
          <div className="card-head"><h2>Join with a code</h2></div>
          <form onSubmit={submit} noValidate>
            <div className="field">
              <label htmlFor="join-code">{isTeacher ? "Organization ID" : "Organization ID or group code"}</label>
              <input id="join-code" value={code} onChange={(e) => setCode(e.target.value)} placeholder={isTeacher ? "ORG-XXXXXXXX" : "GRP-XXXXXX or ORG-XXXXXXXX"} autoComplete="off" />
            </div>
            <div className="field">
              <label htmlFor="join-msg">Message (optional)</label>
              <textarea id="join-msg" rows={3} maxLength={600} value={message} onChange={(e) => setMessage(e.target.value)} />
            </div>
            {isTeacher && <p className="hint form-note">The organization will see your <Link to="/teacher/profile">profile and certificates</Link>. Add at least one document first. Looking for work? See <Link to="/teacher/jobs">open positions</Link>.</p>}
            <button className="btn btn-primary" type="submit" disabled={busy}>{busy ? <Spinner small /> : <Icon name="userPlus" size={18} />} Send request</button>
          </form>
        </section>

        <section className="card">
          <div className="card-head"><h2>Sent requests</h2></div>
          {loading && !data ? <PageLoader /> : error ? <ErrorState message={error} onRetry={reload} /> : data.length === 0 ? (
            <EmptyState icon="clock" title="No requests yet" text="Requests you send are listed here with their answer." />
          ) : (
            <ul className="doc-list">
              {data.map((r) => {
                const info = requestStatusInfo(r.status);
                return (
                  <li key={r.id} className="doc-row">
                    <span>
                      <strong>{r.organizationName}</strong>{r.jobTitle && <small className="muted"> · {r.jobTitle}</small>}
                      <br /><small className="muted">{formatDate(r.createdAt)}</small>
                      {r.decisionReason && <><br /><small>Reason: {r.decisionReason}</small></>}
                    </span>
                    <span className="row-actions">
                      <span className={`badge badge-${info.tone}`}>{info.label}</span>
                      {r.status === "PENDING" && <button className="btn btn-secondary btn-sm" onClick={() => withdraw(r.id)}>Withdraw</button>}
                    </span>
                  </li>
                );
              })}
            </ul>
          )}
        </section>
      </div>
    </>
  );
}

export default MyRequests;
