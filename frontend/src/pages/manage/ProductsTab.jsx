import { useEffect, useState } from 'react';
import api, { errMsg } from '../../api';
import { useToast } from '../../toast.jsx';
import ProductImage from '../../components/ProductImage.jsx';
import { money } from '../../utils.js';

const blank = { name: '', description: '', price: '', stock: '', categoryId: '', imageUrl: '' };

export default function ProductsTab() {
  const toast = useToast();
  const [categories, setCategories] = useState([]);
  const [products, setProducts] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [form, setForm] = useState(blank);
  const [editingId, setEditingId] = useState(null);
  const [uploading, setUploading] = useState(false);

  const loadProducts = () => api.get('/api/seller/products', { params: { page, size: 10 } })
    .then((r) => { setProducts(r.data.content); setTotalPages(r.data.totalPages); }).catch((e) => toast.error(errMsg(e)));
  useEffect(() => { api.get('/api/categories').then((r) => setCategories(r.data)); }, []);
  useEffect(() => { loadProducts(); }, [page]); // eslint-disable-line react-hooks/exhaustive-deps

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });
  const upload = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = ''; // allow choosing the same file again
    if (!file) return;
    if (file.size > 5 * 1024 * 1024) return toast.error('Image is too large (max 5 MB)');
    const body = new FormData();
    body.append('file', file);
    setUploading(true);
    try {
      const { data } = await api.post('/api/seller/uploads', body);
      setForm((f) => ({ ...f, imageUrl: data.url }));
      toast.success('Image uploaded');
    } catch (err) { toast.error(errMsg(err)); }
    finally { setUploading(false); }
  };
  const reset = () => { setForm(blank); setEditingId(null); };

  const submit = async (e) => {
    e.preventDefault();
    const body = { ...form, price: Number(form.price), stock: Number(form.stock), categoryId: Number(form.categoryId) };
    try {
      if (editingId) await api.put(`/api/products/${editingId}`, body);
      else await api.post('/api/products', body);
      toast.success(editingId ? 'Product updated' : 'Product created');
      reset(); loadProducts();
    } catch (err) { toast.error(errMsg(err)); }
  };

  const edit = (p) => {
    setEditingId(p.id);
    setForm({ name: p.name, description: p.description || '', price: p.price, stock: p.stock, categoryId: p.categoryId, imageUrl: p.imageUrl || '' });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };
  const remove = async (p) => {
    if (!window.confirm(`Remove "${p.name}" from the shop?`)) return;
    try { await api.delete(`/api/products/${p.id}`); toast.success('Product removed'); loadProducts(); } catch (err) { toast.error(errMsg(err)); }
  };

  const category = categories.find((c) => String(c.id) === String(form.categoryId));

  return (
    <>
      <form className="card form-grid" onSubmit={submit}>
        <h3 className="span-2">{editingId ? `Edit product #${editingId}` : 'Add a new product'}</h3>
        <label className="span-2">Name<input required maxLength={200} value={form.name} onChange={set('name')} /></label>
        <label className="span-2">Description<textarea maxLength={2000} value={form.description} onChange={set('description')} /></label>
        <label>Price (₹)<input type="number" step="0.01" min="0.01" required value={form.price} onChange={set('price')} /></label>
        <label>Stock<input type="number" min="0" required value={form.stock} onChange={set('stock')} /></label>
        <label>Category
          <select required value={form.categoryId} onChange={set('categoryId')}>
            <option value="">Select category</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </label>
        <label>Image (upload a file or paste a link)
          <div className="row nowrap">
            <label className="btn small secondary file-btn">{uploading ? 'Uploading...' : '📁 Upload image'}
              <input type="file" accept="image/png,image/jpeg,image/webp,image/gif" hidden disabled={uploading} onChange={upload} />
            </label>
            <input placeholder="https://... or /uploads/photo.jpg" maxLength={1000} value={form.imageUrl} onChange={set('imageUrl')} />
          </div>
        </label>
        <div className="span-2 image-preview">
          <div className="thumb big"><ProductImage src={form.imageUrl} alt="Preview" category={category?.name} /></div>
          <span className="muted small-text">Live preview. With no image, a coloured placeholder is shown.</span>
        </div>
        <div className="span-2 row">
          <button className="btn">{editingId ? 'Save changes' : 'Create product'}</button>
          {editingId && <button type="button" className="btn secondary" onClick={reset}>Cancel</button>}
        </div>
      </form>

      <div className="card table-wrap">
        <h3>Your products</h3>
        <table>
          <thead><tr><th /><th>Name</th><th>Price</th><th>Stock</th><th>Category</th><th /></tr></thead>
          <tbody>
            {products.map((p) => (
              <tr key={p.id}>
                <td><div className="thumb small"><ProductImage src={p.imageUrl} alt={p.name} category={p.categoryName} /></div></td>
                <td>{p.name}</td><td>{money(p.price)}</td>
                <td className={p.stock < 10 ? 'warn-text' : ''}>{p.stock}</td><td>{p.categoryName}</td>
                <td><div className="row">
                  <button className="btn small secondary" onClick={() => edit(p)}>Edit</button>
                  <button className="btn small danger" onClick={() => remove(p)}>Delete</button>
                </div></td>
              </tr>
            ))}
          </tbody>
        </table>
        {totalPages > 1 && (
          <div className="pager">
            <button className="btn secondary small" disabled={page === 0} onClick={() => setPage(page - 1)}>← Previous</button>
            <span>Page {page + 1} of {totalPages}</span>
            <button className="btn secondary small" disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)}>Next →</button>
          </div>
        )}
      </div>
    </>
  );
}
