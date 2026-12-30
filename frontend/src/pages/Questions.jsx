import { useMemo, useState } from "react";
import { addQuestion, deleteQuestion, getAllQuestions, updateQuestion } from "../api/services";
import { useToast } from "../context/toast";
import { useAsync } from "../utils/useAsync";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../components/Feedback";
import { ConfirmDialog, Modal } from "../components/Modal";
import Icon from "../components/Icon";

const LEVELS = ["Easy", "Medium", "Hard"];

function emptyForm() {
  return { category: "", difficultyLevel: "Easy", questionTitle: "", options: ["", "", "", ""], correct: 0 };
}

function toForm(q) {
  const options = [q.option1, q.option2, q.option3, q.option4];
  const correct = Math.max(0, options.indexOf(q.rightAnswer));
  return { category: q.category || "", difficultyLevel: q.difficultyLevel || "Easy", questionTitle: q.questionTitle || "", options, correct };
}

function QuestionModal({ question, categories, onClose, onSaved }) {
  const toast = useToast();
  const editing = Boolean(question);
  const [form, setForm] = useState(editing ? toForm(question) : emptyForm());
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const setOption = (i, value) =>
    setForm((f) => ({ ...f, options: f.options.map((o, idx) => (idx === i ? value : o)) }));

  function validate() {
    if (!form.category.trim()) return "Category is required.";
    if (!form.questionTitle.trim()) return "Question text is required.";
    const options = form.options.map((o) => o.trim());
    if (options.some((o) => !o)) return "All four options are required.";
    if (new Set(options).size !== 4) return "The four options must all be different.";
    return "";
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const problem = validate();
    if (problem) return setError(problem);

    const options = form.options.map((o) => o.trim());
    const payload = {
      category: form.category.trim(),
      difficultyLevel: form.difficultyLevel,
      questionTitle: form.questionTitle.trim(),
      option1: options[0],
      option2: options[1],
      option3: options[2],
      option4: options[3],
      rightAnswer: options[form.correct],
    };

    setSaving(true);
    setError("");
    try {
      if (editing) await updateQuestion(question.id, payload);
      else await addQuestion(payload);
      toast.success(editing ? "Question updated." : "Question added.");
      onSaved();
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  return (
    <Modal
      wide
      title={editing ? "Edit question" : "Add question"}
      onClose={saving ? () => {} : onClose}
      footer={
        <>
          <button className="btn btn-secondary" onClick={onClose} disabled={saving}>Cancel</button>
          <button className="btn btn-primary" type="submit" form="question-form" disabled={saving}>
            {saving && <Spinner small />} {editing ? "Save changes" : "Add question"}
          </button>
        </>
      }
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form id="question-form" onSubmit={handleSubmit} noValidate>
        <div className="field-row">
          <div className="field">
            <label htmlFor="q-category">Category</label>
            <input id="q-category" list="category-list" value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} placeholder="e.g. Java" autoFocus />
            <datalist id="category-list">
              {categories.map((c) => <option key={c} value={c} />)}
            </datalist>
          </div>
          <div className="field">
            <label htmlFor="q-level">Difficulty</label>
            <select id="q-level" value={form.difficultyLevel} onChange={(e) => setForm({ ...form, difficultyLevel: e.target.value })}>
              {LEVELS.map((l) => <option key={l}>{l}</option>)}
            </select>
          </div>
        </div>

        <div className="field">
          <label htmlFor="q-title">Question</label>
          <textarea id="q-title" rows={3} value={form.questionTitle} onChange={(e) => setForm({ ...form, questionTitle: e.target.value })} placeholder="Type the question here" />
        </div>

        <fieldset className="field option-fields">
          <legend>Options (select the correct one)</legend>
          {form.options.map((option, i) => (
            <div className="option-field" key={i}>
              <input type="radio" name="correct" checked={form.correct === i} onChange={() => setForm({ ...form, correct: i })} aria-label={`Option ${i + 1} is correct`} />
              <input value={option} onChange={(e) => setOption(i, e.target.value)} placeholder={`Option ${i + 1}`} aria-label={`Option ${i + 1}`} />
            </div>
          ))}
        </fieldset>
      </form>
    </Modal>
  );
}

function Questions() {
  const toast = useToast();
  const { data: questions, loading, error, reload } = useAsync(getAllQuestions);

  const [editing, setEditing] = useState(null); // null = closed, {} = new, question = edit
  const [toDelete, setToDelete] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const [category, setCategory] = useState("all");
  const [search, setSearch] = useState("");

  const categories = useMemo(
    () => [...new Set((questions || []).map((q) => q.category))].sort(),
    [questions]
  );

  const visible = useMemo(() => {
    const term = search.trim().toLowerCase();
    return (questions || [])
      .filter((q) => category === "all" || q.category === category)
      .filter((q) => !term || q.questionTitle.toLowerCase().includes(term))
      .sort((a, b) => b.id - a.id);
  }, [questions, category, search]);

  async function confirmDelete() {
    setDeleting(true);
    try {
      await deleteQuestion(toDelete.id);
      toast.success("Question deleted.");
      setToDelete(null);
      reload();
    } catch (err) {
      toast.error(err.message);
      setToDelete(null);
    } finally {
      setDeleting(false);
    }
  }

  if (loading && !questions) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  return (
    <>
      <PageHeader
        title="Question bank"
        subtitle="Add and manage the questions used to build quizzes."
        actions={<button className="btn btn-primary" onClick={() => setEditing({})}><Icon name="plus" size={18} /> Add question</button>}
      />

      {questions.length === 0 ? (
        <div className="card">
          <EmptyState
            icon="help"
            title="Your question bank is empty"
            text="Add your first question to start building quizzes."
            action={<button className="btn btn-primary" onClick={() => setEditing({})}>Add question</button>}
          />
        </div>
      ) : (
        <div className="card">
          <div className="toolbar">
            <div className="search">
              <Icon name="search" size={18} />
              <input type="search" placeholder="Search questions" value={search} onChange={(e) => setSearch(e.target.value)} aria-label="Search questions" />
            </div>
            <select value={category} onChange={(e) => setCategory(e.target.value)} aria-label="Filter by category">
              <option value="all">All categories</option>
              {categories.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>

          {visible.length === 0 ? (
            <EmptyState icon="search" title="No matching questions" text="Try a different search or category." />
          ) : (
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th>Question</th>
                    <th>Category</th>
                    <th>Level</th>
                    <th>Correct answer</th>
                    <th className="col-actions"><span className="sr-only">Actions</span></th>
                  </tr>
                </thead>
                <tbody>
                  {visible.map((q) => (
                    <tr key={q.id}>
                      <td data-label="Question" className="cell-wide">{q.questionTitle}</td>
                      <td data-label="Category"><span className="badge badge-primary">{q.category}</span></td>
                      <td data-label="Level">{q.difficultyLevel || "-"}</td>
                      <td data-label="Answer">{q.rightAnswer}</td>
                      <td className="col-actions">
                        <button className="icon-btn" onClick={() => setEditing(q)} aria-label="Edit question" title="Edit"><Icon name="edit" size={18} /></button>
                        <button className="icon-btn icon-btn-danger" onClick={() => setToDelete(q)} aria-label="Delete question" title="Delete"><Icon name="trash" size={18} /></button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {editing && (
        <QuestionModal
          question={editing.id ? editing : null}
          categories={categories}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            reload();
          }}
        />
      )}

      {toDelete && (
        <ConfirmDialog
          title="Delete question?"
          message="This question will be removed from the bank. A question that is already part of a quiz cannot be deleted."
          confirmLabel="Delete"
          danger
          busy={deleting}
          onConfirm={confirmDelete}
          onCancel={() => setToDelete(null)}
        />
      )}
    </>
  );
}

export default Questions;
