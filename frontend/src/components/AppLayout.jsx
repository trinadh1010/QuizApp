import { useEffect, useState } from "react";
import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { useAuth } from "../context/auth";
import { useToast } from "../context/toast";
import { getPendingRequestCount, getUnreadCount } from "../api/services";
import { can, displayName, hasWorkspace, isGroup, isOwner, roleLabel } from "../utils/format";
import Icon from "./Icon";
import Logo from "./Logo";

/** Reads a number from the server now and then (for the little badges in the menu). */
function usePolledCount(loader, enabled, seconds) {
  const [count, setCount] = useState(0);
  useEffect(() => {
    if (!enabled) return undefined;
    let stopped = false;
    const read = () =>
      loader()
        .then((data) => !stopped && setCount(data?.count || 0))
        .catch(() => {});
    read();
    const timer = setInterval(read, seconds * 1000);
    return () => {
      stopped = true;
      clearInterval(timer);
    };
  }, [loader, enabled, seconds]);
  return count;
}

function buildLinks(user, unread, pending) {
  const links = [{ to: "/dashboard", label: "Dashboard", icon: "grid" }];

  if (user.role === "SUPER_ADMIN") {
    links.push(
      { to: "/platform/organizations", label: "Organizations", icon: "building" },
      { to: "/platform/admins", label: "Owners and tutors", icon: "shield" },
      { to: "/platform/activity", label: "Platform activity", icon: "history" }
    );
  } else {
    if (hasWorkspace(user)) {
      links.push({ to: "/quizzes", label: "Quizzes", icon: "quiz" });
      if (user.role === "STUDENT") links.push({ to: "/results", label: "My results", icon: "chart" });
      if (can(user, "VIEW_RESULTS")) links.push({ to: "/results", label: "Student results", icon: "chart" });
      if (can(user, "MANAGE_QUESTIONS")) links.push({ to: "/questions", label: "Question bank", icon: "help" });
      links.push({ to: "/courses", label: user.role === "STUDENT" ? "My courses" : "Courses", icon: "book" });
    }
    if (isOwner(user) && hasWorkspace(user)) {
      if (!isGroup(user)) links.push({ to: "/admin/teachers", label: "Teachers", icon: "users" });
      links.push({ to: "/admin/students", label: "Students", icon: "userPlus" });
      links.push({ to: "/admin/requests", label: "Requests", icon: "clock", badge: pending });
      if (user.role === "ADMIN") links.push({ to: "/admin/recruitment", label: "Recruitment", icon: "zap" });
      if (user.role === "TUTOR") links.push({ to: "/admin/groups", label: "My groups", icon: "layers" });
      else links.push({ to: "/admin/organization", label: "Organization", icon: "building" });
      links.push({ to: "/admin/activity", label: "Activity log", icon: "history" });
    }
    if (user.role === "TEACHER") {
      links.push(
        { to: "/teacher/profile", label: "My profile", icon: "file" },
        { to: "/teacher/jobs", label: "Find jobs", icon: "search" },
        { to: "/my-requests", label: "My requests", icon: "clock" }
      );
    }
    if (user.role === "STUDENT") links.push({ to: "/my-requests", label: "Join a group", icon: "userPlus" });
  }
  links.push({ to: "/notifications", label: "Notifications", icon: "alert", badge: unread });
  links.push({ to: "/account", label: "Account", icon: "lock" });
  return links;
}

function WorkspaceSwitcher({ user, onChanged }) {
  const { switchWorkspace } = useAuth();
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const workspaces = user.workspaces || [];
  if (workspaces.length === 0 || (workspaces.length === 1 && hasWorkspace(user))) return null;

  async function change(e) {
    const id = Number(e.target.value);
    if (!id || id === user.organizationId) return;
    setBusy(true);
    try {
      await switchWorkspace(id);
      onChanged();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="workspace-switch">
      <label htmlFor="workspace">Working in</label>
      <select id="workspace" value={user.organizationId || ""} onChange={change} disabled={busy}>
        {!hasWorkspace(user) && <option value="">Choose...</option>}
        {workspaces.map((w) => (
          <option key={w.organizationId} value={w.organizationId}>
            {w.name}{w.kind === "GROUP" ? " (group)" : ""}
          </option>
        ))}
      </select>
    </div>
  );
}

function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);

  const unread = usePolledCount(getUnreadCount, user.role !== undefined, 45);
  const pending = usePolledCount(getPendingRequestCount, isOwner(user) && hasWorkspace(user), 60);
  const links = buildLinks(user, unread, pending);

  function handleLogout() {
    logout();
    navigate("/", { replace: true });
  }

  return (
    <div className="app-shell">
      <header className="mobile-bar">
        <button className="icon-btn" onClick={() => setOpen(true)} aria-label="Open menu">
          <Icon name="menu" />
        </button>
        <Logo to="/dashboard" />
        <span className="avatar avatar-sm">{displayName(user).charAt(0).toUpperCase()}</span>
      </header>

      {open && <div className="sidebar-overlay" onClick={() => setOpen(false)} />}

      <aside className={`sidebar${open ? " sidebar-open" : ""}`}>
        <div className="sidebar-top">
          <Logo to="/dashboard" />
          <button className="icon-btn sidebar-close" onClick={() => setOpen(false)} aria-label="Close menu">
            <Icon name="x" />
          </button>
        </div>

        <WorkspaceSwitcher user={user} onChanged={() => { setOpen(false); navigate("/dashboard"); }} />

        <nav className="sidebar-nav" aria-label="Main">
          {links.map((link) => (
            <NavLink key={link.to} to={link.to} onClick={() => setOpen(false)} className={({ isActive }) => `nav-link${isActive ? " active" : ""}`}>
              <Icon name={link.icon} size={19} />
              {link.label}
              {link.badge > 0 && <span className="nav-badge" aria-label={`${link.badge} new`}>{link.badge > 99 ? "99+" : link.badge}</span>}
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-user">
          <span className="avatar">{displayName(user).charAt(0).toUpperCase()}</span>
          <div className="sidebar-user-info">
            <strong title={displayName(user)}>{displayName(user)}</strong>
            <span>{roleLabel(user.role)}{user.organizationName ? ` · ${user.organizationName}` : ""}</span>
          </div>
          <button className="icon-btn" onClick={handleLogout} aria-label="Log out" title="Log out">
            <Icon name="logout" size={18} />
          </button>
        </div>
      </aside>

      <main className="app-main">
        <div className="app-content">
          <Outlet />
        </div>
      </main>
    </div>
  );
}

export default AppLayout;
