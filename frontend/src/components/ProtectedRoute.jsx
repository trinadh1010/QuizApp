import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../context/auth";
import { can, hasWorkspace } from "../utils/format";

export function RequireAuth() {
  const { user } = useAuth();
  const location = useLocation();
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  return <Outlet />;
}

/** Only the listed roles may open these pages. This is a convenience: the server enforces the same rules. */
export function RequireRole({ roles }) {
  const { user } = useAuth();
  if (!roles.includes(user?.role)) return <Navigate to="/dashboard" replace />;
  return <Outlet />;
}

export function RequirePermission({ permission }) {
  const { user } = useAuth();
  if (!can(user, permission)) return <Navigate to="/dashboard" replace />;
  return <Outlet />;
}

/** Allows a student, or anyone holding the permission. */
export function RequireStudentOrPermission({ permission }) {
  const { user } = useAuth();
  if (user?.role !== "STUDENT" && !can(user, permission)) return <Navigate to="/dashboard" replace />;
  return <Outlet />;
}

export function GuestOnly() {
  const { user } = useAuth();
  if (user) return <Navigate to="/dashboard" replace />;
  return <Outlet />;
}

/** Pages that need an active organization or group. Someone without one is sent to the dashboard. */
export function RequireWorkspace() {
  const { user } = useAuth();
  if (!hasWorkspace(user)) return <Navigate to="/dashboard" replace />;
  return <Outlet />;
}
