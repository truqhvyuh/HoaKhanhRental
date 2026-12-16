import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useRegisterController } from '../../../controllers/account/useRegisterController'
import Icon from '../../components/Icon'

function RegisterPage() {
  const { fullName, setFullName, email, setEmail, password, setPassword,
    confirmPassword, setConfirmPassword, role, setRole, loading, error, handleSubmit } = useRegisterController()
  const [showPassword, setShowPassword] = useState(false)
  return (
    <main className="auth-wrap">
      <div className="auth-shell">
        <div className="auth-visual photo register">
          <div className="auth-caption">
            <h2>Tìm phòng trọ tại Hòa Khánh.</h2>
            <p>HoaKhanh Rental · Đà Nẵng</p>
          </div>
        </div>
        <div className="auth-form">
          <Link to="/" className="arrow-link"><Icon name="back" /> Về trang chủ</Link>
          <h1>Đăng ký tài khoản</h1>
          <p>Tạo tài khoản HoaKhanh Rental.</p>
          <form onSubmit={handleSubmit}>
            <div className="field">
              <label>Bạn đăng ký với vai trò</label>
              <div className="role-choice" role="radiogroup" aria-label="Vai trò đăng ký">
                <button type="button" role="radio" aria-checked={role === 'STUDENT'}
                  className={role === 'STUDENT' ? 'active' : ''}
                  onClick={() => setRole('STUDENT')}>
                  <strong>Sinh viên</strong>
                  <span>Tìm và thuê phòng trọ</span>
                </button>
                <button type="button" role="radio" aria-checked={role === 'LANDLORD'}
                  className={role === 'LANDLORD' ? 'active' : ''}
                  onClick={() => setRole('LANDLORD')}>
                  <strong>Chủ trọ</strong>
                  <span>Đăng tin cho thuê phòng</span>
                </button>
              </div>
              {role === 'LANDLORD' && (
                <p className="field-note">Sau khi đăng nhập, bạn cần nộp hồ sơ xác minh và được quản trị viên duyệt thì tin đăng mới hiển thị công khai.</p>
              )}
            </div>
            <div className="field">
              <label htmlFor="fullName">Họ và tên</label>
              <input id="fullName" type="text" placeholder="Nhập họ và tên" autoComplete="name"
                value={fullName} onChange={(e) => setFullName(e.target.value)} required />
            </div>
            <div className="field">
              <label htmlFor="registerEmail">Email</label>
              <input id="registerEmail" type="email" placeholder="Nhập email" autoComplete="email"
                value={email} onChange={(e) => setEmail(e.target.value)} required />
            </div>
            <div className="field">
              <label htmlFor="registerPassword">Mật khẩu</label>
              <div className="password-wrap">
                <input id="registerPassword" type={showPassword ? 'text' : 'password'}
                  placeholder="Ít nhất 12 ký tự" autoComplete="new-password"
                  minLength={12} maxLength={72} value={password}
                  onChange={(e) => setPassword(e.target.value)} required />
                <button type="button" aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
                  onClick={() => setShowPassword(!showPassword)}>
                  <Icon name="eye" />
                </button>
              </div>
            </div>
            <div className="field">
              <label htmlFor="confirmPassword">Xác nhận mật khẩu</label>
              <input id="confirmPassword" type={showPassword ? 'text' : 'password'}
                placeholder="Nhập lại mật khẩu" autoComplete="new-password"
                minLength={12} maxLength={72} value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)} required />
            </div>
            {error && <div className="alert error" role="alert">{error}</div>}
            <button type="submit" className="btn block" disabled={loading}>
              {loading ? 'Đang tạo tài khoản...' : 'Đăng ký'}
            </button>
          </form>
          <p className="auth-switch">Đã có tài khoản? <Link to="/login">Đăng nhập</Link></p>
        </div>
      </div>
    </main>
  )
}
export default RegisterPage
