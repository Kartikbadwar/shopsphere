import { useEffect, useState } from 'react';
import api, { errMsg } from '../../api';
import { useToast } from '../../toast.jsx';

export default function UsersTab() {
  const toast = useToast();
  const [data, setData] = useState(null);
  const [page, setPage] = useState(0);

  const load = () => api.get('/api/admin/users', { params: { page, size: 15 } }).then((r) => setData(r.data)).catch((e) => toast.error(errMsg(e)));
  useEffect(() => { load(); }, [page]); // eslint-disable-line react-hooks/exhaustive-deps

  const toggle = async (u) => {
    try {
      await api.patch(`/api/admin/users/${u.id}/enabled`, null, { params: { value: !u.enabled } });
      toast.success(`${u.email} ${u.enabled ? 'disabled' : 'enabled'}`);
      load();
    } catch (err) { toast.error(errMsg(err)); }
  };

  if (!data) return <div className="skeleton-card tall" />;

  return (
    <div className="card table-wrap">
      <h3>Users</h3>
      <table>
        <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th /></tr></thead>
        <tbody>
          {data.content.map((u) => (
            <tr key={u.id}>
              <td>{u.name}</td><td>{u.email}</td>
              <td><span className="tag">{u.role}</span></td>
              <td>{u.enabled ? <span className="ok-text">Active</span> : <span className="error-text">Disabled</span>}</td>
              <td>{u.role !== 'ADMIN' && (
                <button className={u.enabled ? 'btn small danger' : 'btn small'} onClick={() => toggle(u)}>{u.enabled ? 'Disable' : 'Enable'}</button>
              )}</td>
            </tr>
          ))}
        </tbody>
      </table>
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
