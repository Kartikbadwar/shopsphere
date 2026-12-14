import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import { useCart } from '../cart.jsx';
import { useWishlist } from '../wishlist.jsx';

export default function Navbar() {
  const { user, logout } = useAuth();
  const { count } = useCart();
  const wishlist = useWishlist();
  const navigate = useNavigate();
  const [term, setTerm] = useState('');
  const canManage = user && (user.role === 'ADMIN' || user.role === 'SELLER');

  const search = (e) => {
    e.preventDefault();
    navigate(term.trim() ? `/?q=${encodeURIComponent(term.trim())}` : '/');
  };

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <Link to="/" className="brand"><span className="brand-mark">S</span>ShopSphere</Link>

        <form className="nav-search" onSubmit={search}>
          <input placeholder="Search for products..." value={term} onChange={(e) => setTerm(e.target.value)} aria-label="Search" />
          <button aria-label="Search">🔍</button>
        </form>

        <nav className="nav-links">
          <NavLink to="/" end>Shop</NavLink>
          {user && <NavLink to="/orders">My orders</NavLink>}
          {canManage && <NavLink to="/manage">{user.role === 'ADMIN' ? 'Admin' : 'Seller'}</NavLink>}
          {user && <NavLink to="/wishlist">♡ Wishlist{wishlist.count > 0 && <span className="badge">{wishlist.count}</span>}</NavLink>}
          {user && (
            <NavLink to="/cart" className="cart-link">
              🛒 Cart{count > 0 && <span className="badge">{count}</span>}
            </NavLink>
          )}
          {user ? (
            <div className="user-chip">
              <Link to="/profile" className="chip-link" title="My account">
                <span className="avatar">{user.email[0].toUpperCase()}</span>
                <span className="user-email">{user.email}</span>
              </Link>
              <button className="btn small ghost" onClick={async () => { await logout(); navigate('/'); }}>Logout</button>
            </div>
          ) : (
            <>
              <NavLink to="/login">Login</NavLink>
              <Link to="/register" className="btn small">Sign up</Link>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
