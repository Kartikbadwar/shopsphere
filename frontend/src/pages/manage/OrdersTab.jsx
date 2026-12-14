import { useEffect, useState } from 'react';
import api, { errMsg } from '../../api';
import { useToast } from '../../toast.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { fmtDate, money } from '../../utils.js';

const NEXT = { CONFIRMED: 'SHIPPED', SHIPPED: 'DELIVERED' };

export default function OrdersTab() {
  const toast = useToast();
  const [data, setData] = useState(null);
  const [page, setPage] = useState(0);

  const load = () => api.get('/api/admin/orders', { params: { page, size: 15 } }).then((r) => setData(r.data)).catch((e) => toast.error(errMsg(e)));
  useEffect(() => { load(); }, [page]); // eslint-disable-line react-hooks/exhaustive-deps

  const advance = async (o) => {
    try {
      await api.patch(`/api/admin/orders/${o.id}/status`, null, { params: { status: NEXT[o.status] } });
      toast.success(`Order #${o.id} marked ${NEXT[o.status].toLowerCase()}`);
      load();
    } catch (err) { toast.error(errMsg(err)); }
  };

  if (!data) return <div className="skeleton-card tall" />;

  return (
    <div className="card table-wrap">
      <h3>All orders</h3>
      <table>
        <thead><tr><th>Order</th><th>Customer</th><th>Items</th><th>Total</th><th>Status</th><th>Placed</th><th /></tr></thead>
        <tbody>
          {data.content.map((o) => (
            <tr key={o.id}>
              <td>#{o.id}</td>
              <td>{o.shipping?.fullName || '-'}<br /><span className="muted small-text">{o.customerEmail}</span></td>
              <td>{o.items.reduce((s, i) => s + i.quantity, 0)}</td>
              <td>{money(o.totalAmount)}</td>
              <td><StatusBadge status={o.status} /></td>
              <td className="small-text">{fmtDate(o.createdAt)}</td>
              <td>{NEXT[o.status] && <button className="btn small" onClick={() => advance(o)}>Mark {NEXT[o.status].toLowerCase()}</button>}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {data.content.length === 0 && <p className="muted">No orders yet.</p>}
      {data.totalPages > 1 && (
        <div className="pager">
          <button className="btn secondary small" disabled={page === 0} onClick={() => setPage(page - 1)}>← Previous</button>
          <span>Page {data.page + 1} of {data.totalPages}</span>
          <button className="btn secondary small" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Next →</button>
        </div>
      )}
    </div>
  );
}
