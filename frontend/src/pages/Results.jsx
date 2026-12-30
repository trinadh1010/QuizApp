import { Link } from "react-router-dom";
import { getAllAttempts, getMyAttempts } from "../api/services";
import { useAuth } from "../context/auth";
import { useAsync } from "../utils/useAsync";
import { formatDate, percent, scoreTone } from "../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader } from "../components/Feedback";

function Results() {
  const { user } = useAuth();
  const manager = user.role !== "STUDENT";
  const { data: attempts, loading, error, reload } = useAsync(manager ? getAllAttempts : getMyAttempts);

  if (loading) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  return (
    <>
      <PageHeader
        title={manager ? "Student results" : "My results"}
        subtitle={manager ? (user.role === "ADMIN" || user.role === "TUTOR" ? "Every quiz attempt in your organization." : "Attempts on your quizzes and courses.") : "All the quizzes you have taken."}
      />

      <div className="card">
        {attempts.length === 0 ? (
          <EmptyState
            icon="chart"
            title="No results yet"
            text={manager ? "Results will appear here after students submit a quiz." : "Take a quiz and your score will be saved here."}
            action={!manager && <Link to="/quizzes" className="btn btn-primary">Browse quizzes</Link>}
          />
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Date</th>
                  {manager && <th>Student</th>}
                  <th>Quiz</th>
                  <th>Score</th>
                  <th>Result</th>
                </tr>
              </thead>
              <tbody>
                {attempts.map((a) => {
                  const p = percent(a.score, a.totalQuestions);
                  return (
                    <tr key={a.id}>
                      <td data-label="Date">{formatDate(a.attemptedAt)}</td>
                      {manager && <td data-label="Student">{a.studentName || a.username}</td>}
                      <td data-label="Quiz"><strong>{a.quizTitle}</strong></td>
                      <td data-label="Score">{a.score} / {a.totalQuestions}</td>
                      <td data-label="Result"><span className={`badge badge-${scoreTone(p)}`}>{p}%</span></td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </>
  );
}

export default Results;
