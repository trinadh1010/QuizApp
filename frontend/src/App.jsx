import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { AuthProvider } from "./context/AuthProvider";
import { ToastProvider } from "./context/ToastProvider";
import { GuestOnly, RequireAuth, RequirePermission, RequireRole, RequireStudentOrPermission, RequireWorkspace } from "./components/ProtectedRoute";
import ActivityLog from "./components/ActivityLog";
import { getOrgLogs, getPlatformLogs } from "./api/services";
import AppLayout from "./components/AppLayout";
import PublicLayout from "./components/PublicLayout";

import Home from "./pages/Home";
import Login from "./pages/Login";
import Register from "./pages/Register";
import RegisterOrganization from "./pages/RegisterOrganization";
import RegisterPerson from "./pages/RegisterPerson";
import Notifications from "./pages/Notifications";
import MyRequests from "./pages/MyRequests";
import Profile from "./pages/teacher/Profile";
import Jobs from "./pages/teacher/Jobs";
import Requests from "./pages/admin/Requests";
import Recruitment from "./pages/admin/Recruitment";
import Groups from "./pages/admin/Groups";
import Dashboard from "./pages/Dashboard";
import Quizzes from "./pages/Quizzes";
import TakeQuiz from "./pages/TakeQuiz";
import Result from "./pages/Result";
import Results from "./pages/Results";
import Questions from "./pages/Questions";
import Account from "./pages/Account";
import Courses from "./pages/Courses";
import Organizations from "./pages/platform/Organizations";
import OrganizationDetail from "./pages/platform/OrganizationDetail";
import OrgAdmins from "./pages/platform/OrgAdmins";
import Users from "./pages/admin/Users";
import OrganizationProfile from "./pages/admin/OrganizationProfile";

function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <Routes>
            <Route element={<PublicLayout />}>
              <Route path="/" element={<Home />} />
            </Route>

            <Route element={<GuestOnly />}>
              <Route path="/login" element={<Login />} />
              <Route path="/register" element={<Register />} />
              <Route path="/register/organization" element={<RegisterOrganization />} />
              <Route path="/register/teacher" element={<RegisterPerson kind="teacher" />} />
              <Route path="/register/student" element={<RegisterPerson kind="student" />} />
              <Route path="/register/tutor" element={<RegisterPerson kind="tutor" />} />
            </Route>

            <Route element={<RequireAuth />}>
              <Route element={<AppLayout />}>
                <Route path="/dashboard" element={<Dashboard />} />
                <Route path="/account" element={<Account />} />
                <Route path="/notifications" element={<Notifications />} />

                <Route element={<RequireRole roles={["SUPER_ADMIN"]} />}>
                  <Route path="/platform/organizations" element={<Organizations />} />
                  <Route path="/platform/organizations/:id" element={<OrganizationDetail />} />
                  <Route path="/platform/admins" element={<OrgAdmins />} />
                  <Route
                    path="/platform/activity"
                    element={<ActivityLog title="Platform activity" subtitle="Logins, approvals and changes across the platform." loader={getPlatformLogs} />}
                  />
                </Route>

                <Route element={<RequireRole roles={["TEACHER"]} />}>
                  <Route path="/teacher/profile" element={<Profile />} />
                  <Route path="/teacher/jobs" element={<Jobs />} />
                </Route>
                <Route element={<RequireRole roles={["TEACHER", "STUDENT"]} />}>
                  <Route path="/my-requests" element={<MyRequests />} />
                </Route>

                <Route element={<RequireWorkspace />}>
                  <Route element={<RequireRole roles={["ADMIN", "TUTOR", "TEACHER", "STUDENT"]} />}>
                    <Route path="/quizzes" element={<Quizzes />} />
                    <Route path="/courses" element={<Courses />} />
                  </Route>

                  <Route element={<RequireRole roles={["STUDENT"]} />}>
                    <Route path="/quizzes/:id/take" element={<TakeQuiz />} />
                    <Route path="/quizzes/:id/result" element={<Result />} />
                  </Route>

                  <Route element={<RequireStudentOrPermission permission="VIEW_RESULTS" />}>
                    <Route path="/results" element={<Results />} />
                  </Route>

                  <Route element={<RequirePermission permission="MANAGE_QUESTIONS" />}>
                    <Route path="/questions" element={<Questions />} />
                  </Route>

                  <Route element={<RequireRole roles={["ADMIN", "TUTOR"]} />}>
                    <Route path="/admin/teachers" element={<Users key="teachers" role="TEACHER" />} />
                    <Route path="/admin/requests" element={<Requests />} />
                    <Route path="/admin/groups" element={<Groups />} />
                    <Route path="/admin/students" element={<Users key="students" role="STUDENT" />} />
                    <Route path="/admin/organization" element={<OrganizationProfile />} />
                    <Route element={<RequireRole roles={["ADMIN"]} />}>
                      <Route path="/admin/recruitment" element={<Recruitment />} />
                    </Route>
                    <Route
                      path="/admin/activity"
                      element={<ActivityLog title="Activity log" subtitle="What happened in your organization." loader={getOrgLogs} />}
                    />
                  </Route>
                </Route>
              </Route>
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  );
}

export default App;
