import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import api, { errMsg } from '../api';
import { useToast } from '../toast.jsx';
import ProductImage from '../components/ProductImage.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import OrderTimeline from '../components/OrderTimeline.jsx';
import { Steps } from './Checkout.jsx';
import { fmtDate, money } from '../utils.js';

export default function OrderDetail() {
  const { id } = useParams();
  const { state } = useLocation();
  const toast = useToast();
  const [order, setOrder] = useState(null);
  const [error, setError] = useState(null);

  const load = useCallback(() => api.get(`/api/orders/${id}`).then((r) => setOrder(r.data)).catch((e) => setError(errMsg(e))), [id]);
  useEffect(() => { load(); }, [load]);

  const cancel = async () => {
    try { await api.post(`/api/orders/${id}/cancel`); toast.info('Order cancelled'); load(); }
    catch (e) { toast.error(errMsg(e)); }
  };

  if (error) return <div className="empty card"><p className="error-text">{error}</p><Link className="btn" to="/orders">My orders</Link></div>;
  if (!order) return <div className="skeleton-card tall" />;

  return (
    <>
      {state?.justPaid && (
        <div className="success-banner">
          <div className="check">✓</div>
          <div>
            <h2>Payment successful. Your order is confirmed!</h2>
            <p>Order #{order.id} · Transaction {state.transactionId}</p>
          </div>
        </div>
      )}
      {state?.justPaid && <Steps current={3} />}

      <div className="row between">
        <h1 className="page-title">Order #{order.id}</h1>
        <StatusBadge status={order.status} />
      </div>
      <p className="muted">Placed on {fmtDate(order.createdAt)}</p>

      <div className="card"><OrderTimeline status={order.status} /></div>

      <div className="two-col">
        <div className="card list">
          <h3>Items</h3>
          {order.items.map((i) => (
            <div className="line" key={i.productId}>
              <Link to={`/products/${i.productId}`} className="thumb"><ProductImage src={i.imageUrl} alt={i.productName} /></Link>
              <div className="line-main">
                <Link to={`/products/${i.productId}`} className="line-name">{i.productName}</Link>
                <span className="muted">{money(i.unitPrice)} × {i.quantity}</span>
              </div>
              <div className="line-side"><strong>{money(i.unitPrice * i.quantity)}</strong></div>
            </div>
          ))}
          {order.discountAmount > 0 && (
            <>
              <div className="sum-row"><span>Subtotal</span><span>{money(order.totalAmount + order.discountAmount)}</span></div>
              <div className="sum-row ok-text"><span>Coupon {order.couponCode}</span><span>− {money(order.discountAmount)}</span></div>
            </>
          )}
          <div className="sum-row total"><span>Total paid / payable</span><span>{money(order.totalAmount)}</span></div>
        </div>

        <aside className="card summary">
          <h3>Delivery address</h3>
          {order.shipping ? (
            <p>{order.shipping.fullName}<br />{order.shipping.addressLine}<br />{order.shipping.city}, {order.shipping.state} {order.shipping.pincode}<br />📞 {order.shipping.phone}</p>
          ) : <p className="muted">Not recorded for this order.</p>}
          {order.status === 'PENDING_PAYMENT' && (
            <>
              <Link className="btn block" to={`/pay/${order.id}`}>Pay now</Link>
              <button className="btn ghost block" onClick={cancel}>Cancel order</button>
            </>
          )}
          <Link className="btn secondary block" to="/orders">Back to my orders</Link>
        </aside>
      </div>
    </>
  );
}
