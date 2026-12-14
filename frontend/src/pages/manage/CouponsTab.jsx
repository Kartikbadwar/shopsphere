import { useEffect, useState } from 'react';
import api, { errMsg } from '../../api';
import { useToast } from '../../toast.jsx';
import { fmtDate } from '../../utils.js';

const blank = { code: '', type: 'PERCENT', value: '', minOrderAmount: '', maxDiscount: '', usageLimit: '', expiresAt: '' };

export default function CouponsTab() {
  const toast = useToast();
  const [coupons, setCoupons] = useState([]);
  const [form, setForm] = useState(blank);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const load = () => api.get('/api/admin/coupons').then((r) => setCoupons(r.data)).catch((e) => toast.error(errMsg(e)));
  useEffect(() => { load(); }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const create = async (e) => {
    e.preventDefault();
    const body = {
      code: form.code.trim(), type: form.type, value: Number(form.value),
      minOrderAmount: form.minOrderAmount === '' ? null : Number(form.minOrderAmount),
      maxDiscount: form.maxDiscount === '' ? null : Number(form.maxDiscount),
      usageLimit: form.usageLimit === '' ? null : Number(form.usageLimit),
      expiresAt: form.expiresAt ? new Date(form.expiresAt).toISOString() : null,
    };
    try { await api.post('/api/admin/coupons', body); toast.success(`Coupon ${body.code.toUpperCase()} created`); setForm(blank); load(); }
    catch (err) { toast.error(errMsg(err)); }
  };

  const toggle = async (c) => {
    try { await api.patch(`/api/admin/coupons/${c.id}/active`, null, { params: { value: !c.active } }); load(); }
    catch (err) { toast.error(errMsg(err)); }
  };

  return (
    <>
      <form className="card form-grid" onSubmit={create}>
        <h3 className="span-2">Create a coupon</h3>
        <label>Code<input required maxLength={30} placeholder="DIWALI20" value={form.code} onChange={set('code')} /></label>
        <label>Type
          <select value={form.type} onChange={set('type')}>
            <option value="PERCENT">Percentage (%)</option>
            <option value="FLAT">Flat amount (₹)</option>
          </select>
        </label>
        <label>{form.type === 'PERCENT' ? 'Percent off' : 'Rupees off'}
          <input type="number" step="0.01" min="0.01" max={form.type === 'PERCENT' ? 100 : undefined} required value={form.value} onChange={set('value')} /></label>
        <label>Minimum order (₹)<input type="number" min="0" placeholder="0" value={form.minOrderAmount} onChange={set('minOrderAmount')} /></label>
        <label>Maximum discount (₹)<input type="number" min="0.01" step="0.01" placeholder="No limit" value={form.maxDiscount} onChange={set('maxDiscount')} /></label>
        <label>Total uses allowed<input type="number" min="1" placeholder="Unlimited" value={form.usageLimit} onChange={set('usageLimit')} /></label>
        <label className="span-2">Expires on (optional)<input type="datetime-local" value={form.expiresAt} onChange={set('expiresAt')} /></label>
        <div className="span-2"><button className="btn">Create coupon</button></div>
      </form>

      <div className="card table-wrap">
        <h3>All coupons</h3>
        <table>
          <thead><tr><th>Code</th><th>Offer</th><th>Used</th><th>Expires</th><th>Status</th><th /></tr></thead>
          <tbody>
            {coupons.map((c) => (
              <tr key={c.id}>
                <td><strong>{c.code}</strong></td>
                <td>{c.description}</td>
                <td>{c.usedCount}{c.usageLimit ? ` / ${c.usageLimit}` : ''}</td>
                <td className="small-text">{c.expiresAt ? fmtDate(c.expiresAt) : 'Never'}</td>
                <td>{c.active ? <span className="ok-text">Active</span> : <span className="error-text">Off</span>}</td>
                <td><button className="btn small secondary" onClick={() => toggle(c)}>{c.active ? 'Disable' : 'Enable'}</button></td>
              </tr>
            ))}
          </tbody>
        </table>
        {coupons.length === 0 && <p className="muted">No coupons yet.</p>}
      </div>
    </>
  );
}
