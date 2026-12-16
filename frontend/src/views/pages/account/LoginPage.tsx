import { useState } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { useLoginController } from '../../../controllers/account/useLoginController'
import Icon from '../../components/Icon'

function LoginPage() {
  const { user, authLoading, from, successMessage, email, setEmail, password, setPassword, loading, error, handleSubmit } =
    useLoginController()
  const [showPassword, setShowPassword] = useState(false)
  if (authLoading) return <main className="wrap"><p className="loading-note">Đang kiểm tra phiên đăng nhập...</p></main>
  if (user) return <Navigate to={from} replace />
  return (
    <main className="auth-wrap">
      <div className="auth-shell">
        <div className="auth-visual photo">
          <div className="auth-caption">
            <h2>Phòng trọ sinh viên tại Hòa Khánh.</h2>
            <p>HoaKhanh Rental · Đà Nẵng</p>
          </div>
        </div>
        <div className="auth-form">
          <Link to="/" className="arrow-link"><Icon name="back" /> Về trang chủ</Link>
          <h1>Đăng nhập</h1>
          <p>Đăng nhập vào tài khoản HoaKhanh Rental.</p>
          {successMessage && <div className="alert success" role="status">{successMessage}</div>}
          <form onSubmit={handleSubmit}>
            <div className="field">
              <label htmlFor="email">Email</label>
              <input id="email" type="email" placeholder="Nhập email của bạn" autoComplete="email"
                value={email} onChange={(e) => setEmail(e.target.value)} required />
            </div>
            <div className="field">
              <label htmlFor="password">Mật khẩu</label>
              <div className="password-wrap">
                <input id="password" type={showPassword ? 'text' : 'password'} placeholder="Nhập mật khẩu"
                  autoComplete="current-password" value={password}
                  onChange={(e) => setPassword(e.target.value)} required />
                <button type="button" aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
                  onClick={() => setShowPassword(!showPassword)}>
                  <Icon name="eye" />
                </button>
              </div>
            </div>
            {error && <div className="alert error" role="alert">{error}</div>}
            <button type="submit" className="btn block" disabled={loading}>
              {loading ? 'Đang đăng nhập...' : 'Đăng nhập'}
            </button>
          </form>
          <p className="auth-switch">Chưa có tài khoản? <Link to="/register">Đăng ký ngay</Link></p>
        </div>
      </div>
    </main>
  )
}
export default LoginPage
