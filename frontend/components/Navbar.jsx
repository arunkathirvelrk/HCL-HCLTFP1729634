import { useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { logoutUser, getCart } from '../api/api';
import { useState, useEffect } from 'react';

function Navbar() {
  const { user, setUser } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [cartCount, setCartCount] = useState(0);

  const isActive = (path) => location.pathname === path ? 'active' : '';

  useEffect(() => {
    if (user && user.role !== 'ADMIN') {
      getCart()
        .then(res => setCartCount(res.data.items?.length || 0))
        .catch(() => {});
    }
  }, [user, location.pathname]);

  const handleLogout = async () => {
    try {
      await logoutUser();
    } catch (e) { /* ignore */ }
    setUser(null);
    navigate('/login');
  };

  if (!user) {
    return (
      <nav className="navbar">
        <div className="navbar-brand" onClick={() => navigate('/')}>
          🍕 <span>FoodOrder</span>
        </div>
        <ul className="navbar-links">
          <li>
            <button className="nav-btn nav-btn-primary" onClick={() => navigate('/login')}>
              Sign In
            </button>
          </li>
        </ul>
      </nav>
    );
  }

  return (
    <nav className="navbar">
      <div className="navbar-brand" onClick={() => navigate('/')}>
        🍕 <span>FoodOrder</span>
      </div>
      <ul className="navbar-links">
        {user.role === 'ADMIN' ? (
          <>
            <li>
              <a className={`nav-link ${isActive('/admin')}`} onClick={() => navigate('/admin')}>
                ⚙️ Admin Panel
              </a>
            </li>
          </>
        ) : (
          <>
            <li>
              <a className={`nav-link ${isActive('/')}`} onClick={() => navigate('/')}>
                🏠 Restaurants
              </a>
            </li>
            <li>
              <a className={`nav-link ${isActive('/cart')}`} onClick={() => navigate('/cart')}>
                🛒 Cart
                {cartCount > 0 && <span className="cart-badge">{cartCount}</span>}
              </a>
            </li>
            <li>
              <a className={`nav-link ${isActive('/orders')}`} onClick={() => navigate('/orders')}>
                📦 Orders
              </a>
            </li>
          </>
        )}
        <li>
          <span style={{ color: 'var(--text-muted)', fontSize: '0.8rem', padding: '0 0.5rem' }}>
            👤 {user.name || user.email}
          </span>
        </li>
        <li>
          <button className="nav-btn nav-btn-outline" onClick={handleLogout}>
            Logout
          </button>
        </li>
      </ul>
    </nav>
  );
}

export default Navbar;
