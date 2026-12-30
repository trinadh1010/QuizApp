import { useState } from "react";
import { deleteMyDocument, downloadMyDocument, getMyProfile, saveMyProfile, uploadMyDocument } from "../../api/services";
import { useToast } from "../../context/toast";
import { useAsync } from "../../utils/useAsync";
import { DOC_TYPES, docTypeLabel, formatDate, saveBlob } from "../../utils/format";
import { ErrorState, PageHeader, PageLoader, Spinner } from "../../components/Feedback";
import { ConfirmDialog } from "../../components/Modal";
import Icon from "../../components/Icon";

const MAX_BYTES = 5 * 1024 * 1024;
const ALLOWED = ["application/pdf", "image/png", "image/jpeg"];

/** A teacher's professional profile and certificates. Owners see this when the teacher applies. */
function ProfileEditor({ initial }) {
  const toast = useToast();

  const [form, setForm] = useState({
    qualification: initial.qualification || "",
    experienceYears: initial.experienceYears ?? "",
    subjects: initial.subjects || "",
    bio: initial.bio || "",
    phone: initial.phone || "",
  });
  const [saving, setSaving] = useState(false);
  const [upload, setUpload] = useState({ type: "CERTIFICATE", title: "", file: null });
  const [uploading, setUploading] = useState(false);
  const [toDelete, setToDelete] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const [docs, setDocs] = useState(initial.documents || []);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  async function save(e) {
    e.preventDefault();
    setSaving(true);
    try {
      await saveMyProfile({
        qualification: form.qualification,
        experienceYears: form.experienceYears === "" ? null : Number(form.experienceYears),
        subjects: form.subjects,
        bio: form.bio,
        phone: form.phone,
      });
      toast.success("Profile saved.");
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  }

  async function addDocument(e) {
    e.preventDefault();
    const { file } = upload;
    if (!file) return toast.error("Choose a file first.");
    if (!ALLOWED.includes(file.type)) return toast.error("The file must be a PDF, PNG or JPG.");
    if (file.size > MAX_BYTES) return toast.error("The file is larger than 5 MB.");
    const body = new FormData();
    body.append("file", file);
    body.append("type", upload.type);
    body.append("title", upload.title.trim());
    setUploading(true);
    try {
      const updated = await uploadMyDocument(body);
      setDocs(updated.documents);
      setUpload({ type: "CERTIFICATE", title: "", file: null });
      e.target.reset();
      toast.success("Document uploaded.");
    } catch (err) {
      toast.error(err.message);
    } finally {
      setUploading(false);
    }
  }

  async function download(doc) {
    try {
      saveBlob(await downloadMyDocument(doc.id), doc.fileName);
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function confirmDelete() {
    setDeleting(true);
    try {
      const updated = await deleteMyDocument(toDelete.id);
      setDocs(updated.documents);
      setToDelete(null);
      toast.success("Document deleted.");
    } catch (err) {
      toast.error(err.message);
      setToDelete(null);
    } finally {
      setDeleting(false);
    }
  }

  return (
    <>
      <PageHeader title="My profile" subtitle="Organizations read this, and open your certificates, when you ask to join or apply for a job." />

      <div className="two-col">
        <section className="card">
          <div className="card-head"><h2>Professional details</h2></div>
          <form onSubmit={save} noValidate>
            <div className="field">
              <label htmlFor="pf-qual">Highest qualification</label>
              <input id="pf-qual" value={form.qualification} onChange={set("qualification")} placeholder="e.g. M.Sc. Mathematics, B.Ed." maxLength={200} />
            </div>
            <div className="field-row">
              <div className="field">
                <label htmlFor="pf-exp">Years of experience</label>
                <input id="pf-exp" type="number" min="0" max="60" value={form.experienceYears} onChange={set("experienceYears")} />
              </div>
              <div className="field">
                <label htmlFor="pf-phone">Phone</label>
                <input id="pf-phone" type="tel" value={form.phone} onChange={set("phone")} placeholder="+91 98765 43210" />
              </div>
            </div>
            <div className="field">
              <label htmlFor="pf-subjects">Subjects you teach</label>
              <input id="pf-subjects" value={form.subjects} onChange={set("subjects")} placeholder="Mathematics, Physics" maxLength={200} />
            </div>
            <div className="field">
              <label htmlFor="pf-bio">About you</label>
              <textarea id="pf-bio" rows={4} value={form.bio} onChange={set("bio")} maxLength={1000} />
            </div>
            <button className="btn btn-primary" type="submit" disabled={saving}>{saving && <Spinner small />} Save profile</button>
          </form>
        </section>

        <section className="card">
          <div className="card-head"><h2>Certificates and documents</h2></div>
          <p className="hint form-note">PDF, PNG or JPG, up to 5 MB each. Only organizations you apply to can open them.</p>

          {docs.length === 0 ? (
            <p className="muted">No documents yet. Add at least one before you send a request.</p>
          ) : (
            <ul className="doc-list">
              {docs.map((d) => (
                <li key={d.id} className="doc-row">
                  <span><strong>{d.title || d.fileName}</strong><small className="muted"> {docTypeLabel(d.type)} · {formatDate(d.uploadedAt)}</small></span>
                  <span className="row-actions">
                    <button className="icon-btn" onClick={() => download(d)} aria-label={`Download ${d.title || d.fileName}`} title="Download"><Icon name="download" size={18} /></button>
                    <button className="icon-btn icon-btn-danger" onClick={() => setToDelete(d)} aria-label={`Delete ${d.title || d.fileName}`} title="Delete"><Icon name="trash" size={18} /></button>
                  </span>
                </li>
              ))}
            </ul>
          )}

          <form onSubmit={addDocument} className="upload-form" noValidate>
            <div className="field-row">
              <div className="field">
                <label htmlFor="up-type">Type</label>
                <select id="up-type" value={upload.type} onChange={(e) => setUpload((u) => ({ ...u, type: e.target.value }))}>
                  {DOC_TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
                </select>
              </div>
              <div className="field">
                <label htmlFor="up-title">Title (optional)</label>
                <input id="up-title" value={upload.title} onChange={(e) => setUpload((u) => ({ ...u, title: e.target.value }))} placeholder="e.g. B.Ed. certificate" maxLength={120} />
              </div>
            </div>
            <div className="field">
              <label htmlFor="up-file">File</label>
              <input id="up-file" type="file" accept=".pdf,.png,.jpg,.jpeg" onChange={(e) => setUpload((u) => ({ ...u, file: e.target.files[0] || null }))} />
            </div>
            <button className="btn btn-secondary" type="submit" disabled={uploading}>{uploading ? <Spinner small /> : <Icon name="plus" size={18} />} Upload document</button>
          </form>
        </section>
      </div>

      {toDelete && (
        <ConfirmDialog
          title="Delete document?"
          message={`"${toDelete.title || toDelete.fileName}" will be removed from your profile.`}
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

function Profile() {
  const { data, loading, error, reload } = useAsync(getMyProfile);
  if (loading && !data) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;
  return <ProfileEditor initial={data} />;
}

export default Profile;
