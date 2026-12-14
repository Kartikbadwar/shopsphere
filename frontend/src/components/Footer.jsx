import { Link } from 'react-router-dom';

export default function Footer() {
  return (
    <footer className="footer">
      <div className="footer-inner">
        <div>
          <strong>ShopSphere</strong>
          <p className="muted">A full-stack demo store built with Spring Boot, React, MySQL and Redis.</p>
        </div>
        <div className="footer-links">
          <Link to="/">Shop</Link>
          <Link to="/orders">My orders</Link>
          <Link to="/wishlist">Wishlist</Link>
          <a href="http://localhost:8080/swagger-ui.html" target="_blank" rel="noreferrer">API docs</a>
        </div>
      </div>
      <p className="footer-note">Payments are simulated. No real money is charged.</p>
    </footer>
  );
}
