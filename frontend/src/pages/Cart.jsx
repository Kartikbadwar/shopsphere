import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api, { errMsg } from '../api';
import { useCart } from '../cart.jsx';
import { useToast } from '../toast.jsx';
import ProductImage from '../components/ProductImage.jsx';
import { money } from '../utils.js';

export default function Cart() {
  const navigate = useNavigate();
  const toast = useToast();
  const { sync } = useCart();
  const [cart, setCart] = useState(null);

  useEffect(() => {
    api.get('/api/cart').then((r) => { setCart(r.data); sync(r.data); }).catch((e) => toast.error(errMsg(e)));
  }, [sync, toast]);

  const run = async (fn) => {
    try { const { data } = await fn(); setCart(data); sync(data); }
    catch (e) { toast.error(errMsg(e)); }
  };
  const changeQty = (i, q) => q >= 1 && run(() => api.put(`/api/cart/items/${i.productId}`, { quantity: q }));
  const remove = (i) => run(() => api.delete(`/api/cart/items/${i.productId}`));

  if (!cart) return <div className="skeleton-card tall" />;

  if (cart.items.length === 0) {
    return (
      <div className="empty card">
        <div className="empty-icon">🛒</div>
        <h2>Your cart is empty</h2>
        <p className="muted">Looks like you haven't added anything yet.</p>
        <Link className="btn" to="/">Start shopping</Link>
      </div>
    );
  }

  const units = cart.items.reduce((s, i) => s + i.quantity, 0);

  return (
    <>
      <h1 className="page-title">Shopping cart <span className="muted">({units} item{units > 1 ? 's' : ''})</span></h1>
      <div className="two-col">
        <div className="card list">
          {cart.items.map((i) => (
            <div className="line" key={i.productId}>
              <Link to={`/products/${i.productId}`} className="thumb"><ProductImage src={i.imageUrl} alt={i.name} /></Link>
              <div className="line-main">
                <Link to={`/products/${i.productId}`} className="line-name">{i.name}</Link>
                <span className="muted">{money(i.price)} each</span>
                <div className="stepper small">
                  <button onClick={() => changeQty(i, i.quantity - 1)} disabled={i.quantity <= 1}>−</button>
                  <span>{i.quantity}</span>
                  <button onClick={() => changeQty(i, i.quantity + 1)} disabled={i.quantity >= i.stock}>+</button>
                </div>
              </div>
              <div className="line-side">
                <strong>{money(i.subtotal)}</strong>
                <button className="link-btn danger-text" onClick={() => remove(i)}>Remove</button>
              </div>
            </div>
          ))}
        </div>

        <aside className="card summary">
          <h3>Order summary</h3>
          <div className="sum-row"><span>Items ({units})</span><span>{money(cart.total)}</span></div>
          <div className="sum-row"><span>Delivery</span><span className="ok-text">Free</span></div>
          <div className="sum-row total"><span>Total</span><span>{money(cart.total)}</span></div>
          <button className="btn block" onClick={() => navigate('/checkout')}>Proceed to checkout</button>
          <Link to="/" className="btn ghost block">Continue shopping</Link>
        </aside>
      </div>
    </>
  );
}
