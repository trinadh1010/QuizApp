import { Link, Navigate, useLocation } from "react-router-dom";
import { percent, scoreTone } from "../utils/format";

const RADIUS = 54;
const CIRCUMFERENCE = 2 * Math.PI * RADIUS;

function message(p) {
  if (p === 100) return "Perfect score! Outstanding work.";
  if (p >= 70) return "Great job! You know this topic well.";
  if (p >= 40) return "Good effort. A little more practice will help.";
  return "Keep practising, you will get there.";
}

function Result() {
  const { state } = useLocation();

  // Opened directly (for example after a refresh): there is no result to show
  if (!state || typeof state.score !== "number") return <Navigate to="/results" replace />;

  const { score, total, title, quizId } = state;
  const p = percent(score, total);
  const tone = scoreTone(p);

  return (
    <div className="result-wrap">
      <section className="card result-card">
        <span className="eyebrow">Quiz complete</span>
        <h1>{title}</h1>

        <div className={`ring tone-text-${tone}`}>
          <svg viewBox="0 0 120 120" width="160" height="160" role="img" aria-label={`Score ${p} percent`}>
            <circle cx="60" cy="60" r={RADIUS} className="ring-track" />
            <circle
              cx="60"
              cy="60"
              r={RADIUS}
              className="ring-value"
              strokeDasharray={CIRCUMFERENCE}
              strokeDashoffset={CIRCUMFERENCE * (1 - p / 100)}
              transform="rotate(-90 60 60)"
            />
          </svg>
          <div className="ring-label">
            <strong>{p}%</strong>
            <span>{score} / {total}</span>
          </div>
        </div>

        <p className="result-message">{message(p)}</p>

        <div className="result-actions">
          <Link to={`/quizzes/${quizId}/take`} state={{ title }} className="btn btn-primary">Try again</Link>
          <Link to="/quizzes" className="btn btn-secondary">All quizzes</Link>
          <Link to="/results" className="btn btn-ghost">View history</Link>
        </div>
      </section>
    </div>
  );
}

export default Result;
