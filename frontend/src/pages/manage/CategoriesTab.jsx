import { useEffect, useState } from 'react';
import api, { errMsg } from '../../api';
import { useToast } from '../../toast.jsx';

export default function CategoriesTab() {
  const toast = useToast();
  const [categories, setCategories] = useState([]);
  const [name, setName] = useState('');

  const load = () => api.get('/api/categories').then((r) => setCategories(r.data));
  useEffect(() => { load(); }, []);

  const add = async (e) => {
    e.preventDefault();
    try { await api.post('/api/categories', { name }); setName(''); toast.success('Category added'); load(); }
    catch (err) { toast.error(errMsg(err)); }
  };
  const remove = async (c) => {
    try { await api.delete(`/api/categories/${c.id}`); toast.success('Category deleted'); load(); }
    catch (err) { toast.error(errMsg(err)); }
  };

  return (
    <div className="card">
      <h3>Categories</h3>
      <form className="row" onSubmit={add}>
        <input placeholder="New category name" required value={name} onChange={(e) => setName(e.target.value)} />
        <button className="btn">Add category</button>
      </form>
      <div className="chips static">
        {categories.map((c) => (
          <span className="chip" key={c.id}>{c.name} <button className="link-btn danger-text" onClick={() => remove(c)} aria-label={`Delete ${c.name}`}>✕</button></span>
        ))}
      </div>
    </div>
  );
}
