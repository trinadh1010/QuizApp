import { useState } from "react";
import { Link } from "react-router-dom";
import { registerOrganization } from "../api/services";
import { ORG_TYPES } from "../utils/format";
import Icon from "../components/Icon";
import { Spinner } from "../components/Feedback";
import AuthShell from "./AuthShell";

const MAX_BYTES = 5 * 1024 * 1024;
const ALLOWED = ["application/pdf", "image/png", "image/jpeg"];

const EMPTY = {
  organizationName: "",
  organizationType: "COLLEGE",
  officialEmail: "",
  contactNumber: "",
  address: "",
  adminFullName: "",
  adminDesignation: "",
  adminUsername: "",
  adminPassword: "",
  confirm: "",
};

function FileField({ id, label, required, file, onChange, hint }) {
  return (
    <div className="field">
      <label htmlFor={id}>{label}{required ? "" : " (optional)"}</label>
      <input id={id} type="file" accept=".pdf,.png,.jpg,.jpeg" onChange={(e) => onChange(e.target.files[0] || null)} />
      {hint && <p className="hint">{hint}</p>}
      {file && <p className="hint">Selected: {file.name} ({Math.max(1, Math.round(file.size / 1024))} KB)</p>}
    </div>
  );
}

function RegisterOrganization() {
  const [form, setForm] = useState(EMPTY);
  const [files, setFiles] = useState({ idProof: null, authorizationLetter: null, organizationCertificate: null, otherDocument: null });
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [submitted, setSubmitted] = useState(false);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));
  const setFile = (key) => (file) => setFiles((f) => ({ ...f, [key]: file }));

  function validate() {
    if (form.organizationName.trim().length < 2) return "Please enter the organization name.";
    if (!/^\S+@\S+\.\S+$/.test(form.officialEmail.trim())) return "Please enter a valid official email address.";
    if (!/^[0-9+()\-\s]{7,20}$/.test(form.contactNumber.trim())) return "Please enter a valid contact number.";
    if (form.address.trim().length < 5) return "Please enter the organization address.";
    if (!form.adminFullName.trim()) return "Please enter the administrator's full name.";
    if (!form.adminDesignation.trim()) return "Please enter the administrator's designation, for example Principal.";
    if (!/^[A-Za-z0-9._-]{3,50}$/.test(form.adminUsername.trim()))
      return "Username must be 3 to 50 characters: letters, numbers, dot, underscore or hyphen.";
    if (!/^(?=.*[A-Za-z])(?=.*\d).{8,100}$/.test(form.adminPassword))
      return "Password must be 8 to 100 characters and contain letters and numbers.";
    if (form.adminPassword !== form.confirm) return "Passwords do not match.";
    if (!files.idProof) return "Please attach an ID proof of the administrator.";
    if (!files.authorizationLetter) return "Please attach a letter showing you may represent the organization.";
    for (const file of Object.values(files)) {
      if (!file) continue;
      if (!ALLOWED.includes(file.type)) return `"${file.name}" must be a PDF, PNG or JPG file.`;
      if (file.size > MAX_BYTES) return `"${file.name}" is larger than 5 MB.`;
    }
    return "";
  }

  async function handleSubmit(e) {
    e.preventDefault();
    const problem = validate();
    if (problem) {
      setError(problem);
      window.scrollTo({ top: 0, behavior: "smooth" });
      return;
    }
    setError("");
    setLoading(true);

    const data = new FormData();
    data.append("organizationName", form.organizationName.trim());
    data.append("organizationType", form.organizationType);
    data.append("officialEmail", form.officialEmail.trim());
    data.append("contactNumber", form.contactNumber.trim());
    data.append("address", form.address.trim());
    data.append("adminFullName", form.adminFullName.trim());
    data.append("adminDesignation", form.adminDesignation.trim());
    data.append("adminUsername", form.adminUsername.trim());
    data.append("adminPassword", form.adminPassword);
    Object.entries(files).forEach(([key, file]) => file && data.append(key, file));

    try {
      await registerOrganization(data);
      setSubmitted(true);
    } catch (err) {
      setError(err.message);
      window.scrollTo({ top: 0, behavior: "smooth" });
    } finally {
      setLoading(false);
    }
  }

  if (submitted) {
    return (
      <AuthShell title="Registration submitted" subtitle="Thank you. Your request is now waiting for review." footer={<Link to="/">Back to home</Link>}>
        <div className="alert alert-success" role="status">
          <Icon name="check" size={18} />
          <span>
            The platform administrator will check your organization details and documents.
            You can log in as <strong>{form.adminUsername.trim()}</strong> after the request is approved.
            If you try earlier, the login page will tell you the current status.
          </span>
        </div>
        <Link to="/login" className="btn btn-primary btn-block">Go to login</Link>
      </AuthShell>
    );
  }

  return (
    <AuthShell
      title="Register your organization"
      subtitle="For the owner or principal of a college, school, company or institute. The platform administrator reviews every request before it is activated."
      footer={<>Already approved? <Link to="/login">Log in</Link> · <Link to="/register">Other sign-up options</Link></>}
    >
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}

      <form onSubmit={handleSubmit} noValidate>
        <h3 className="form-section">Organization</h3>
        <div className="field">
          <label htmlFor="org-name">Organization name</label>
          <input id="org-name" value={form.organizationName} onChange={set("organizationName")} placeholder="e.g. Sunrise College" autoFocus />
        </div>
        <div className="field-row">
          <div className="field">
            <label htmlFor="org-type">Type</label>
            <select id="org-type" value={form.organizationType} onChange={set("organizationType")}>
              {ORG_TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
            </select>
          </div>
          <div className="field">
            <label htmlFor="org-phone">Contact number</label>
            <input id="org-phone" type="tel" value={form.contactNumber} onChange={set("contactNumber")} placeholder="+91 98765 43210" />
          </div>
        </div>
        <div className="field">
          <label htmlFor="org-email">Official email</label>
          <input id="org-email" type="email" value={form.officialEmail} onChange={set("officialEmail")} placeholder="office@yourorganization.edu" />
        </div>
        <div className="field">
          <label htmlFor="org-address">Address</label>
          <textarea id="org-address" rows={2} value={form.address} onChange={set("address")} />
        </div>

        <h3 className="form-section">Organization owner (for example the principal)</h3>
        <div className="field-row">
          <div className="field">
            <label htmlFor="adm-name">Full name</label>
            <input id="adm-name" value={form.adminFullName} onChange={set("adminFullName")} autoComplete="name" />
          </div>
          <div className="field">
            <label htmlFor="adm-designation">Designation</label>
            <input id="adm-designation" value={form.adminDesignation} onChange={set("adminDesignation")} placeholder="Principal" />
          </div>
        </div>
        <div className="field">
          <label htmlFor="adm-username">Username for login</label>
          <input id="adm-username" value={form.adminUsername} onChange={set("adminUsername")} autoComplete="username" />
        </div>
        <div className="field-row">
          <div className="field">
            <label htmlFor="adm-password">Password</label>
            <div className="input-with-button">
              <input id="adm-password" type={showPassword ? "text" : "password"} value={form.adminPassword} onChange={set("adminPassword")} autoComplete="new-password" placeholder="Letters and numbers, 8+" />
              <button type="button" className="icon-btn" onClick={() => setShowPassword((v) => !v)} aria-label={showPassword ? "Hide password" : "Show password"}>
                <Icon name={showPassword ? "eyeOff" : "eye"} size={18} />
              </button>
            </div>
          </div>
          <div className="field">
            <label htmlFor="adm-confirm">Confirm password</label>
            <input id="adm-confirm" type={showPassword ? "text" : "password"} value={form.confirm} onChange={set("confirm")} autoComplete="new-password" />
          </div>
        </div>

        <h3 className="form-section">Documents for review</h3>
        <p className="hint form-note">
          Only the platform administrator can open these files. Uploading a document does not verify anyone
          by itself: a person reviews it before approving. Accepted: PDF, PNG or JPG, up to 5 MB each.
        </p>
        <FileField id="doc-id" label="Administrator ID proof" required file={files.idProof} onChange={setFile("idProof")} />
        <FileField id="doc-auth" label="Authorization letter" required file={files.authorizationLetter} onChange={setFile("authorizationLetter")} hint="A letter on the organization's letterhead stating you may represent it." />
        <FileField id="doc-cert" label="Organization registration certificate" file={files.organizationCertificate} onChange={setFile("organizationCertificate")} />
        <FileField id="doc-other" label="Other supporting document" file={files.otherDocument} onChange={setFile("otherDocument")} />

        <button type="submit" className="btn btn-primary btn-block btn-lg" disabled={loading}>
          {loading ? <><Spinner small /> Submitting...</> : "Submit for review"}
        </button>
      </form>
    </AuthShell>
  );
}

export default RegisterOrganization;
