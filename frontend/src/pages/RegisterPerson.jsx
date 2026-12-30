import { useState } from "react";
import { Link } from "react-router-dom";
import { registerPerson } from "../api/services";
import Icon from "../components/Icon";
import { Spinner } from "../components/Feedback";
import AuthShell from "./AuthShell";

const COPY = {
  teacher: {
    title: "Teacher sign-up",
    subtitle: "Create your account, add your qualifications, then join an organization or apply for an open position.",
  },
  student: {
    title: "Student sign-up",
    subtitle: "Create your account, then join an organization or a tutor's group with its code.",
  },
  tutor: {
    title: "Private tutor sign-up",
    subtitle: "Create your account together with your first learning group. Students join it with a code.",
  },
};

/** Sign-up for teachers, students and private tutors. `kind` is "teacher", "student" or "tutor". */
function RegisterPerson({ kind }) {
  const copy = COPY[kind];
  const [form, setForm] = useState({ fullName: "", email: "", username: "", password: "", confirm: "", groupName: "" });
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [done, setDone] = useState(false);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  function validate() {
    if (!form.fullName.trim()) return "Please enter your full name.";
    if (!/^\S+@\S+\.\S+$/.test(form.email.trim())) return "Please enter a valid email address.";
    if (kind === "tutor" && !form.groupName.trim()) return "Please give your first group a name.";
    if (!/^[A-Za-z0-9._-]{3,50}$/.test(form.username.trim()))
      return "Username must be 3 to 50 characters: letters, numbers, dot, underscore or hyphen.";
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,100}$/.test(form.password))
      return "Password must be 8 to 100 characters and contain letters and numbers.";
    if (form.password !== form.confirm) return "Passwords do not match.";
    return "";
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const problem = validate();
    if (problem) return setError(problem);
    setError("");
    setLoading(true);
    try {
      await registerPerson(kind, {
        username: form.username.trim(),
        password: form.password,
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        groupName: kind === "tutor" ? form.groupName.trim() : null,
      });
      setDone(true);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  if (done) {
    return (
      <AuthShell title="Account created" subtitle="You can log in now." footer={<Link to="/">Back to home</Link>}>
        <div className="alert alert-success" role="status">
          <Icon name="check" size={18} />
          <span>
            Welcome, <strong>{form.fullName.trim()}</strong>.{" "}
            {kind === "teacher" && "After logging in, add your qualifications and certificates on your profile, then join an organization."}
            {kind === "student" && "After logging in, enter the code you received from your organization or tutor."}
            {kind === "tutor" && "After logging in you will find the invite code of your group on the Groups page."}
          </span>
        </div>
        <Link to="/login" className="btn btn-primary btn-block">Go to login</Link>
      </AuthShell>
    );
  }

  return (
    <AuthShell
      title={copy.title}
      subtitle={copy.subtitle}
      footer={<>Already have an account? <Link to="/login">Log in</Link> · <Link to="/register">Other sign-up options</Link></>}
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <form onSubmit={handleSubmit} noValidate>
        <div className="field">
          <label htmlFor="p-name">Full name</label>
          <input id="p-name" value={form.fullName} onChange={set("fullName")} autoComplete="name" autoFocus />
        </div>
        <div className="field">
          <label htmlFor="p-email">Email</label>
          <input id="p-email" type="email" value={form.email} onChange={set("email")} autoComplete="email" />
        </div>
        {kind === "tutor" && (
          <div className="field">
            <label htmlFor="p-group">Name of your first group</label>
            <input id="p-group" value={form.groupName} onChange={set("groupName")} placeholder="e.g. Maths class 10, evening batch" />
          </div>
        )}
        <div className="field">
          <label htmlFor="p-username">Username for login</label>
          <input id="p-username" value={form.username} onChange={set("username")} autoComplete="username" />
        </div>
        <div className="field-row">
          <div className="field">
            <label htmlFor="p-password">Password</label>
            <div className="input-with-button">
              <input id="p-password" type={showPassword ? "text" : "password"} value={form.password} onChange={set("password")} autoComplete="new-password" placeholder="Letters and numbers, 8+" />
              <button type="button" className="icon-btn" onClick={() => setShowPassword((v) => !v)} aria-label={showPassword ? "Hide password" : "Show password"}>
                <Icon name={showPassword ? "eyeOff" : "eye"} size={18} />
              </button>
            </div>
          </div>
          <div className="field">
            <label htmlFor="p-confirm">Confirm password</label>
            <input id="p-confirm" type={showPassword ? "text" : "password"} value={form.confirm} onChange={set("confirm")} autoComplete="new-password" />
          </div>
        </div>
        <button type="submit" className="btn btn-primary btn-block btn-lg" disabled={loading}>
          {loading ? <><Spinner small /> Creating...</> : "Create account"}
        </button>
      </form>
    </AuthShell>
  );
}

export default RegisterPerson;
