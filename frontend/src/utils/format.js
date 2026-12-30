export function percent(score, total) {
  if (!total) return 0;
  return Math.round((score / total) * 100);
}

export function formatDate(value) {
  if (!value) return "-";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "-";
  return date.toLocaleString(undefined, {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

/** Organization owner (ADMIN) or private tutor (TUTOR): the person who runs a workspace. */
export function isOwner(user) {
  return user?.role === "ADMIN" || user?.role === "TUTOR";
}

/** Owner or teacher. */
export function isManager(user) {
  return user?.role === "TEACHER" || isOwner(user);
}

/** True when the user is working inside an organization or group right now. */
export function hasWorkspace(user) {
  return !!user?.organizationId;
}

export function isGroup(user) {
  return user?.organizationKind === "GROUP";
}

/** Does the logged-in user hold a permission? Administrators hold all, the server sends the list. */
export function can(user, permission) {
  return !!user?.permissions?.includes(permission);
}

export function scoreTone(p) {
  if (p >= 70) return "success";
  if (p >= 40) return "warning";
  return "danger";
}

const ROLE_LABELS = {
  SUPER_ADMIN: "Super admin",
  ADMIN: "Organization owner",
  TUTOR: "Private tutor",
  TEACHER: "Teacher",
  STUDENT: "Student",
};

export function roleLabel(role) {
  return ROLE_LABELS[role] || "";
}

export function displayName(user) {
  return user?.fullName || user?.username || "";
}

export const PERMISSIONS = [
  { value: "CREATE_QUIZ", label: "Create and edit quizzes", text: "Build quizzes and change their title, course and visibility." },
  { value: "MANAGE_QUESTIONS", label: "Manage questions", text: "Add questions to the question bank and edit their own questions." },
  { value: "DELETE_QUIZ", label: "Delete quizzes", text: "Remove quizzes they are responsible for." },
  { value: "VIEW_RESULTS", label: "View student results", text: "See results of students in their courses." },
];

const STATUS = {
  PENDING: { label: "Pending review", tone: "warning" },
  ACTIVE: { label: "Active", tone: "success" },
  REJECTED: { label: "Rejected", tone: "danger" },
  SUSPENDED: { label: "Suspended", tone: "warning" },
  DEACTIVATED: { label: "Deactivated", tone: "danger" },
};

export function statusInfo(status) {
  return STATUS[status] || { label: status || "-", tone: "primary" };
}

export const ORG_TYPES = [
  { value: "COLLEGE", label: "College" },
  { value: "SCHOOL", label: "School" },
  { value: "COMPANY", label: "Company" },
  { value: "INSTITUTE", label: "Institute" },
  { value: "OTHER", label: "Other" },
];

export function typeLabel(value) {
  return ORG_TYPES.find((t) => t.value === value)?.label || value || "-";
}

export const DOC_TYPES = [
  { value: "DEGREE", label: "Degree" },
  { value: "CERTIFICATE", label: "Certificate" },
  { value: "EXPERIENCE_LETTER", label: "Experience letter" },
  { value: "ID_PROOF", label: "ID proof" },
  { value: "OTHER", label: "Other" },
];

export function docTypeLabel(value) {
  return DOC_TYPES.find((t) => t.value === value)?.label || value || "-";
}

const REQUEST_STATUS = {
  PENDING: { label: "Waiting", tone: "warning" },
  ACCEPTED: { label: "Accepted", tone: "success" },
  REJECTED: { label: "Declined", tone: "danger" },
  WITHDRAWN: { label: "Withdrawn", tone: "primary" },
};

export function requestStatusInfo(status) {
  return REQUEST_STATUS[status] || { label: status || "-", tone: "primary" };
}

/** Saves a downloaded Blob as a file. */
export function saveBlob(blob, fileName) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = fileName || "document";
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
