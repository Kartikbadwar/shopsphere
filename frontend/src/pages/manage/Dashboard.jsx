import { useEffect, useState } from 'react';
import api, { errMsg } from '../../api';
import { STATUS_LABEL, money } from '../../utils.js';
import Message from '../../components/Message.jsx';

export default function Dashboard() {
  const [stats, setStats] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => { api.get('/api/admin/stats').then((r) => setStats(r.data)).catch((e) => setError(errMsg(e))); }, []);

  if (error) return <Message msg={{ type: 'error', text: error }} />;
  if (!stats) return <div className="skeleton-card tall" />;

  const maxOrders = Math.max(1, ...Object.values(stats.ordersByStatus));

  return (
    <>
      <div className="stats">
        <div className="stat"><span>💰</span><div><strong>{money(stats.revenue)}</strong><small>Revenue (paid orders)</small></div></div>
        <div className="stat"><span>🧾</span><div><strong>{stats.totalOrders}</strong><small>Total orders</small></div></div>
        <div className="stat"><span>📦</span><div><strong>{stats.totalProducts}</strong><small>Active products</small></div></div>
        <div className="stat"><span>👥</span><div><strong>{stats.totalUsers}</strong><small>Registered users</small></div></div>
      </div>

      <div className="two-col even">
        <div className="card">
          <h3>Orders by status</h3>
          {Object.entries(stats.ordersByStatus).map(([status, n]) => (
            <div className="bar-row" key={status}>
              <span>{STATUS_LABEL[status]}</span>
              <div className="bar"><div className={`bar-fill ${status}`} style={{ width: `${(n / maxOrders) * 100}%` }} /></div>
              <strong>{n}</strong>
            </div>
          ))}
        </div>

        <div className="card">
          <h3>Low stock (under 10 units)</h3>
          {stats.lowStock.length === 0 ? <p className="muted">All products are well stocked. 🎉</p> : (
            <table>
              <thead><tr><th>Product</th><th>Stock</th></tr></thead>
              <tbody>
                {stats.lowStock.map((p) => (
                  <tr key={p.id}><td>{p.name}</td><td className={p.stock === 0 ? 'error-text' : 'warn-text'}><strong>{p.stock}</strong></td></tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </>
  );
}
