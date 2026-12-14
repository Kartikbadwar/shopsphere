import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import api, { errMsg } from './api';
import { useAuth } from './auth.jsx';
import { useToast } from './toast.jsx';

const WishlistContext = createContext(null);
export const useWishlist = () => useContext(WishlistContext);

export function WishlistProvider({ children }) {
  const { user } = useAuth();
  const toast = useToast();
  const [items, setItems] = useState([]);

  useEffect(() => {
    if (!user) { setItems([]); return; }
    api.get('/api/wishlist').then((r) => setItems(r.data)).catch(() => {});
  }, [user]);

  const ids = useMemo(() => new Set(items.map((p) => p.id)), [items]);

  const toggle = useCallback(async (product) => {
    const saved = ids.has(product.id);
    try {
      if (saved) {
        await api.delete(`/api/wishlist/${product.id}`);
        setItems((list) => list.filter((p) => p.id !== product.id));
        toast.info('Removed from wishlist');
      } else {
        await api.put(`/api/wishlist/${product.id}`);
        setItems((list) => [product, ...list]);
        toast.success('Saved to your wishlist');
      }
    } catch (e) { toast.error(errMsg(e)); }
  }, [ids, toast]);

  const value = useMemo(() => ({ items, ids, toggle, count: items.length }), [items, ids, toggle]);
  return <WishlistContext.Provider value={value}>{children}</WishlistContext.Provider>;
}
