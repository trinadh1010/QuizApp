import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { getNotifications, markAllNotificationsRead, markNotificationRead } from "../api/services";
import { useAsync } from "../utils/useAsync";
import { formatDate } from "../utils/format";
import { useToast } from "../context/toast";
import { EmptyState, ErrorState, PageHeader, PageLoader } from "../components/Feedback";
import Icon from "../components/Icon";

function Notifications() {
  const navigate = useNavigate();
  const toast = useToast();
  const { data, loading, error, reload } = useAsync(getNotifications);
  const [busy, setBusy] = useState(false);

  async function open(n) {
    try {
      if (!n.read) await markNotificationRead(n.id);
    } catch {
      /* the link still works */
    }
    if (n.link) navigate(n.link);
    else reload();
  }

  async function readAll() {
    setBusy(true);
    try {
      await markAllNotificationsRead();
      reload();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusy(false);
    }
  }

  if (loading && !data) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const unread = data.filter((n) => !n.read).length;
  return (
    <>
      <PageHeader
        title="Notifications"
        subtitle="Requests, decisions and other news for you."
        actions={unread > 0 && <button className="btn btn-secondary" onClick={readAll} disabled={busy}><Icon name="check" size={18} /> Mark all as read</button>}
      />
      <div className="card">
        {data.length === 0 ? (
          <EmptyState icon="alert" title="Nothing new" text="Join requests, decisions and approvals will show up here." />
        ) : (
          <ul className="notice-list">
            {data.map((n) => (
              <li key={n.id}>
                <button className={`notice-item${n.read ? "" : " unread"}`} onClick={() => open(n)}>
                  <span className="notice-dot" aria-hidden="true" />
                  <span className="notice-body">
                    <strong>{n.title}</strong>
                    <span>{n.message}</span>
                    <small className="muted">{formatDate(n.createdAt)}</small>
                  </span>
                </button>
              </li>
            ))}
          </ul>
        )}
      </div>
    </>
  );
}

export default Notifications;
