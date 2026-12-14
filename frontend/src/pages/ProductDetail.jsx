import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import api, { errMsg } from '../api';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import { useToast } from '../toast.jsx';
import ProductImage from '../components/ProductImage.jsx';
import ProductCard from '../components/ProductCard.jsx';
import WishlistButton from '../components/WishlistButton.jsx';
import Message from '../components/Message.jsx';
import { Stars, StarInput } from '../components/Stars.jsx';
import { fmtDate, money } from '../utils.js';

export default function ProductDetail() {
  const { id } = useParams();
  const { user } = useAuth();
  const { addToCart } = useCart();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();

  const [product, setProduct] = useState(null);
  const [error, setError] = useState(null);
  const [qty, setQty] = useState(1);
  const [busy, setBusy] = useState(false);
  const [reviews, setReviews] = useState({ average: 0, count: 0, reviews: [] });
  const [form, setForm] = useState({ rating: 5, comment: '' });
  const [posting, setPosting] = useState(false);
  const [related, setRelated] = useState([]);

  const loadReviews = useCallback(
    () => api.get(`/api/products/${id}/reviews`).then((r) => setReviews(r.data)).catch(() => {}), [id]);

  useEffect(() => {
    setProduct(null); setQty(1); setError(null);
    api.get(`/api/products/${id}`).then((r) => setProduct(r.data)).catch((e) => setError(errMsg(e)));
    loadReviews();
  }, [id, loadReviews]);

  useEffect(() => {
    if (!product) return;
    api.get('/api/products', { params: { categoryId: product.categoryId, size: 5 } })
      .then((r) => setRelated(r.data.content.filter((p) => p.id !== product.id).slice(0, 4)))
      .catch(() => {});
  }, [product?.id, product?.categoryId]); // eslint-disable-line react-hooks/exhaustive-deps

  const needLogin = () => navigate('/login', { state: { from: location.pathname } });

  const add = async (goToCheckout) => {
    if (!user) return needLogin();
    setBusy(true);
    try {
      await addToCart(product.id, qty);
      if (goToCheckout) navigate('/cart');
      else toast.success(`${qty} × ${product.name} added to cart`);
    } catch (e) { toast.error(errMsg(e)); }
    finally { setBusy(false); }
  };

  const postReview = async (e) => {
    e.preventDefault();
    setPosting(true);
    try {
      await api.post(`/api/products/${id}/reviews`, form);
      toast.success('Thanks for your review!');
      setForm({ rating: 5, comment: '' });
      loadReviews();
    } catch (err) { toast.error(errMsg(err)); }
    finally { setPosting(false); }
  };

  if (error) return <div className="empty card"><Message msg={{ type: 'error', text: error }} /><Link className="btn" to="/">Back to shop</Link></div>;
  if (!product) return <div className="detail-grid"><div className="skeleton-card tall" /><div className="skeleton-card tall" /></div>;

  const maxQty = Math.min(product.stock, 10);

  return (
    <>
      <p className="breadcrumb"><Link to="/">Shop</Link> › <Link to={`/?categoryId=${product.categoryId}`}>{product.categoryName}</Link> › {product.name}</p>
      <div className="detail-grid">
        <div className="detail-media card">
          <ProductImage src={product.imageUrl} alt={product.name} category={product.categoryName} />
          <WishlistButton product={product} className="big" />
        </div>

        <div className="detail-info card">
          <span className="tag">{product.categoryName}</span>
          <h1>{product.name}</h1>
          <div className="rating-line">
            <Stars value={reviews.average} size={20} />
            <span className="muted">{reviews.count ? `${reviews.average} · ${reviews.count} review${reviews.count > 1 ? 's' : ''}` : 'No reviews yet'}</span>
          </div>
          <p className="price big">{money(product.price)}</p>
          <p className="description">{product.description || 'No description provided.'}</p>
          <p className={product.stock === 0 ? 'error-text' : product.stock <= 5 ? 'warn-text' : 'ok-text'}>
            {product.stock === 0 ? 'Out of stock' : product.stock <= 5 ? `Hurry, only ${product.stock} left` : '✓ In stock'}
          </p>

          <div className="buy-row">
            <div className="stepper">
              <button disabled={qty <= 1} onClick={() => setQty(qty - 1)}>−</button>
              <span>{qty}</span>
              <button disabled={qty >= maxQty} onClick={() => setQty(qty + 1)}>+</button>
            </div>
            <button className="btn secondary" disabled={product.stock === 0 || busy} onClick={() => add(false)}>Add to cart</button>
            <button className="btn" disabled={product.stock === 0 || busy} onClick={() => add(true)}>Buy now</button>
          </div>
        </div>
      </div>

      <section className="card reviews">
        <h2>Customer reviews</h2>
        <div className="reviews-grid">
          <div>
            {reviews.reviews.length === 0 && <p className="muted">Be the first to review this product.</p>}
            {reviews.reviews.map((r) => (
              <div className="review" key={r.id}>
                <div className="avatar">{r.userName[0]}</div>
                <div>
                  <strong>{r.userName}</strong> <Stars value={r.rating} size={14} />
                  {r.comment && <p>{r.comment}</p>}
                  <span className="muted small-text">{fmtDate(r.createdAt)}</span>
                </div>
              </div>
            ))}
          </div>

          <form className="review-form" onSubmit={postReview}>
            <h3>Write a review</h3>
            {user ? (
              <>
                <StarInput value={form.rating} onChange={(rating) => setForm({ ...form, rating })} />
                <textarea placeholder="Share your experience (optional)" maxLength={1000} value={form.comment}
                          onChange={(e) => setForm({ ...form, comment: e.target.value })} />
                <button className="btn" disabled={posting}>{posting ? 'Posting...' : 'Submit review'}</button>
                <p className="muted small-text">Posting again updates your earlier review.</p>
              </>
            ) : (
              <p className="muted"><Link to="/login" state={{ from: location.pathname }}>Log in</Link> to write a review.</p>
            )}
          </form>
        </div>
      </section>

      {related.length > 0 && (
        <section>
          <h2 className="section-title">You may also like</h2>
          <div className="grid">{related.map((p) => <ProductCard key={p.id} product={p} />)}</div>
        </section>
      )}
    </>
  );
}
