import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import api, { errMsg } from '../api';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import { useToast } from '../toast.jsx';
import { money } from '../utils.js';
import ProductImage from './ProductImage.jsx';
import WishlistButton from './WishlistButton.jsx';

export default function ProductCard({ product: p }) {
  const { user } = useAuth();
  const { addToCart } = useCart();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [busy, setBusy] = useState(false);

  const add = async () => {
    if (!user) return navigate('/login', { state: { from: location.pathname + location.search } });
    setBusy(true);
    try { await addToCart(p.id, 1); toast.success(`${p.name} added to cart`); }
    catch (e) { toast.error(errMsg(e)); }
    finally { setBusy(false); }
  };

  return (
    <article className="product-card">
      <WishlistButton product={p} />
      <Link to={`/products/${p.id}`} className="product-media">
        <ProductImage src={p.imageUrl} alt={p.name} category={p.categoryName} />
        {p.stock === 0 && <span className="ribbon out">Out of stock</span>}
        {p.stock > 0 && p.stock <= 5 && <span className="ribbon low">Only {p.stock} left</span>}
      </Link>
      <div className="product-body">
        <span className="tag">{p.categoryName}</span>
        <h3><Link to={`/products/${p.id}`}>{p.name}</Link></h3>
        <div className="product-foot">
          <span className="price">{money(p.price)}</span>
          <button className="btn small" disabled={p.stock === 0 || busy} onClick={add}>
            {busy ? '...' : 'Add to cart'}
          </button>
        </div>
      </div>
    </article>
  );
}
