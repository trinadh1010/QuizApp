import { useCallback, useEffect, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import { getQuizQuestions, submitQuiz } from "../api/services";
import { useToast } from "../context/toast";
import { useAsync } from "../utils/useAsync";
import { EmptyState, ErrorState, PageLoader, Spinner } from "../components/Feedback";
import { ConfirmDialog } from "../components/Modal";
import Icon from "../components/Icon";

function TakeQuiz() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const toast = useToast();
  const title = location.state?.title || "Quiz";

  const { data: questions, loading, error, reload } = useAsync(() => getQuizQuestions(id));

  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState({});
  const [confirming, setConfirming] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const total = questions?.length || 0;
  const current = questions?.[index];
  const answeredCount = Object.keys(answers).length;

  const select = useCallback(
    (option) => current && setAnswers((a) => ({ ...a, [current.id]: option })),
    [current]
  );

  // Keyboard: 1-4 choose an option, arrows move between questions
  useEffect(() => {
    if (!current || confirming) return undefined;
    const options = [current.option1, current.option2, current.option3, current.option4];
    function onKey(e) {
      if (["INPUT", "TEXTAREA", "SELECT"].includes(e.target.tagName)) return;
      if (["1", "2", "3", "4"].includes(e.key)) select(options[Number(e.key) - 1]);
      if (e.key === "ArrowRight") setIndex((i) => Math.min(i + 1, total - 1));
      if (e.key === "ArrowLeft") setIndex((i) => Math.max(i - 1, 0));
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [current, confirming, select, total]);

  async function handleSubmit() {
    setSubmitting(true);
    try {
      const responses = questions
        .filter((q) => answers[q.id] !== undefined)
        .map((q) => ({ id: q.id, response: answers[q.id] }));
      const score = await submitQuiz(id, responses);
      navigate(`/quizzes/${id}/result`, { replace: true, state: { score, total, title, quizId: id } });
    } catch (err) {
      toast.error(err.message);
      setSubmitting(false);
      setConfirming(false);
    }
  }

  if (loading) return <PageLoader label="Loading quiz..." />;
  if (error) return <ErrorState message={error} onRetry={reload} />;
  if (!questions || questions.length === 0) {
    return (
      <div className="card">
        <EmptyState icon="quiz" title="This quiz has no questions" action={<Link to="/quizzes" className="btn btn-primary">Back to quizzes</Link>} />
      </div>
    );
  }

  const options = [current.option1, current.option2, current.option3, current.option4];
  const isLast = index === total - 1;
  const unanswered = total - answeredCount;

  return (
    <div className="quiz-runner">
      <div className="runner-head">
        <Link to="/quizzes" className="link back-link"><Icon name="arrowLeft" size={16} /> Exit quiz</Link>
        <h1>{title}</h1>
        <div className="progress" role="progressbar" aria-valuemin={0} aria-valuemax={total} aria-valuenow={answeredCount} aria-label="Answered questions">
          <span style={{ width: `${(answeredCount / total) * 100}%` }} />
        </div>
        <p className="muted">Question {index + 1} of {total} · {answeredCount} answered</p>
      </div>

      <section className="card question-card" aria-live="polite">
        <h2 className="question-title">{current.questionTitle}</h2>
        <div className="options" role="radiogroup" aria-label="Answer options">
          {options.map((option, i) => {
            const selected = answers[current.id] === option;
            return (
              <button
                key={i}
                type="button"
                role="radio"
                aria-checked={selected}
                className={`option${selected ? " selected" : ""}`}
                onClick={() => select(option)}
              >
                <span className="option-key">{i + 1}</span>
                <span className="option-text">{option}</span>
                {selected && <Icon name="check" size={18} />}
              </button>
            );
          })}
        </div>

        <div className="runner-nav">
          <button className="btn btn-secondary" onClick={() => setIndex((i) => i - 1)} disabled={index === 0}>
            <Icon name="arrowLeft" size={16} /> Previous
          </button>
          {isLast ? (
            <button className="btn btn-primary" onClick={() => setConfirming(true)}>Finish quiz</button>
          ) : (
            <button className="btn btn-primary" onClick={() => setIndex((i) => i + 1)}>
              Next <Icon name="arrow" size={16} />
            </button>
          )}
        </div>
      </section>

      <nav className="palette" aria-label="Question navigator">
        {questions.map((q, i) => (
          <button
            key={q.id}
            className={`palette-item${i === index ? " current" : ""}${answers[q.id] !== undefined ? " answered" : ""}`}
            onClick={() => setIndex(i)}
            aria-label={`Question ${i + 1}${answers[q.id] !== undefined ? ", answered" : ""}`}
            aria-current={i === index ? "step" : undefined}
          >
            {i + 1}
          </button>
        ))}
      </nav>

      {!isLast && answeredCount === total && (
        <div className="finish-banner">
          <span>You have answered every question.</span>
          <button className="btn btn-primary btn-sm" onClick={() => setConfirming(true)}>Finish quiz</button>
        </div>
      )}

      {confirming && (
        <ConfirmDialog
          title="Submit your answers?"
          message={
            unanswered > 0
              ? `You have ${unanswered} unanswered question${unanswered === 1 ? "" : "s"}. Unanswered questions count as wrong. Submit anyway?`
              : "You answered every question. Ready to see your score?"
          }
          confirmLabel={submitting ? "Submitting..." : "Submit"}
          busy={submitting}
          onConfirm={handleSubmit}
          onCancel={() => setConfirming(false)}
        />
      )}
      {submitting && <span className="sr-only"><Spinner small /></span>}
    </div>
  );
}

export default TakeQuiz;
