import { useState } from "react";
import { getOrgProfile, updateOrgProfile } from "../../api/services";
import { useToast } from "../../context/toast";
import { useAsync } from "../../utils/useAsync";
import { ORG_TYPES, statusInfo } from "../../utils/format";
import { ErrorState, PageHeader, PageLoader, Spinner } from "../../components/Feedback";
import Icon from "../../components/Icon";

function ProfileForm({ organization, onSaved }) {
  const toast = useToast();
  const [form, setForm] = useState({
    name: organization.name || "",
    type: organization.type || "OTHER",
    officialEmail: organization.officialEmail || "",
    contactNumber: organization.contactNumber || "",
    address: organization.address || "",
  });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  async function submit(e) {
    e.preventDefault();
    if (!form.name.trim()) return setError("Please enter the organization name.");
    if (!/^\S+@\S+\.\S+$/.test(form.officialEmail.trim())) return setError("Please enter a valid official email.");
    if (!/^[0-9+()\-\s]{7,20}$/.test(form.contactNumber.trim())) return setError("Please enter a valid contact number.");
    if (!form.address.trim()) return setError("Please enter the address.");
    setSaving(true);
    setError("");
    try {
      const saved = await updateOrgProfile({ ...form, name: form.name.trim(), officialEmail: form.officialEmail.trim(), contactNumber: form.contactNumber.trim(), address: form.address.trim() });
      toast.success("Organization profile saved.");
      onSaved(saved);
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <form onSubmit={submit} noValidate>
      {error && <div className="alert alert-error" role="alert"><Icon name="alert" size={18} /> {error}</div>}
      <div className="field">
        <label htmlFor="p-name">Organization name</label>
        <input id="p-name" value={form.name} onChange={set("name")} />
      </div>
      <div className="field-row">
        <div className="field">
          <label htmlFor="p-type">Type</label>
          <select id="p-type" value={form.type} onChange={set("type")}>
            {ORG_TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
          </select>
        </div>
        <div className="field">
          <label htmlFor="p-phone">Contact number</label>
          <input id="p-phone" type="tel" value={form.contactNumber} onChange={set("contactNumber")} />
        </div>
      </div>
      <div className="field">
        <label htmlFor="p-email">Official email</label>
        <input id="p-email" type="email" value={form.officialEmail} onChange={set("officialEmail")} />
      </div>
      <div className="field">
        <label htmlFor="p-address">Address</label>
        <textarea id="p-address" rows={3} value={form.address} onChange={set("address")} />
      </div>
      <button className="btn btn-primary" type="submit" disabled={saving}>{saving && <Spinner small />} Save changes</button>
    </form>
  );
}

function OrganizationProfile() {
  const { data, loading, error, reload } = useAsync(getOrgProfile);
  if (loading && !data) return <PageLoader />;
  if (error) return <ErrorState message={error} onRetry={reload} />;

  const info = statusInfo(data.status);
  return (
    <>
      <PageHeader title="Organization profile" subtitle={`Organization ID ${data.orgCode || "-"}`} actions={<span className={`badge badge-${info.tone}`}>{info.label}</span>} />
      <section className="card">
        <ProfileForm organization={data} onSaved={reload} />
      </section>
    </>
  );
}

export default OrganizationProfile;
