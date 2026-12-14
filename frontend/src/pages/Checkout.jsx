import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api, { errMsg } from '../api';
import { useCart } from '../cart.jsx';
import { useToast } from '../toast.jsx';
import ProductImage from '../components/ProductImage.jsx';
import { money } from '../utils.js';

const blank = { fullName: '', phone: '', addressLine: '', city: '', state: '', pincode: '' };
const STATES = ['Andhra Pradesh', 'Assam', 'Bihar', 'Delhi', 'Goa', 'Gujarat', 'Haryana', 'Karnataka', 'Kerala',
  'Madhya Pradesh', 'Maharashtra', 'Odisha', 'Punjab', 'Rajasthan', 'Tamil Nadu', 'Telangana', 'Uttar Pradesh',
  'West Bengal', 'Other'];

export default function Checkout() {
  const navigate = useNavigate();
  const toast = useToast();
  const { refresh } = useCart();
  const [cart, setCart] = useState(null);
  const [form, setForm] = useState(() => {
    try { return { ...blank, ...JSON.parse(localStorage.getItem('shippingAddress')) }; } catch { return blank; }
  });
  const [busy, setBusy] = useState(false);
  const [code, setCode] = useState('');
  const [applied, setApplied] = useState(null); // quote from the server
  const [applying, setApplying] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  useEffect(() => {
    api.get('/api/cart').then((r) => setCart(r.data)).catch((e) => toast.error(errMsg(e)));
  }, [toast]);

  const applyCoupon = async () => {
    if (!code.trim()) return;
    setApplying(true);
    try {
      const { data } = await api.post('/api/coupons/validate', { code: code.trim() });
      setApplied(data);
      toast.success(`${data.code} applied. You save ${money(data.discount)}`);
    } catch (err) {
      setApplied(null);
      toast.error(errMsg(err));
    } finally {
      setApplying(false);
    }
  };
  const removeCoupon = () => { setApplied(null); setCode(''); };

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const { data: order } = await api.post('/api/orders', { ...form, couponCode: applied?.code });
      localStorage.setItem('shippingAddress', JSON.stringify(form)); // remember for next time
      await refresh();
      toast.success('Order placed! Complete the payment to confirm it.');
      navigate(`/pay/${order.id}`, { replace: true });
    } catch (err) {
      toast.error(errMsg(err));
    } finally {
      setBusy(false);
    }
  };

  if (!cart) return <div className="skeleton-card tall" />;
  if (cart.items.length === 0) {
    return (
      <div className="empty card">
        <div className="empty-icon">🛒</div>
        <h2>Nothing to check out</h2>
        <Link className="btn" to="/">Browse products</Link>
      </div>
    );
  }

  return (
    <>
      <h1 className="page-title">Checkout</h1>
      <Steps current={1} />
      <div className="two-col">
        <form className="card form-grid" onSubmit={submit}>
          <h3 className="span-2">Delivery address</h3>
          <label>Full name<input required maxLength={100} value={form.fullName} onChange={set('fullName')} autoComplete="name" /></label>
          <label>Phone number<input required inputMode="tel" pattern="[0-9+\- ]{8,15}" title="8 to 15 digits" value={form.phone} onChange={set('phone')} autoComplete="tel" /></label>
          <label className="span-2">Address<textarea required maxLength={300} placeholder="House no., street, area" value={form.addressLine} onChange={set('addressLine')} /></label>
          <label>City<input required maxLength={100} value={form.city} onChange={set('city')} autoComplete="address-level2" /></label>
          <label>State
            <select required value={form.state} onChange={set('state')}>
              <option value="">Select state</option>
              {STATES.map((s) => <option key={s}>{s}</option>)}
            </select>
          </label>
          <label>Pincode<input required inputMode="numeric" pattern="[0-9]{6}" title="6-digit pincode" maxLength={6} value={form.pincode} onChange={set('pincode')} autoComplete="postal-code" /></label>
          <div className="span-2">
            <button className="btn block" disabled={busy}>{busy ? 'Placing order...' : 'Place order & continue to payment'}</button>
            <p className="muted small-text">Your items are reserved for the payment window. Unpaid orders are cancelled automatically.</p>
          </div>
        </form>

        <aside className="card summary">
          <h3>Your order</h3>
          {cart.items.map((i) => (
            <div className="mini-line" key={i.productId}>
              <div className="thumb small"><ProductImage src={i.imageUrl} alt={i.name} /></div>
              <div><span>{i.name}</span><br /><span className="muted small-text">Qty {i.quantity}</span></div>
              <strong>{money(i.subtotal)}</strong>
            </div>
          ))}
          <div className="coupon-box">
            {applied ? (
              <div className="coupon-applied">
                <span>🎟️ <strong>{applied.code}</strong> applied<br /><span className="muted small-text">{applied.description}</span></span>
                <button type="button" className="link-btn danger-text" onClick={removeCoupon}>Remove</button>
              </div>
            ) : (
              <>
                <div className="row nowrap">
                  <input placeholder="Coupon code" value={code} maxLength={30} aria-label="Coupon code"
                         onChange={(e) => setCode(e.target.value.toUpperCase())}
                         onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); applyCoupon(); } }} />
                  <button type="button" className="btn small secondary" disabled={applying || !code.trim()} onClick={applyCoupon}>{applying ? '...' : 'Apply'}</button>
                </div>
                <span className="muted small-text">Try WELCOME10 or FLAT200</span>
              </>
            )}
          </div>
          <div className="sum-row"><span>Subtotal</span><span>{money(cart.total)}</span></div>
          {applied && <div className="sum-row ok-text"><span>Discount ({applied.code})</span><span>− {money(applied.discount)}</span></div>}
          <div className="sum-row"><span>Delivery</span><span className="ok-text">Free</span></div>
          <div className="sum-row total"><span>Total</span><span>{money(applied ? applied.total : cart.total)}</span></div>
        </aside>
      </div>
    </>
  );
}

export function Steps({ current }) {
  const steps = ['Cart', 'Address', 'Payment', 'Done'];
  return (
    <ol className="steps">
      {steps.map((s, i) => (
        <li key={s} className={i < current ? 'done' : i === current ? 'current' : ''}>
          <span>{i < current ? '✓' : i + 1}</span>{s}
        </li>
      ))}
    </ol>
  );
}
