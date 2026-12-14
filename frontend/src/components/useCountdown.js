import { useEffect, useState } from 'react';

/** Milliseconds left until `deadline` (ISO string); updates every second. */
export default function useCountdown(deadline) {
  const [left, setLeft] = useState(() => new Date(deadline) - Date.now());
  useEffect(() => {
    setLeft(new Date(deadline) - Date.now());
    const t = setInterval(() => setLeft(new Date(deadline) - Date.now()), 1000);
    return () => clearInterval(t);
  }, [deadline]);
  return left;
}

export const clock = (ms) => {
  const m = Math.floor(ms / 60000), s = Math.floor((ms % 60000) / 1000);
  return `${m}:${String(s).padStart(2, '0')}`;
};
