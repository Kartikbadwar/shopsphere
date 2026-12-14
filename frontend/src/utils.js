const inr = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 2 });
export const money = (n) => inr.format(Number(n || 0));

export const fmtDate = (d) =>
  new Date(d).toLocaleString('en-IN', { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });

/** crypto.randomUUID only exists on https/localhost, so keep a fallback. */
export const uuid = () =>
  globalThis.crypto?.randomUUID
    ? globalThis.crypto.randomUUID()
    : 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
        const r = (Math.random() * 16) | 0;
        return (c === 'x' ? r : (r & 3) | 8).toString(16);
      });

/** Emoji + colours used when a product has no photo (or the photo fails to load). */
export const CATEGORY_STYLE = {
  Electronics: { emoji: '🎧', from: '#6366f1', to: '#8b5cf6' },
  Fashion: { emoji: '👕', from: '#ec4899', to: '#f43f5e' },
  'Home & Kitchen': { emoji: '🍳', from: '#f59e0b', to: '#f97316' },
  Books: { emoji: '📚', from: '#0ea5e9', to: '#2563eb' },
  Sports: { emoji: '⚽', from: '#10b981', to: '#059669' },
  Beauty: { emoji: '💄', from: '#d946ef', to: '#a855f7' },
};
export const DEFAULT_STYLE = { emoji: '🛍️', from: '#64748b', to: '#334155' };

/** Images uploaded to the backend are served from /uploads. When the API lives on another domain, prefix it. */
export const imgSrc = (src) =>
  src && src.startsWith('/uploads/') ? (import.meta.env.VITE_API_URL || '') + src : src;

export const STATUS_LABEL = {
  PENDING_PAYMENT: 'Awaiting payment',
  CONFIRMED: 'Confirmed',
  SHIPPED: 'Shipped',
  DELIVERED: 'Delivered',
  CANCELLED: 'Cancelled',
};
