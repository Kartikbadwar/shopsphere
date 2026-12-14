import { Link } from 'react-router-dom';
import ProductCard from '../components/ProductCard.jsx';
import { useWishlist } from '../wishlist.jsx';

export default function Wishlist() {
  const { items } = useWishlist();

  if (items.length === 0) {
    return (
      <div className="empty card">
        <div className="empty-icon">♡</div>
        <h2>Your wishlist is empty</h2>
        <p className="muted">Tap the heart on any product to save it for later.</p>
        <Link className="btn" to="/">Browse products</Link>
      </div>
    );
  }
  return (
    <>
      <h1 className="page-title">My wishlist <span className="muted">({items.length})</span></h1>
      <div className="grid">{items.map((p) => <ProductCard key={p.id} product={p} />)}</div>
    </>
  );
}
