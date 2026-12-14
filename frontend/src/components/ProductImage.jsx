import { useEffect, useState } from 'react';
import { CATEGORY_STYLE, DEFAULT_STYLE, imgSrc } from '../utils.js';

/** Shows the product photo; if there is none (or it fails to load) shows a coloured emoji tile instead. */
export default function ProductImage({ src, alt, category, className = '' }) {
  const [failed, setFailed] = useState(false);
  useEffect(() => setFailed(false), [src]);

  if (!src || failed) {
    const s = CATEGORY_STYLE[category] || DEFAULT_STYLE;
    return (
      <div className={`img-fallback ${className}`} style={{ background: `linear-gradient(135deg, ${s.from}, ${s.to})` }}
           role="img" aria-label={alt}>
        <span>{s.emoji}</span>
      </div>
    );
  }
  return <img className={className} src={imgSrc(src)} alt={alt} loading="lazy" onError={() => setFailed(true)} />;
}
