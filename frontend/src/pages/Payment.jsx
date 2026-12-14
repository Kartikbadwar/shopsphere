import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import api, { errMsg } from '../api';
import { useToast } from '../toast.jsx';
import ProductImage from '../components/ProductImage.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import useCountdown, { clock } from '../components/useCountdown.js';
import { Steps } from './Checkout.jsx';
import { money, uuid } from '../utils.js';

const BANKS = ['State Bank of India', 'HDFC Bank', 'ICICI Bank', 'Axis Bank', 'Kotak Mahindra Bank', 'Punjab National Bank'];
const METHODS = [
  { id: 'CARD', label: '💳 Card' },
  { id: 'UPI', label: '📱 UPI' },
  { id: 'NETBANKING', label: '🏦 Net banking' },
];

export default function Payment() {
  const { id } = useParams();
  const navigate = useNavigate();
  const toast = useToast();
  const [order, setOrder] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    api.get(`/api/orders/${id}`).then((r) => setOrder(r.data)).catch((e) => setError(errMsg(e)));
  }, [id]);

  if (error) return <div className="empty card"><p className="error-text">{error}</p><Link className="btn" to="/orders">My orders</Link></div>;
  if (!order) return <div className="skeleton-card tall" />;

  if (order.status !== 'PENDING_PAYMENT') {
    return (
      <div className="empty card">
        <h2>Order #{order.id}</h2>
        <StatusBadge status={order.status} />
        <p className="muted">This order is no longer waiting for payment.</p>
        <Link className="btn" to={`/orders/${order.id}`}>View order</Link>
      </div>
    );
  }
  return <PayForm order={order} navigate={navigate} toast={toast} />;
}

function PayForm({ order, navigate, toast }) {
  const left = useCountdown(order.paymentDeadline);
  const expired = left <= 0;
  const [method, setMethod] = useState('CARD');
  const [card, setCard] = useState({ number: '', name: '', expiry: '', cvv: '' });
  const [upi, setUpi] = useState('');
  const [bank, setBank] = useState(BANKS[0]);
  const [decline, setDecline] = useState(false);
  const [busy, setBusy] = useState(false);
  // One idempotency key per payment attempt: a network retry reuses it, so the customer is never charged twice.
  const key = useRef(uuid());

  const fmtNumber = (v) => v.replace(/\D/g, '').slice(0, 16).replace(/(.{4})/g, '$1 ').trim();
  const fmtExpiry = (v) => {
    const d = v.replace(/\D/g, '').slice(0, 4);
    return d.length > 2 ? `${d.slice(0, 2)}/${d.slice(2)}` : d;
  };

  const validate = () => {
    if (method === 'CARD') {
      if (card.number.replace(/\s/g, '').length !== 16) return 'Enter a 16-digit card number';
      if (!card.name.trim()) return 'Enter the name on the card';
      if (!/^(0[1-9]|1[0-2])\/\d{2}$/.test(card.expiry)) return 'Enter expiry as MM/YY';
      if (!/^\d{3,4}$/.test(card.cvv)) return 'Enter a valid CVV';
    }
    if (method === 'UPI' && !/^[\w.-]{2,}@[a-zA-Z]{2,}$/.test(upi)) return 'Enter a valid UPI ID, e.g. name@bank';
    return null;
  };

  const pay = async (e) => {
    e.preventDefault();
    const problem = validate();
    if (problem) return toast.error(problem);
    setBusy(true);
    try {
      // only the method, idempotency key and demo flag are sent: card details never leave the browser
      const { data } = await api.post(`/api/orders/${order.id}/pay`, {
        method, idempotencyKey: key.current, simulateFailure: decline,
      });
      if (data.status === 'SUCCESS') {
        navigate(`/orders/${order.id}`, { replace: true, state: { justPaid: true, transactionId: data.transactionId } });
      } else {
        key.current = uuid(); // a new attempt needs a new key
        toast.error('Payment declined. Your order is still reserved, please try again.');
      }
    } catch (err) {
      toast.error(errMsg(err));
    } finally {
      setBusy(false);
    }
  };

  const cancel = async () => {
    try {
      await api.post(`/api/orders/${order.id}/cancel`);
      toast.info(`Order #${order.id} cancelled`);
      navigate('/orders');
    } catch (err) { toast.error(errMsg(err)); }
  };

  return (
    <>
      <h1 className="page-title">Payment</h1>
      <Steps current={2} />
      <div className="two-col">
        <form className="card" onSubmit={pay}>
          <div className={expired ? 'timer expired' : left < 60000 ? 'timer urgent' : 'timer'}>
            {expired ? 'Payment window expired. The order will be cancelled.' : `⏱ Complete payment within ${clock(left)}`}
          </div>

          <div className="tabs">
            {METHODS.map((m) => (
              <button type="button" key={m.id} className={method === m.id ? 'tab active' : 'tab'} onClick={() => setMethod(m.id)}>{m.label}</button>
            ))}
          </div>

          {method === 'CARD' && (
            <div className="form-grid">
              <label className="span-2">Card number
                <input inputMode="numeric" placeholder="1234 5678 9012 3456" value={card.number} autoComplete="cc-number"
                       onChange={(e) => setCard({ ...card, number: fmtNumber(e.target.value) })} />
              </label>
              <label className="span-2">Name on card
                <input placeholder="As printed on the card" value={card.name} autoComplete="cc-name"
                       onChange={(e) => setCard({ ...card, name: e.target.value })} />
              </label>
              <label>Expiry
                <input inputMode="numeric" placeholder="MM/YY" value={card.expiry} autoComplete="cc-exp"
                       onChange={(e) => setCard({ ...card, expiry: fmtExpiry(e.target.value) })} />
              </label>
              <label>CVV
                <input inputMode="numeric" type="password" placeholder="•••" maxLength={4} value={card.cvv} autoComplete="cc-csc"
                       onChange={(e) => setCard({ ...card, cvv: e.target.value.replace(/\D/g, '') })} />
              </label>
            </div>
          )}
          {method === 'UPI' && (
            <label className="field">UPI ID
              <input placeholder="yourname@bank" value={upi} onChange={(e) => setUpi(e.target.value)} />
            </label>
          )}
          {method === 'NETBANKING' && (
            <label className="field">Choose your bank
              <select value={bank} onChange={(e) => setBank(e.target.value)}>{BANKS.map((b) => <option key={b}>{b}</option>)}</select>
            </label>
          )}

          <label className="check demo-box">
            <input type="checkbox" checked={decline} onChange={(e) => setDecline(e.target.checked)} />
            Simulate a declined payment (demo only)
          </label>

          <button className="btn block" disabled={busy || expired}>{busy ? 'Processing...' : `Pay ${money(order.totalAmount)}`}</button>
          <button type="button" className="btn ghost block" onClick={cancel}>Cancel order</button>
          <p className="muted small-text">🔒 This is a demo. No real payment is made and card details are not sent to the server.</p>
        </form>

        <aside className="card summary">
          <h3>Order #{order.id}</h3>
          {order.items.map((i) => (
            <div className="mini-line" key={i.productId}>
              <div className="thumb small"><ProductImage src={i.imageUrl} alt={i.productName} /></div>
              <div><span>{i.productName}</span><br /><span className="muted small-text">Qty {i.quantity}</span></div>
              <strong>{money(i.unitPrice * i.quantity)}</strong>
            </div>
          ))}
          {order.discountAmount > 0 && (
            <div className="sum-row ok-text"><span>Coupon {order.couponCode}</span><span>− {money(order.discountAmount)}</span></div>
          )}
          <div className="sum-row total"><span>Amount to pay</span><span>{money(order.totalAmount)}</span></div>
          {order.shipping && (
            <div className="ship-box">
              <strong>Deliver to</strong>
              <p>{order.shipping.fullName}<br />{order.shipping.addressLine}<br />{order.shipping.city}, {order.shipping.state} {order.shipping.pincode}<br />📞 {order.shipping.phone}</p>
            </div>
          )}
        </aside>
      </div>
    </>
  );
}
