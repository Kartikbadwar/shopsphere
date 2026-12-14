import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import api, { errMsg } from '../api';
import ProductCard from '../components/ProductCard.jsx';
import Message from '../components/Message.jsx';
import { CATEGORY_STYLE, DEFAULT_STYLE } from '../utils.js';

const SORTS = {
  newest: { sortBy: 'createdAt', direction: 'desc', label: 'Newest first' },
  'price-asc': { sortBy: 'price', direction: 'asc', label: 'Price: low to high' },
  'price-desc': { sortBy: 'price', direction: 'desc', label: 'Price: high to low' },
  name: { sortBy: 'name', direction: 'asc', label: 'Name: A to Z' },
};

export default function Products() {
  const [params, setParams] = useSearchParams();
  const q = params.get('q') || '';
  const categoryId = params.get('categoryId') || '';
  const minPrice = params.get('minPrice') || '';
  const maxPrice = params.get('maxPrice') || '';
  const sort = params.get('sort') || 'newest';
  const page = Number(params.get('page') || 0);

  const [categories, setCategories] = useState([]);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [draft, setDraft] = useState({ minPrice, maxPrice });

  useEffect(() => setDraft({ minPrice, maxPrice }), [minPrice, maxPrice]);
  useEffect(() => { api.get('/api/categories').then((r) => setCategories(r.data)).catch(() => {}); }, []);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    const s = SORTS[sort] || SORTS.newest;
    const query = { page, size: 12, sortBy: s.sortBy, direction: s.direction };
    if (q) query.q = q;
    if (categoryId) query.categoryId = categoryId;
    if (minPrice) query.minPrice = minPrice;
    if (maxPrice) query.maxPrice = maxPrice;
    api.get('/api/products', { params: query })
      .then((r) => { if (!cancelled) { setData(r.data); setError(null); } })
      .catch((e) => { if (!cancelled) setError(errMsg(e)); })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [q, categoryId, minPrice, maxPrice, sort, page]);

  /** Change URL filters; going to another filter resets to page 1. */
  const update = (patch) => {
    const next = new URLSearchParams(params);
    Object.entries(patch).forEach(([k, v]) => {
      if (v === '' || v == null || (k === 'page' && Number(v) === 0) || (k === 'sort' && v === 'newest')) next.delete(k);
      else next.set(k, v);
    });
    if (!('page' in patch)) next.delete('page');
    setParams(next);
  };

  const filtered = q || categoryId || minPrice || maxPrice;
  const activeCategory = categories.find((c) => String(c.id) === categoryId);

  return (
    <>
      {!filtered && page === 0 && (
        <>
          <section className="hero">
            <div className="hero-text">
              <span className="hero-pill">New season deals</span>
              <h1>Everything you need,<br />delivered to your door.</h1>
              <p>Browse electronics, fashion, home, books and more. Add to cart, check out and track your order in a few clicks.</p>
              <a className="btn light" href="#products">Shop now</a>
            </div>
            <div className="hero-art" aria-hidden="true">
              <span>🎧</span><span>👟</span><span>📚</span><span>⌚</span>
            </div>
          </section>
          <section className="features">
            <div><strong>🚚 Fast delivery</strong><span>Track every order step by step</span></div>
            <div><strong>🔒 Secure checkout</strong><span>JWT-protected accounts and payments</span></div>
            <div><strong>✅ Reserved for you</strong><span>Items are held while you complete payment</span></div>
          </section>
        </>
      )}

      <div id="products" className="chips">
        <button className={!categoryId ? 'chip active' : 'chip'} onClick={() => update({ categoryId: '' })}>All</button>
        {categories.map((c) => {
          const st = CATEGORY_STYLE[c.name] || DEFAULT_STYLE;
          return (
            <button key={c.id} className={String(c.id) === categoryId ? 'chip active' : 'chip'}
                    onClick={() => update({ categoryId: String(c.id) })}>
              <span>{st.emoji}</span> {c.name}
            </button>
          );
        })}
      </div>

      <div className="toolbar card">
        <div className="toolbar-title">
          <h2>{q ? `Results for “${q}”` : activeCategory ? activeCategory.name : 'All products'}</h2>
          {data && <span className="muted">{data.totalElements} product{data.totalElements === 1 ? '' : 's'}</span>}
        </div>
        <form className="toolbar-filters" onSubmit={(e) => { e.preventDefault(); update(draft); }}>
          <input type="number" min="0" placeholder="Min ₹" value={draft.minPrice}
                 onChange={(e) => setDraft({ ...draft, minPrice: e.target.value })} />
          <input type="number" min="0" placeholder="Max ₹" value={draft.maxPrice}
                 onChange={(e) => setDraft({ ...draft, maxPrice: e.target.value })} />
          <button className="btn small secondary">Apply price</button>
          <select value={sort} onChange={(e) => update({ sort: e.target.value })} aria-label="Sort by">
            {Object.entries(SORTS).map(([k, v]) => <option key={k} value={k}>{v.label}</option>)}
          </select>
          {filtered && <button type="button" className="btn small ghost" onClick={() => setParams({})}>Clear all</button>}
        </form>
      </div>

      {error && <Message msg={{ type: 'error', text: error }} />}

      {loading && !data ? (
        <div className="grid">{Array.from({ length: 8 }, (_, i) => <div key={i} className="skeleton-card" />)}</div>
      ) : data?.content.length === 0 ? (
        <div className="empty card">
          <div className="empty-icon">🔎</div>
          <h3>No products found</h3>
          <p className="muted">Try a different search or clear the filters.</p>
          <button className="btn" onClick={() => setParams({})}>Show all products</button>
        </div>
      ) : (
        <div className={loading ? 'grid is-loading' : 'grid'}>
          {data?.content.map((p) => <ProductCard key={p.id} product={p} />)}
        </div>
      )}

      {data && data.totalPages > 1 && (
        <div className="pager">
          <button className="btn secondary small" disabled={page === 0} onClick={() => update({ ...Object.fromEntries(params), page: page - 1 })}>← Previous</button>
          <span>Page {data.page + 1} of {data.totalPages}</span>
          <button className="btn secondary small" disabled={page + 1 >= data.totalPages} onClick={() => update({ ...Object.fromEntries(params), page: page + 1 })}>Next →</button>
        </div>
      )}
    </>
  );
}
