import { useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import { useWishlist } from '../wishlist.jsx';

/** Heart icon. Filled when the product is in the wishlist. */
export default function WishlistButton({ product, className = '' }) {
  const { user } = useAuth();
  const { ids, toggle } = useWishlist();
  const navigate = useNavigate();
  const location = useLocation();
  const saved = ids.has(product.id);

  const click = (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (!user) return navigate('/login', { state: { from: location.pathname + location.search } });
    toggle(product);
  };

  return (
    <button type="button" className={`heart ${saved ? 'saved' : ''} ${className}`} onClick={click}
            aria-label={saved ? 'Remove from wishlist' : 'Add to wishlist'} aria-pressed={saved}>
      {saved ? '♥' : '♡'}
    </button>
  );
}
