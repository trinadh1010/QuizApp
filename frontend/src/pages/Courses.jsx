import { useState } from "react";
import { createCourse, deleteCourse, getCourses, getOrgUsers, updateCourse } from "../api/services";
import { useAuth } from "../context/auth";
import { useToast } from "../context/toast";
import { useAsync } from "../utils/useAsync";
import { EmptyState, ErrorState, PageHeader, PageLoader, Spinner } from "../components/Feedback";
import { ConfirmDialog, Modal } from "../components/Modal";
import Icon from "../components/Icon";

function PeoplePicker({ legend, people, selected, onToggle, empty }) {
  return (
    <fieldset className="field">
      <legend>{legend} ({selected.length} selected)</legend>
      {people.length === 0 ? (
        <p className="hint">{empty}</p>
      ) : (
        <div className="checks">
          {people.map((p) => (
            <label className="check" key={p.id}>
              <input type="checkbox" checked={selected.includes(p.id)} onChange={() => onToggle(p.id)} />
              <span>{p.fullName || p.username}<small>{p.username}{p.active ? "" : " · deactivated"}</small></span>
            </label>
          ))}
        </div>
      )}
    </fieldset>
  );
}

function CourseModal({ course, teachers, students, onClose, onSaved }) {
  const toast = useToast();
  const [form, setForm] = useState({ name: course?.name || "", code: course?.code || "", description: course?.description || "" });
  const [teacherIds, setTeacherIds] = useState((course?.teachers || []).map((t) => t.id));
  const [studentIds, setStudentIds] = useState((course?.students || []).map((s) => s.id));
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));
  const flip = (setter) => (id) => setter((list) => (list.includes(id) ? list.filter((x) => x !== id) : [...list, id]));

  async function submit(e) {
    e.preventDefault();
    if (!form.name.trim()) return setError("Please enter a course name.");
    setSaving(true);
    setError("");
    const body = { name: form.name.trim(), code: form.code.trim(), description: form.description.trim(), teacherIds, studentIds };
    try {
      if (course) await updateCourse(course.id, body);
      else await createCourse(body);
      toast.success(course ? "Course updated." : "Course created.");
      onSaved();
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  return (
    <Modal
      wide
      title={course ? "Edit course" : "New course"}
      onClose={saving ? () => {} : onClose}
      footer={
        <>
          <button className="btn btn-secondary" onClick={onClose} disabled={saving}>Cancel</button>
          <button className="btn btn-primary" type="submit" form="course-form" disabled={saving}>{saving && <Spinner small />} {course ? "Save changes" : "Create course"}</button>
        </>
      }
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form id="course-form" onSubmit={submit} noValidate>
        <div className="field-row">
          <div className="field">
            <label htmlFor="c-name">Course or class name</label>
            <input id="c-name" value={form.name} onChange={set("name")} placeholder="e.g. BSc Computer Science, Year 2" autoFocus />
          </div>
          <div className="field">
            <label htmlFor="c-code">Code (optional)</label>
            <input id="c-code" value={form.code} onChange={set("code")} />
          </div>
        </div>
        <div className="field">
          <label htmlFor="c-desc">Description (optional)</label>
          <textarea id="c-desc" rows={2} value={form.description} onChange={set("description")} />
        </div>
        <div className="field-row">
          <PeoplePicker legend="Teachers" people={teachers} selected={teacherIds} onToggle={flip(setTeacherIds)} empty="Add teachers first, then assign them here." />
          <PeoplePicker legend="Students" people={students} selected={studentIds} onToggle={flip(setStudentIds)} empty="Add students first, then enrol them here." />
        </div>
      </form>
    </Modal>
  );
}

/** Administrator: manage courses. Teacher / student: the courses they are assigned to. */
function Courses() {
  const { user } = useAuth();
  const toast = useToast();
  const admin = user.role === "ADMIN" || user.role === "TUTOR";

  const { data, loading, error, reload } = useAsync(async () => {
    const courses = await getCourses();
    if (!admin) return { courses, teachers: [], students: [] };
    const [teachers, students] = await Promise.all([getOrgUsers("TEACHER"), getOrgUsers("STUDENT")]);
    return { courses, teachers, students };
  });

  const [editing, setEditing] = useState(null);
  const [toDelete, setToDelete] = useState(null);
  const [deleting, setDeleting] = useState(false);

  async function confirmDelete() {
    setDeleting(true);
    try {
      await deleteCourse(toDelete.id);
      toast.success("Course deleted.");
      setToDelete(null);
      reload();
    } catch (err) {
      toast.error(err.message);
      setToDelete(null);
    } finally {
      setDeleting(false);
    }
  }

  if (loading && !data) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const { courses, teachers, students } = data;
  const title = admin ? "Courses" : user.role === "TEACHER" ? "My courses" : "My courses";

  return (
    <>
      <PageHeader
        title={title}
        subtitle={admin ? "Group students into courses or classes and assign teachers to them." : user.role === "TEACHER" ? "Courses you are assigned to." : "Courses you are enrolled in."}
        actions={admin && <button className="btn btn-primary" onClick={() => setEditing({})}><Icon name="plus" size={18} /> New course</button>}
      />

      {courses.length === 0 ? (
        <div className="card">
          <EmptyState
            icon="book"
            title="No courses yet"
            text={admin ? "Create a course, then assign teachers and students to it." : "Your administrator has not assigned you to a course yet."}
            action={admin && <button className="btn btn-primary" onClick={() => setEditing({})}>New course</button>}
          />
        </div>
      ) : (
        <div className="quiz-grid">
          {courses.map((c) => (
            <article className="quiz-card" key={c.id}>
              <div className="quiz-card-icon"><Icon name="book" size={22} /></div>
              <h3>{c.name}</h3>
              {c.code && <p className="muted">{c.code}</p>}
              {c.description && <p className="muted">{c.description}</p>}
              <p className="muted">
                {c.teachers.length} teacher{c.teachers.length === 1 ? "" : "s"}
                {user.role !== "STUDENT" && ` · ${c.students.length} student${c.students.length === 1 ? "" : "s"}`}
              </p>
              {c.teachers.length > 0 && <p className="muted">Taught by {c.teachers.map((t) => t.fullName || t.username).join(", ")}</p>}
              {admin && (
                <div className="quiz-card-actions">
                  <button className="btn btn-secondary" onClick={() => setEditing(c)}><Icon name="edit" size={16} /> Edit</button>
                  <button className="icon-btn icon-btn-danger" onClick={() => setToDelete(c)} aria-label={`Delete ${c.name}`} title="Delete course"><Icon name="trash" size={18} /></button>
                </div>
              )}
            </article>
          ))}
        </div>
      )}

      {editing && (
        <CourseModal
          course={editing.id ? editing : null}
          teachers={teachers}
          students={students}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            reload();
          }}
        />
      )}

      {toDelete && (
        <ConfirmDialog
          title="Delete course?"
          message={`"${toDelete.name}" will be removed. Students and teachers keep their accounts. A course that still has quizzes cannot be deleted.`}
          confirmLabel="Delete course"
          danger
          busy={deleting}
          onConfirm={confirmDelete}
          onCancel={() => setToDelete(null)}
        />
      )}
    </>
  );
}

export default Courses;
