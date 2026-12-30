import { request } from "./client";

// ---- Auth (backend: /Auth) ----
export const loginUser = (username, password) =>
  request("/Auth/login", { method: "POST", body: { username, password }, auth: false });
export const logoutUser = (refreshToken) =>
  request("/Auth/logout", { method: "POST", body: { refreshToken }, auth: false });
export const getMe = () => request("/Auth/me");
export const changePassword = (currentPassword, newPassword) =>
  request("/Auth/change-password", { method: "POST", body: { currentPassword, newPassword } });
/** formData: organization fields plus the document files (multipart). */
export const registerOrganization = (formData) =>
  request("/Auth/register-organization", { method: "POST", body: formData, auth: false });

export const switchWorkspace = (organizationId, refreshToken) =>
  request("/Auth/switch-workspace", { method: "POST", body: { organizationId, refreshToken } });
/** role: "teacher" | "student" | "tutor" */
export const registerPerson = (role, body) =>
  request(`/Auth/register-${role}`, { method: "POST", body, auth: false });

// ---- Notifications (backend: /Notifications) ----
export const getNotifications = () => request("/Notifications");
export const getUnreadCount = () => request("/Notifications/unread-count");
export const markNotificationRead = (id) => request(`/Notifications/${id}/read`, { method: "POST" });
export const markAllNotificationsRead = () => request("/Notifications/read-all", { method: "POST" });

// ---- Teacher profile, jobs and join requests ----
export const getMyProfile = () => request("/Profile");
export const saveMyProfile = (profile) => request("/Profile", { method: "PUT", body: profile });
export const uploadMyDocument = (formData) => request("/Profile/documents", { method: "POST", body: formData });
export const deleteMyDocument = (id) => request(`/Profile/documents/${id}`, { method: "DELETE" });
export const downloadMyDocument = (id) => request(`/Profile/documents/${id}/download`, { responseType: "blob" });
export const getJobs = (search) => request("/Jobs", { params: search ? { search } : undefined });
export const sendJoinRequest = (body) => request("/Requests", { method: "POST", body });
export const getMyRequests = () => request("/Requests/mine");
export const withdrawRequest = (id) => request(`/Requests/${id}`, { method: "DELETE" });

// ---- Super administrator (backend: /SuperAdmin) ----
export const getPlatformStats = () => request("/SuperAdmin/stats");
export const getOrganizations = (status, kind) =>
  request("/SuperAdmin/organizations", { params: { ...(status ? { status } : {}), ...(kind ? { kind } : {}) } });
export const getOrganization = (id) => request(`/SuperAdmin/organizations/${id}`);
export const approveOrganization = (id, reason) =>
  request(`/SuperAdmin/organizations/${id}/approve`, { method: "POST", body: { reason } });
export const rejectOrganization = (id, reason) =>
  request(`/SuperAdmin/organizations/${id}/reject`, { method: "POST", body: { reason } });
export const suspendOrganization = (id, reason) =>
  request(`/SuperAdmin/organizations/${id}/suspend`, { method: "POST", body: { reason } });
export const deactivateOrganization = (id, reason) =>
  request(`/SuperAdmin/organizations/${id}/deactivate`, { method: "POST", body: { reason } });
export const activateOrganization = (id) =>
  request(`/SuperAdmin/organizations/${id}/activate`, { method: "POST" });
export const downloadDocument = (orgId, docId) =>
  request(`/SuperAdmin/organizations/${orgId}/documents/${docId}`, { responseType: "blob" });
export const getOrgAdmins = () => request("/SuperAdmin/admins");
export const setOrgAdminActive = (id, active) =>
  request(`/SuperAdmin/admins/${id}/status`, { method: "PATCH", body: { active } });
export const resetOrgAdminPassword = (id, newPassword) =>
  request(`/SuperAdmin/admins/${id}/reset-password`, { method: "POST", body: { newPassword } });
export const getPlatformLogs = () => request("/SuperAdmin/audit-logs");

// ---- Organization administrator (backend: /Admin) ----
export const getOrgStats = () => request("/Admin/stats");
export const getOrgProfile = () => request("/Admin/organization");
export const updateOrgProfile = (profile) => request("/Admin/organization", { method: "PUT", body: profile });
export const getOrgUsers = (role) => request("/Admin/users", { params: role ? { role } : undefined });
export const createOrgUser = (user) => request("/Admin/users", { method: "POST", body: user });
export const updateOrgUser = (id, user) => request(`/Admin/users/${id}`, { method: "PUT", body: user });
export const setOrgUserActive = (id, active) =>
  request(`/Admin/users/${id}/status`, { method: "PATCH", body: { active } });
export const removeOrgUser = (id) => request(`/Admin/users/${id}`, { method: "DELETE" });
export const getOwnerRequests = (status, role) =>
  request("/Admin/requests", { params: { ...(status ? { status } : {}), ...(role ? { role } : {}) } });
export const getPendingRequestCount = () => request("/Admin/requests/pending-count");
export const acceptRequest = (id) => request(`/Admin/requests/${id}/accept`, { method: "POST" });
export const rejectRequest = (id, reason) => request(`/Admin/requests/${id}/reject`, { method: "POST", body: { reason } });
export const getApplicantProfile = (userId) => request(`/Admin/teachers/${userId}/profile`);
export const downloadApplicantDocument = (userId, docId) =>
  request(`/Admin/teachers/${userId}/documents/${docId}`, { responseType: "blob" });
export const getRecruitment = () => request("/Admin/recruitment");
export const setRecruitment = (enabled) => request("/Admin/recruitment", { method: "PUT", body: { enabled } });
export const getPostings = () => request("/Admin/postings");
export const createPosting = (posting) => request("/Admin/postings", { method: "POST", body: posting });
export const updatePosting = (id, posting) => request(`/Admin/postings/${id}`, { method: "PUT", body: posting });
export const closePosting = (id, rejectRemaining, reason) =>
  request(`/Admin/postings/${id}/close`, { method: "POST", body: { rejectRemaining, reason } });
export const reopenPosting = (id) => request(`/Admin/postings/${id}/reopen`, { method: "POST" });
export const getOrgLogs = () => request("/Admin/audit-logs");

// ---- Courses (backend: /Courses) ----
export const getCourses = () => request("/Courses");
export const createCourse = (course) => request("/Courses", { method: "POST", body: course });
export const updateCourse = (id, course) => request(`/Courses/${id}`, { method: "PUT", body: course });
export const deleteCourse = (id) => request(`/Courses/${id}`, { method: "DELETE" });

// ---- Questions (backend: /Questions) ----
export const getAllQuestions = () => request("/Questions/allQuestions");
/** Returns [{ category, count }] */
export const getCategories = () => request("/Questions/categories");
export const addQuestion = (question) =>
  request("/Questions/addQuestions", { method: "POST", body: question });
export const updateQuestion = (id, question) =>
  request(`/Questions/update/${id}`, { method: "PUT", body: question });
export const deleteQuestion = (id) =>
  request(`/Questions/delete/${id}`, { method: "DELETE" });

// ---- Quizzes (backend: /Quiz) ----
export const getQuizzes = () => request("/Quiz/all");
export const createQuiz = (category, numQ, title, courseId) =>
  request("/Quiz/create", {
    method: "POST",
    params: { category, numQ, title, ...(courseId ? { courseId } : {}) },
  });
export const updateQuiz = (id, quiz) => request(`/Quiz/update/${id}`, { method: "PUT", body: quiz });
export const deleteQuiz = (id) => request(`/Quiz/delete/${id}`, { method: "DELETE" });
export const getQuizQuestions = (id) => request(`/Quiz/get/${id}`);
export const submitQuiz = (id, responses) =>
  request(`/Quiz/submit/${id}`, { method: "POST", body: responses });
export const getMyAttempts = () => request("/Quiz/attempts/me");
export const getAllAttempts = () => request("/Quiz/attempts");

// ---- Private groups (backend: /Groups) ----
export const getGroups = () => request("/Groups");
export const createGroup = (group) => request("/Groups", { method: "POST", body: group });
export const updateGroup = (id, group) => request(`/Groups/${id}`, { method: "PUT", body: group });
export const regenerateGroupCode = (id) => request(`/Groups/${id}/regenerate-code`, { method: "POST" });
