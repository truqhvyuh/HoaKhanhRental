import type { ReactNode } from 'react'
import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../../../controllers/account/useAuth'
import Icon from '../Icon'

import { roleLabel } from '../../../models/types/account/auth'

function WorkspaceShell({ children }: { children: ReactNode }) {
  const { user, logout } = useAuth()
  if (!user) return <>{children}</>
  const isLandlord = user.role === 'LANDLORD'
  const isAdmin = user.role === 'ADMIN'
  const isManager = user.role === 'MANAGER'
  const link = (to: string, icon: string, label: string) => (
    <NavLink key={to} to={to} className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
      <Icon name={icon} /> {label}
    </NavLink>
  )
  return (
    <div className="workspace">
      <aside className="work-sidebar">
        <div className="side-label">{isAdmin ? 'QUẢN TRỊ' : isLandlord ? 'CHỦ TRỌ' : isManager ? 'QUẢN LÝ' : 'TÀI KHOẢN'}</div>
        {isLandlord && (
          <>
            <NavLink to="/landlord" end className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="building" /> Quản lý phòng
            </NavLink>
            <NavLink to="/landlord/rooms/new" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="plus" /> Đăng tin mới
            </NavLink>
            <NavLink to="/landlord/areas" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="pin" /> Khu trọ và dịch vụ
            </NavLink>
            <NavLink to="/landlord/verification" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="shield" /> Xác minh hồ sơ
            </NavLink>
            <NavLink to="/statistics" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="area" /> Thống kê và nhắc việc
            </NavLink>
            <NavLink to="/landlord/contact-requests" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="mail" /> Yêu cầu tới phòng
            </NavLink>
            <NavLink to="/billing" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="receipt" /> Hóa đơn và thanh toán
            </NavLink>
            <NavLink to="/reservations" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="clock" /> Giữ phòng và đặt cọc
            </NavLink>
            <NavLink to="/rental-operations" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="users" /> Quản lý cư trú
            </NavLink>
            {link('/operating-expenses', 'receipt', 'Chi phí vận hành')}
            {link('/messages', 'mail', 'Tin nhắn')}
          </>
        )}
        {isManager && (
          <>
            {link('/billing', 'receipt', 'Hóa đơn và thanh toán')}
            {link('/rental-operations', 'users', 'Quản lý cư trú')}
            {link('/statistics', 'area', 'Thống kê và nhắc việc')}
            {link('/operating-expenses', 'receipt', 'Chi phí vận hành')}
            {link('/messages', 'mail', 'Tin nhắn')}
          </>
        )}
        {isAdmin && (
          <>
            <NavLink to="/admin" end className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="shield" /> Kiểm duyệt tin
            </NavLink>
            <NavLink to="/admin/verifications" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="check" /> Duyệt hồ sơ chủ trọ
            </NavLink>
            <NavLink to="/admin/users" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="users" /> Quản trị tài khoản
            </NavLink>
            <NavLink to="/admin/amenities" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="home" /> Danh mục tiện nghi
            </NavLink>
            <NavLink to="/admin/reports" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="info" /> Báo cáo tin
            </NavLink>
            <NavLink to="/statistics" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="area" /> Thống kê và nhắc việc
            </NavLink>
            <NavLink to="/billing" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="receipt" /> Hóa đơn và thanh toán
            </NavLink>
            <NavLink to="/reservations" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="clock" /> Giữ phòng và đặt cọc
            </NavLink>
            <NavLink to="/rental-operations" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="users" /> Quản lý cư trú
            </NavLink>
            {link('/operating-expenses', 'receipt', 'Chi phí vận hành')}
            {link('/messages', 'mail', 'Tin nhắn')}
            {link('/admin/login-logs', 'clock', 'Nhật ký đăng nhập')}
          </>
        )}
        {!isLandlord && !isAdmin && !isManager && (
          <>
            <NavLink to="/billing" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="receipt" /> Hóa đơn của tôi
            </NavLink>
            <NavLink to="/reservations" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="clock" /> Giữ phòng và đặt cọc
            </NavLink>
            <NavLink to="/rental-operations" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
              <Icon name="users" /> Quản lý cư trú
            </NavLink>
            {link('/messages', 'mail', 'Tin nhắn')}
            {link('/reviews', 'check', 'Đánh giá sau lượt thuê')}
          </>
        )}
        <NavLink to="/favorites" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
          <Icon name="heart" /> Phòng đã lưu
        </NavLink>
        <NavLink to="/contact-requests" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
          <Icon name="mail" /> Yêu cầu liên hệ đã gửi
        </NavLink>
        <NavLink to="/notifications" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
          <Icon name="bell" /> Thông báo
        </NavLink>
        <NavLink to="/profile" className={({ isActive }) => 'side-link' + (isActive ? ' active' : '')}>
          <Icon name="user" /> Tài khoản
        </NavLink>
        <Link to="/" className="side-link">
          <Icon name="home" /> Trang tìm phòng
        </Link>
        <div className="side-bottom">
          <div className="side-user">
            <span className="avatar small">{user.fullName.trim().charAt(0).toUpperCase()}</span>
            <span>
              <strong>{user.fullName}</strong>
              <span>{roleLabel(user.role)}</span>
            </span>
          </div>
          <button type="button" className="side-link" onClick={logout}>
            <Icon name="logout" /> Đăng xuất
          </button>
        </div>
      </aside>
      <main className="work-main">{children}</main>
    </div>
  )
}
export default WorkspaceShell
