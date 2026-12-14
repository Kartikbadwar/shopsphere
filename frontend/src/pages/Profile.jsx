import { useEffect, useState } from 'react';
import api, { errMsg } from '../api';
import { useAuth } from '../auth.jsx';
import { useToast } from '../toast.jsx';
import { fmtDate } from '../utils.js';

export default function Profile() {
  const { applyAuth } = useAuth();
  const toast = useToast();
  const [profile, setProfile] = useState(null);
  const [name, setName] = useState('');
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '', confirm: '' });
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api.get('/api/me').then((r) => { setProfile(r.data); setName(r.data.name); }).catch((e) => toast.error(errMsg(e)));
  }, [toast]);

  const saveName = async (e) => {
    e.preventDefault();
    try { const { data } = await api.put('/api/me', { name }); setProfile(data); toast.success('Profile updated'); }
    catch (err) { toast.error(errMsg(err)); }
  };

  const changePassword = async (e) => {
    e.preventDefault();
    if (pw.newPassword !== pw.confirm) return toast.error('The new passwords do not match');
    setBusy(true);
    try {
      const { data } = await api.post('/api/me/password', { currentPassword: pw.currentPassword, newPassword: pw.newPassword });
      applyAuth(data); // new tokens: this browser stays signed in, other devices are signed out
      setPw({ currentPassword: '', newPassword: '', confirm: '' });
      toast.success('Password changed. Other devices were signed out.');
    } catch (err) { toast.error(errMsg(err)); }
    finally { setBusy(false); }
  };

  if (!profile) return <div className="skeleton-card tall" />;

  return (
    <>
      <h1 className="page-title">My account</h1>
      <div className="profile-head card">
        <div className="avatar big">{profile.name[0].toUpperCase()}</div>
        <div>
          <h2>{profile.name}</h2>
          <p className="muted">{profile.email} · <span className="tag">{profile.role}</span></p>
          <p className="muted small-text">Member since {fmtDate(profile.createdAt)}</p>
        </div>
      </div>

      <div className="two-col even">
        <form className="card form-grid" onSubmit={saveName}>
          <h3 className="span-2">Your details</h3>
          <label className="span-2">Full name<input required maxLength={100} value={name} onChange={(e) => setName(e.target.value)} /></label>
          <label className="span-2">Email<input value={profile.email} disabled /></label>
          <div className="span-2"><button className="btn" disabled={!name.trim() || name === profile.name}>Save changes</button></div>
        </form>

        <form className="card form-grid" onSubmit={changePassword}>
          <h3 className="span-2">Change password</h3>
          <label className="span-2">Current password
            <input type="password" required autoComplete="current-password" value={pw.currentPassword}
                   onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} /></label>
          <label className="span-2">New password
            <input type="password" required minLength={8} autoComplete="new-password" placeholder="At least 8 characters" value={pw.newPassword}
                   onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} /></label>
          <label className="span-2">Confirm new password
            <input type="password" required minLength={8} autoComplete="new-password" value={pw.confirm}
                   onChange={(e) => setPw({ ...pw, confirm: e.target.value })} /></label>
          <div className="span-2"><button className="btn" disabled={busy}>{busy ? 'Saving...' : 'Update password'}</button></div>
        </form>
      </div>
    </>
  );
}
