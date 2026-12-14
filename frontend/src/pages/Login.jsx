import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import { errMsg } from '../api';
import Message from '../components/Message.jsx';

const DEMO = {
  customer: { email: 'customer@shop.com', password: 'Customer@123' },
  admin: { email: 'admin@shop.com', password: 'Admin@12345' },
};

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const { state } = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [msg, setMsg] = useState(null);
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await login(form.email, form.password);
      navigate(state?.from || '/', { replace: true });
    } catch (err) {
      setMsg({ type: 'error', text: errMsg(err) });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-wrap">
      <form className="card auth-card" onSubmit={submit}>
        <h2>Welcome back</h2>
        <p className="muted">Log in to see your cart and orders.</p>
        <Message msg={msg} />
        <label>Email<input type="email" required value={form.email} autoComplete="email"
               onChange={(e) => setForm({ ...form, email: e.target.value })} /></label>
        <label>Password<input type="password" required value={form.password} autoComplete="current-password"
               onChange={(e) => setForm({ ...form, password: e.target.value })} /></label>
        <button className="btn block" disabled={busy}>{busy ? 'Signing in...' : 'Log in'}</button>
        <div className="demo-box">
          <span className="muted small-text">Try the demo accounts:</span>
          <div className="row">
            <button type="button" className="btn small secondary" onClick={() => setForm(DEMO.customer)}>Demo customer</button>
            <button type="button" className="btn small secondary" onClick={() => setForm(DEMO.admin)}>Demo admin</button>
          </div>
        </div>
        <p className="muted">New here? <Link to="/register">Create an account</Link></p>
      </form>
    </div>
  );
}
