import { Link } from 'react-router-dom'
import { useProfileController } from '../../../controllers/account/useProfileController'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'

function roleLabel(role: string) {
  if (role === 'LANDLORD') return 'Chủ trọ'
  if (role === 'ADMIN') return 'Quản trị viên'
  if (role === 'MANAGER') return 'Quản lý'
  return 'Sinh viên'
}

function ProfilePage() {
  const { user, handleLogout } = useProfileController()
  if (!user) return null
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Tài khoản của tôi</h1>
          <p>Thông tin tài khoản HoaKhanh Rental.</p>
        </div>
        <Link to="/" className="btn secondary"><Icon name="home" /> Trang tìm phòng</Link>
      </div>
      <section className="surface profile">
        <div className="profile-hero">
          <span className="avatar">{user.fullName.trim().charAt(0).toUpperCase()}</span>
          <div>
            <h2>{user.fullName}</h2>
            <p>{roleLabel(user.role)}</p>
          </div>
        </div>
        <div className="profile-info">
          <span className="muted">Họ và tên</span>
          <strong>{user.fullName}</strong>
        </div>
        <div className="profile-info">
          <span className="muted">Email</span>
          <strong>{user.email}</strong>
        </div>
        <div className="profile-info">
          <span className="muted">Vai trò</span>
          <strong>{roleLabel(user.role)}</strong>
        </div>
        <div className="gutter">
          <button type="button" className="btn danger" onClick={handleLogout}>
            <Icon name="logout" /> Đăng xuất
          </button>
        </div>
      </section>
    </WorkspaceShell>
  )
}
export default ProfilePage
