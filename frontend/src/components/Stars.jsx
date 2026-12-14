/** Read-only star rating (supports decimals like 4.3). */
export function Stars({ value = 0, size = 16 }) {
  const pct = Math.max(0, Math.min(5, value)) * 20;
  return (
    <span className="stars" style={{ fontSize: size }} title={`${value} out of 5`}>
      <span className="stars-bg">★★★★★</span>
      <span className="stars-fg" style={{ width: `${pct}%` }}>★★★★★</span>
    </span>
  );
}

/** Clickable 1-5 star picker. */
export function StarInput({ value, onChange }) {
  return (
    <div className="star-input" role="radiogroup" aria-label="Rating">
      {[1, 2, 3, 4, 5].map((n) => (
        <button type="button" key={n} className={n <= value ? 'on' : ''} onClick={() => onChange(n)}
                aria-label={`${n} star${n > 1 ? 's' : ''}`}>★</button>
      ))}
    </div>
  );
}
