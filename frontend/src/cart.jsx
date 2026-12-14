import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import api from './api';
import { useAuth } from './auth.jsx';

const CartContext = createContext(null);
export const useCart = () => useContext(CartContext);

const countOf = (cart) => cart.items.reduce((sum, i) => sum + i.quantity, 0);

/** Keeps the cart item count for the navbar badge in sync. */
export function CartProvider({ children }) {
  const { user } = useAuth();
  const [count, setCount] = useState(0);

  const refresh = useCallback(async () => {
    if (!user) { setCount(0); return; }
    try { setCount(countOf((await api.get('/api/cart')).data)); } catch { /* ignore */ }
  }, [user]);

  useEffect(() => { refresh(); }, [refresh]);

  const sync = useCallback((cart) => setCount(countOf(cart)), []);

  const addToCart = useCallback(async (productId, quantity = 1) => {
    const { data } = await api.post('/api/cart/items', { productId, quantity });
    setCount(countOf(data));
    return data;
  }, []);

  const value = useMemo(() => ({ count, refresh, sync, addToCart }), [count, refresh, sync, addToCart]);
  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}
