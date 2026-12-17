import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../../../controllers/account/useAuth'
import Icon from '../Icon'
import NotificationBell from './NotificationBell'

function SiteHeader() {
  const { user, loading } = useAuth()
  return (
    <header className="site-header">
      <div className="head-inner">
        <Link to="/" className="brand">
          <img className="brand-logo" src="/brand-logo.png" alt="HoaKhanh Rental" />
        </Link>
        <nav className="header-nav">
          <NavLink to="/" end className={({ isActive }) => 'nav-link' + (isActive ? ' active' : '')}>
            Tìm phòng
          </NavLink>
          {user?.role === 'LANDLORD' && (
            <NavLink to="/landlord" className={({ isActive }) => 'nav-link' + (isActive ? ' active' : '')}>
              Quản lý phòng
            </NavLink>
          )}
          {user?.role === 'MANAGER' && (
            <NavLink to="/billing" className={({ isActive }) => 'nav-link' + (isActive ? ' active' : '')}>
              Quản lý
            </NavLink>
          )}
          {user?.role === 'ADMIN' && (
            <NavLink to="/admin" className={({ isActive }) => 'nav-link' + (isActive ? ' active' : '')}>
              Kiểm duyệt
            </NavLink>
          )}
        </nav>
        <div className="head-right">
          {loading ? (
            <span className="tiny muted">Đang kiểm tra tài khoản...</span>
          ) : user ? (
            <>
              <Link to="/favorites" className="btn ghost">
                <Icon name="heart" /> Phòng đã lưu
              </Link>
              <NotificationBell />
              <Link to="/profile" className="btn secondary">
                <Icon name="user" /> Tài khoản
              </Link>
            </>
          ) : (
            <>
              <Link to="/register" className="btn ghost">Đăng ký</Link>
              <Link to="/login" className="btn">Đăng nhập</Link>
            </>
          )}
        </div>
      </div>
    </header>
  )
}
export default SiteHeader
