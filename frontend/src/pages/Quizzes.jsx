import { useState } from "react";
import { Link } from "react-router-dom";
import { createQuiz, deleteQuiz, getCategories, getCourses, getQuizzes, updateQuiz } from "../api/services";
import { useAuth } from "../context/auth";
import { useToast } from "../context/toast";
import { useAsync } from "../utils/useAsync";
import { can } from "../utils/format";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../components/Feedback";
import { ConfirmDialog, Modal } from "../components/Modal";
import Icon from "../components/Icon";

function CreateQuizModal({ categories, courses, onClose, onCreated }) {
  const toast = useToast();
  const counts = Object.fromEntries(categories.map((c) => [c.category, c.count]));
  const names = categories.map((c) => c.category);
  const [title, setTitle] = useState("");
  const [category, setCategory] = useState(names[0] || "");
  const [numQ, setNumQ] = useState(Math.min(5, counts[names[0]] || 1));
  const [courseId, setCourseId] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const max = counts[category] || 0;

  function changeCategory(value) {
    setCategory(value);
    setNumQ((n) => Math.min(Math.max(n, 1), counts[value] || 1));
  }

  async function handleSubmit(e) {
    e.preventDefault();
    if (!title.trim()) return setError("Please enter a quiz title.");
    if (!Number.isInteger(Number(numQ)) || numQ < 1 || numQ > max) return setError(`Choose between 1 and ${max} questions.`);
    setSaving(true);
    setError("");
    try {
      await createQuiz(category, Number(numQ), title.trim(), courseId);
      toast.success("Quiz created.");
      onCreated();
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  return (
    <Modal
      title="Create a quiz"
      onClose={saving ? () => {} : onClose}
      footer={
        <>
          <button className="btn btn-secondary" onClick={onClose} disabled={saving}>Cancel</button>
          <button className="btn btn-primary" type="submit" form="create-quiz-form" disabled={saving}>
            {saving && <Spinner small />} Create quiz
          </button>
        </>
      }
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form id="create-quiz-form" onSubmit={handleSubmit} noValidate>
        <div className="field">
          <label htmlFor="quiz-title">Quiz title</label>
          <input id="quiz-title" value={title} onChange={(e) => setTitle(e.target.value)} placeholder="e.g. Java basics" autoFocus />
        </div>
        <div className="field-row">
          <div className="field">
            <label htmlFor="quiz-category">Category</label>
            <select id="quiz-category" value={category} onChange={(e) => changeCategory(e.target.value)}>
              {names.map((c) => (
                <option key={c} value={c}>{c} ({counts[c]})</option>
              ))}
            </select>
          </div>
          <div className="field">
            <label htmlFor="quiz-count">Number of questions</label>
            <input id="quiz-count" type="number" min="1" max={max} value={numQ} onChange={(e) => setNumQ(e.target.value)} />
          </div>
        </div>
        <div className="field">
          <label htmlFor="quiz-course">Course</label>
          <select id="quiz-course" value={courseId} onChange={(e) => setCourseId(e.target.value)}>
            <option value="">Everyone in the organization</option>
            {courses.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <p className="hint">Only students of the selected course can take the quiz. Questions are picked at random from the category ({max} available).</p>
        </div>
      </form>
    </Modal>
  );
}

function EditQuizModal({ quiz, courses, onClose, onSaved }) {
  const toast = useToast();
  const [title, setTitle] = useState(quiz.title);
  const [courseId, setCourseId] = useState(quiz.courseId ? String(quiz.courseId) : "");
  const [active, setActive] = useState(quiz.active);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  async function submit(e) {
    e.preventDefault();
    if (!title.trim()) return setError("Please enter a quiz title.");
    setSaving(true);
    setError("");
    try {
      await updateQuiz(quiz.id, { title: title.trim(), courseId: courseId ? Number(courseId) : null, active });
      toast.success("Quiz updated.");
      onSaved();
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  return (
    <Modal
      title="Edit quiz"
      onClose={saving ? () => {} : onClose}
      footer={
        <>
          <button className="btn btn-secondary" onClick={onClose} disabled={saving}>Cancel</button>
          <button className="btn btn-primary" type="submit" form="edit-quiz-form" disabled={saving}>{saving && <Spinner small />} Save changes</button>
        </>
      }
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form id="edit-quiz-form" onSubmit={submit} noValidate>
        <div className="field">
          <label htmlFor="edit-title">Quiz title</label>
          <input id="edit-title" value={title} onChange={(e) => setTitle(e.target.value)} autoFocus />
        </div>
        <div className="field">
          <label htmlFor="edit-course">Course</label>
          <select id="edit-course" value={courseId} onChange={(e) => setCourseId(e.target.value)}>
            <option value="">Everyone in the organization</option>
            {courses.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </div>
        <label className="check">
          <input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} />
          <span>Visible to students<small>Turn this off to hide the quiz without deleting it.</small></span>
        </label>
      </form>
    </Modal>
  );
}

function Quizzes() {
  const { user } = useAuth();
  const toast = useToast();
  const student = user.role === "STUDENT";
  const canCreate = can(user, "CREATE_QUIZ");
  const canDelete = can(user, "DELETE_QUIZ");

  const { data, loading, error, reload } = useAsync(async () => {
    const quizzes = await getQuizzes();
    const categories = canCreate ? await getCategories() : [];
    const courses = student ? [] : await getCourses();
    return { quizzes, categories, courses };
  });

  const [creating, setCreating] = useState(false);
  const [editing, setEditing] = useState(null);
  const [toDelete, setToDelete] = useState(null);
  const [deleting, setDeleting] = useState(false);

  async function confirmDelete() {
    setDeleting(true);
    try {
      await deleteQuiz(toDelete.id);
      toast.success("Quiz deleted.");
      setToDelete(null);
      reload();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setDeleting(false);
    }
  }

  if (loading && !data) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const { quizzes, categories, courses } = data;
  const hasQuestions = categories.length > 0;

  return (
    <>
      <PageHeader
        title="Quizzes"
        subtitle={student ? "Choose a quiz and test yourself." : "Create and manage quizzes."}
        actions={canCreate && hasQuestions && (
          <button className="btn btn-primary" onClick={() => setCreating(true)}>
            <Icon name="plus" size={18} /> Create quiz
          </button>
        )}
      />

      {quizzes.length === 0 ? (
        <div className="card">
          {student ? (
            <EmptyState icon="quiz" title="No quizzes available yet" text="Your teacher has not published a quiz for you. Please check back later." />
          ) : canCreate && hasQuestions ? (
            <EmptyState icon="quiz" title="No quizzes yet" text="Create your first quiz from the questions in your bank." action={<button className="btn btn-primary" onClick={() => setCreating(true)}>Create quiz</button>} />
          ) : canCreate ? (
            <EmptyState icon="help" title="Add some questions first" text="A quiz is built from your question bank, which is empty right now." action={can(user, "MANAGE_QUESTIONS") && <Link to="/questions" className="btn btn-primary">Go to question bank</Link>} />
          ) : (
            <EmptyState icon="quiz" title="No quizzes yet" text="Quizzes of your courses will appear here." />
          )}
        </div>
      ) : (
        <div className="quiz-grid">
          {quizzes.map((quiz) => (
            <article className="quiz-card" key={quiz.id}>
              <div className="quiz-card-icon"><Icon name="quiz" size={22} /></div>
              <h3>{quiz.title}</h3>
              <p className="muted">
                {quiz.questionCount} question{quiz.questionCount === 1 ? "" : "s"}
                {quiz.courseName ? ` · ${quiz.courseName}` : ""}
              </p>
              {!student && (
                <p className="muted">
                  <span className={`badge badge-${quiz.active ? "success" : "warning"}`}>{quiz.active ? "Visible" : "Hidden"}</span>
                  {" "}{quiz.attemptCount} attempt{quiz.attemptCount === 1 ? "" : "s"} · by {quiz.createdBy || "unknown"}
                </p>
              )}
              <div className="quiz-card-actions">
                {student && (
                  <Link to={`/quizzes/${quiz.id}/take`} state={{ title: quiz.title }} className="btn btn-primary">
                    Start quiz <Icon name="arrow" size={16} />
                  </Link>
                )}
                {canCreate && (
                  <button className="btn btn-secondary" onClick={() => setEditing(quiz)}><Icon name="edit" size={16} /> Edit</button>
                )}
                {canDelete && (
                  <button className="icon-btn icon-btn-danger" onClick={() => setToDelete(quiz)} aria-label={`Delete ${quiz.title}`} title="Delete quiz">
                    <Icon name="trash" size={18} />
                  </button>
                )}
              </div>
            </article>
          ))}
        </div>
      )}

      {creating && (
        <CreateQuizModal
          categories={categories}
          courses={courses}
          onClose={() => setCreating(false)}
          onCreated={() => {
            setCreating(false);
            reload();
          }}
        />
      )}

      {editing && (
        <EditQuizModal
          quiz={editing}
          courses={courses}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            reload();
          }}
        />
      )}

      {toDelete && (
        <ConfirmDialog
          title="Delete quiz?"
          message={`"${toDelete.title}" will be removed. Past results are kept. This cannot be undone.`}
          confirmLabel="Delete quiz"
          danger
          busy={deleting}
          onConfirm={confirmDelete}
          onCancel={() => setToDelete(null)}
        />
      )}
    </>
  );
}

export default Quizzes;
