import { useState } from 'react';
import { useAuth } from '../auth.jsx';
import Dashboard from './manage/Dashboard.jsx';
import ProductsTab from './manage/ProductsTab.jsx';
import OrdersTab from './manage/OrdersTab.jsx';
import UsersTab from './manage/UsersTab.jsx';
import CouponsTab from './manage/CouponsTab.jsx';
import CategoriesTab from './manage/CategoriesTab.jsx';

export default function Manage() {
  const { user } = useAuth();
  const isAdmin = user.role === 'ADMIN';
  const tabs = isAdmin
    ? [['dashboard', '📊 Dashboard'], ['products', '📦 Products'], ['orders', '🧾 Orders'], ['users', '👥 Users'], ['coupons', '🎟️ Coupons'], ['categories', '🏷️ Categories']]
    : [['products', '📦 My products']];
  const [tab, setTab] = useState(tabs[0][0]);

  return (
    <>
      <h1 className="page-title">{isAdmin ? 'Admin panel' : 'Seller panel'}</h1>
      <div className="tabs wide">
        {tabs.map(([id, label]) => (
          <button key={id} className={tab === id ? 'tab active' : 'tab'} onClick={() => setTab(id)}>{label}</button>
        ))}
      </div>
      {tab === 'dashboard' && <Dashboard />}
      {tab === 'products' && <ProductsTab />}
      {tab === 'orders' && <OrdersTab />}
      {tab === 'users' && <UsersTab />}
      {tab === 'coupons' && <CouponsTab />}
      {tab === 'categories' && <CategoriesTab />}
    </>
  );
}
