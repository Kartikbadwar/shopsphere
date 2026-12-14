import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errMsg } from '../api';
import { useToast } from '../toast.jsx';
import ProductImage from '../components/ProductImage.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import useCountdown, { clock } from '../components/useCountdown.js';
import { fmtDate, money } from '../utils.js';

function Countdown({ deadline }) {
  const left = useCountdown(deadline);
  return left <= 0
    ? <span className="error-text small-text">Payment window expired</span>
    : <span className="warn-text small-text">Pay within {clock(left)}</span>;
}

export default function Orders() {
  const toast = useToast();
  const [data, setData] = useState(null);
  const [page, setPage] = useState(0);

  const load = () => api.get('/api/orders', { params: { page, size: 10 } }).then((r) => setData(r.data)).catch((e) => toast.error(errMsg(e)));
  useEffect(() => { load(); }, [page]); // eslint-disable-line react-hooks/exhaustive-deps

  const cancel = async (o) => {
    try { await api.post(`/api/orders/${o.id}/cancel`); toast.info(`Order #${o.id} cancelled`); load(); }
    catch (e) { toast.error(errMsg(e)); }
  };

  if (!data) return <div className="skeleton-card tall" />;

  return (
    <>
      <h1 className="page-title">My orders</h1>
      {data.content.length === 0 && (
        <div className="empty card">
          <div className="empty-icon">📦</div>
          <h2>No orders yet</h2>
          <p className="muted">When you place an order it will show up here.</p>
          <Link className="btn" to="/">Start shopping</Link>
        </div>
      )}
      {data.content.map((o) => (
        <div className="card order-card" key={o.id}>
          <div className="row between">
            <div>
              <strong>Order #{o.id}</strong>
              <div className="muted small-text">{fmtDate(o.createdAt)}</div>
            </div>
            <StatusBadge status={o.status} />
          </div>
          <div className="order-thumbs">
            {o.items.map((i) => (
              <Link to={`/products/${i.productId}`} key={i.productId} className="thumb" title={`${i.productName} × ${i.quantity}`}>
                <ProductImage src={i.imageUrl} alt={i.productName} />
                {i.quantity > 1 && <span className="thumb-qty">×{i.quantity}</span>}
              </Link>
            ))}
            <span className="muted order-names">{o.items.map((i) => i.productName).join(', ')}</span>
          </div>
          <div className="row between">
            <strong>{money(o.totalAmount)}</strong>
            <div className="row">
              {o.status === 'PENDING_PAYMENT' && (
                <>
                  <Countdown deadline={o.paymentDeadline} />
                  <Link className="btn small" to={`/pay/${o.id}`}>Pay now</Link>
                  <button className="btn small ghost" onClick={() => cancel(o)}>Cancel</button>
                </>
              )}
              <Link className="btn small secondary" to={`/orders/${o.id}`}>View details</Link>
            </div>
          </div>
        </div>
      ))}
      {data.totalPages > 1 && (
        <div className="pager">
          <button className="btn secondary small" disabled={page === 0} onClick={() => setPage(page - 1)}>← Previous</button>
          <span>Page {data.page + 1} of {data.totalPages}</span>
          <button className="btn secondary small" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Next →</button>
        </div>
      )}
    </>
  );
}
