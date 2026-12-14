import { Link } from 'react-router-dom';

export default function NotFound() {
  return (
    <div className="empty card">
      <div className="empty-icon">🧭</div>
      <h2>Page not found</h2>
      <p className="muted">The page you are looking for does not exist.</p>
      <Link className="btn" to="/">Go to the shop</Link>
    </div>
  );
}
