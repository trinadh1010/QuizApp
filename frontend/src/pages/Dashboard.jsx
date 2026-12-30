import { Link } from "react-router-dom";
import { useAuth } from "../context/auth";
import {
  getAllAttempts, getCourses, getMyAttempts, getOrgStats, getOrganizations, getPlatformStats, getQuizzes,
} from "../api/services";
import { useAsync } from "../utils/useAsync";
import { can, displayName, formatDate, hasWorkspace, isGroup, isOwner, percent, scoreTone, typeLabel } from "../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader, StatCard } from "../components/Feedback";
import Icon from "../components/Icon";

function AttemptList({ attempts, showStudent }) {
  return (
    <ul className="list">
      {attempts.map((a) => {
        const p = percent(a.score, a.totalQuestions);
        return (
          <li key={a.id} className="list-row">
            <div>
              <strong>{a.quizTitle}</strong>
              <span className="muted">{showStudent ? `${a.studentName || a.username} · ` : ""}{formatDate(a.attemptedAt)}</span>
            </div>
            <span className={`badge badge-${scoreTone(p)}`}>{a.score}/{a.totalQuestions} · {p}%</span>
          </li>
        );
      })}
    </ul>
  );
}

function SuperAdminDashboard({ user }) {
  const { data, loading, error, reload } = useAsync(async () => {
    const [stats, pending] = await Promise.all([getPlatformStats(), getOrganizations("PENDING")]);
    return { stats, pending };
  });
  if (loading) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const { stats, pending } = data;
  return (
    <>
      <PageHeader title={`Welcome, ${displayName(user)}`} subtitle="Platform overview and organizations waiting for your review." actions={<Link to="/platform/organizations" className="btn btn-primary">All organizations <Icon name="arrow" size={18} /></Link>} />
      <div className="stat-grid">
        <StatCard icon="clock" label="Waiting for review" value={stats.organizationsByStatus.PENDING ?? 0} tone="warning" />
        <StatCard icon="building" label="Active organizations" value={stats.organizationsByStatus.ACTIVE ?? 0} tone="success" />
        <StatCard icon="shield" label="Suspended or deactivated" value={(stats.organizationsByStatus.SUSPENDED ?? 0) + (stats.organizationsByStatus.DEACTIVATED ?? 0)} tone="info" />
        <StatCard icon="users" label="Teachers and students" value={stats.teachers + stats.students} />
      </div>
      <div className="stat-grid">
        <StatCard icon="layers" label="Organizations in total" value={stats.totalOrganizations} />
        <StatCard icon="quiz" label="Quizzes" value={stats.quizzes} tone="success" />
        <StatCard icon="help" label="Questions" value={stats.questions} tone="info" />
        <StatCard icon="chart" label="Quiz attempts" value={stats.attempts} tone="warning" />
      </div>

      <section className="card">
        <div className="card-head"><h2>Registration requests</h2><Link to="/platform/organizations" className="link">View all</Link></div>
        {pending.length === 0 ? (
          <EmptyState icon="check" title="Nothing waiting" text="New registration requests will show up here." />
        ) : (
          <ul className="list">
            {pending.slice(0, 6).map((o) => (
              <li key={o.id} className="list-row">
                <div>
                  <strong>{o.name}</strong>
                  <span className="muted">{typeLabel(o.type)} · {o.adminName} · {formatDate(o.createdAt)}</span>
                </div>
                <Link to={`/platform/organizations/${o.id}`} className="btn btn-secondary btn-sm">Review</Link>
              </li>
            ))}
          </ul>
        )}
      </section>
    </>
  );
}

function AdminDashboard({ user }) {
  const { data, loading, error, reload } = useAsync(async () => {
    const [stats, attempts] = await Promise.all([getOrgStats(), getAllAttempts()]);
    return { stats, attempts };
  });
  if (loading) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const { stats, attempts } = data;
  return (
    <>
      <PageHeader
        title={`Welcome, ${displayName(user)}`}
        subtitle={isGroup(user) ? `${user.organizationName} · Group code ${user.organizationCode || "-"}` : `${user.organizationName} · Organization ID ${user.organizationCode || "-"}`}
        actions={<Link to="/admin/students" className="btn btn-primary"><Icon name="plus" size={18} /> Add student</Link>}
      />
      <div className="stat-grid">
        {!isGroup(user) && <StatCard icon="users" label="Teachers" value={stats.teachers} />}
        <StatCard icon="userPlus" label="Students" value={stats.students} tone="info" />
        <StatCard icon="book" label="Courses" value={stats.courses} tone="success" />
        <StatCard icon="quiz" label="Quizzes" value={stats.quizzes} tone="warning" />
      </div>
      <section className="card">
        <div className="card-head"><h2>Recent student attempts</h2><Link to="/results" className="link">View all</Link></div>
        {attempts.length === 0 ? (
          <EmptyState icon="chart" title="No attempts yet" text="Results appear here once students take a quiz." />
        ) : (
          <AttemptList attempts={attempts.slice(0, 5)} showStudent />
        )}
      </section>
    </>
  );
}

function TeacherDashboard({ user }) {
  const canResults = can(user, "VIEW_RESULTS");
  const canQuestions = can(user, "MANAGE_QUESTIONS");
  const canCreate = can(user, "CREATE_QUIZ");

  const { data, loading, error, reload } = useAsync(async () => {
    const [quizzes, courses] = await Promise.all([getQuizzes(), getCourses()]);
    const attempts = canResults ? await getAllAttempts() : [];
    return { quizzes, courses, attempts };
  });
  if (loading) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const { quizzes, courses, attempts } = data;
  return (
    <>
      <PageHeader
        title={`Welcome, ${displayName(user)}`}
        subtitle={user.organizationName}
        actions={canCreate && <Link to="/quizzes" className="btn btn-primary"><Icon name="plus" size={18} /> Manage quizzes</Link>}
      />
      <div className="stat-grid">
        <StatCard icon="book" label="My courses" value={courses.length} />
        <StatCard icon="quiz" label="My quizzes" value={quizzes.length} tone="success" />
        {canResults && <StatCard icon="users" label="Student attempts" value={attempts.length} tone="warning" />}
        {canQuestions && <StatCard icon="help" label="Question bank" value="Open" tone="info" />}
      </div>
      {canResults ? (
        <section className="card">
          <div className="card-head"><h2>Recent attempts in your courses</h2><Link to="/results" className="link">View all</Link></div>
          {attempts.length === 0 ? (
            <EmptyState icon="chart" title="No attempts yet" text="Results of your students appear here." />
          ) : (
            <AttemptList attempts={attempts.slice(0, 5)} showStudent />
          )}
        </section>
      ) : (
        <section className="card">
          <EmptyState icon="lock" title="Results are not enabled for you" text="Your administrator decides who may see student results." />
        </section>
      )}
    </>
  );
}

function StudentDashboard({ user }) {
  const { data, loading, error, reload } = useAsync(async () => {
    const [quizzes, attempts] = await Promise.all([getQuizzes(), getMyAttempts()]);
    return { quizzes, attempts };
  });
  if (loading) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const { quizzes, attempts } = data;
  const average = attempts.length ? Math.round(attempts.reduce((sum, a) => sum + percent(a.score, a.totalQuestions), 0) / attempts.length) : null;
  const best = attempts.length ? Math.max(...attempts.map((a) => percent(a.score, a.totalQuestions))) : null;

  return (
    <>
      <PageHeader title={`Welcome back, ${displayName(user)}`} subtitle="Here is how your learning is going." actions={<Link to="/quizzes" className="btn btn-primary">Browse quizzes <Icon name="arrow" size={18} /></Link>} />
      <div className="stat-grid">
        <StatCard icon="quiz" label="Available quizzes" value={quizzes.length} />
        <StatCard icon="check" label="Quizzes taken" value={attempts.length} tone="info" />
        <StatCard icon="chart" label="Average score" value={average === null ? "-" : `${average}%`} tone="success" />
        <StatCard icon="award" label="Best score" value={best === null ? "-" : `${best}%`} tone="warning" />
      </div>
      <section className="card">
        <div className="card-head"><h2>Recent results</h2><Link to="/results" className="link">View all</Link></div>
        {attempts.length === 0 ? (
          <EmptyState icon="chart" title="No attempts yet" text="Take your first quiz and your result will show up here." action={<Link to="/quizzes" className="btn btn-primary">Take a quiz</Link>} />
        ) : (
          <AttemptList attempts={attempts.slice(0, 5)} showStudent={false} />
        )}
      </section>
    </>
  );
}

/** A teacher or student who has not joined anything yet (or was removed everywhere). */
function NoWorkspaceDashboard({ user }) {
  const teacher = user.role === "TEACHER";
  const hasChoices = (user.workspaces || []).length > 0;
  return (
    <>
      <PageHeader title={`Welcome, ${displayName(user)}`} subtitle={hasChoices ? "Choose where you want to work from the menu on the left." : "You have not joined an organization or group yet."} />
      <section className="card">
        <EmptyState
          icon={teacher ? "book" : "userPlus"}
          title={teacher ? "Get started as a teacher" : "Join your first group"}
          text={teacher
            ? "Fill in your profile and upload your certificates, then send a request to an organization or apply for an open position."
            : "Ask your teacher or organization for a code and enter it to join."}
          action={teacher ? (
            <div className="row-actions">
              <Link to="/teacher/profile" className="btn btn-primary">My profile</Link>
              <Link to="/teacher/jobs" className="btn btn-secondary">Find jobs</Link>
              <Link to="/my-requests" className="btn btn-secondary">Join with ID</Link>
            </div>
          ) : <Link to="/my-requests" className="btn btn-primary">Join with a code</Link>}
        />
      </section>
    </>
  );
}

function Dashboard() {
  const { user } = useAuth();
  if (user.role === "SUPER_ADMIN") return <SuperAdminDashboard user={user} />;
  if (!hasWorkspace(user)) return <NoWorkspaceDashboard user={user} />;
  if (isOwner(user)) return <AdminDashboard user={user} />;
  if (user.role === "TEACHER") return <TeacherDashboard user={user} />;
  return <StudentDashboard user={user} />;
}

export default Dashboard;
