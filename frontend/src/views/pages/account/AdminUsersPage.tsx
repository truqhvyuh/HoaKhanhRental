import { useState } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import { useAdminUsersPage } from '../../../controllers/modules/useModulePages'

function roleLabel(role: string) {
  if (role === 'LANDLORD') return 'Chủ trọ'
  if (role === 'ADMIN') return 'Quản trị viên'
  if (role === 'MANAGER') return 'Quản lý'
  return 'Sinh viên'
}
function actionLabel(action: string) {
  if (action === 'LOCK') return 'Khóa tài khoản'
  if (action === 'UNLOCK') return 'Mở khóa tài khoản'
  if (action === 'RESET_PASSWORD') return 'Đặt lại mật khẩu'
  return action
}

function AdminUsersPage() {
  const page = useAdminUsersPage()
  const [passwords, setPasswords] = useState<Record<number, string>>({})
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Quản trị tài khoản</h1>
          <p>Tìm tài khoản, khóa hoặc mở khóa, đặt lại mật khẩu. Tài khoản không bị xóa khỏi hệ thống.</p>
        </div>
      </div>
      {page.error && <div className="alert error" role="alert">{page.error}</div>}
      {page.notice && <div className="alert success" role="status">{page.notice}</div>}
      <form className="row" onSubmit={(e) => { e.preventDefault(); void page.search() }}>
        <div className="field" style={{ flex: 1, minWidth: 220 }}>
          <label htmlFor="user-keyword">Tìm theo tên hoặc email</label>
          <input id="user-keyword" value={page.keyword}
            placeholder="Ví dụ: sinhvien@demo.local"
            onChange={(e) => page.setKeyword(e.target.value)} />
        </div>
        <button type="submit" className="btn">Tìm tài khoản</button>
      </form>
      {page.loading && <p className="loading-note">Đang tải tài khoản...</p>}
      <section className="surface work-panel gutter">
        <div className="table-wrap">
          <table className="room-table">
            <thead>
              <tr><th>Tài khoản</th><th>Vai trò</th><th>Trạng thái</th><th>Thao tác</th></tr>
            </thead>
            <tbody>
              {page.data?.users.map((user) => (
                <tr key={user.id}>
                  <td>
                    <strong>{user.fullName}</strong>
                    <p className="tiny muted">{user.email}</p>
                  </td>
                  <td>{roleLabel(user.role)}</td>
                  <td>
                    <span className={user.active ? 'status' : 'status rejected'}>
                      {user.active ? 'Đang hoạt động' : 'Đã khóa'}
                    </span>
                  </td>
                  <td>
                    <div className="stack">
                      <div className="row">
                        {user.active ? (
                          <button type="button" className="btn small danger"
                            onClick={() => void page.setActive(user.id, false)}>Khóa</button>
                        ) : (
                          <button type="button" className="btn small secondary"
                            onClick={() => void page.setActive(user.id, true)}>Mở khóa</button>
                        )}
                      </div>
                      <div className="row">
                        <input
                          aria-label={`Mật khẩu mới cho ${user.email}`}
                          placeholder="Mật khẩu mới, ít nhất 8 ký tự"
                          value={passwords[user.id] ?? ''}
                          onChange={(e) =>
                            setPasswords((p) => ({ ...p, [user.id]: e.target.value }))}
                          style={{ maxWidth: 220 }}
                        />
                        <button type="button" className="btn small secondary"
                          onClick={() => void page.resetPassword(user.id, passwords[user.id] ?? '')}>
                          Đặt lại mật khẩu
                        </button>
                      </div>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
      <section className="surface work-panel gutter">
        <h2 className="panel-heading">Lịch sử thao tác</h2>
        {page.data && page.data.logs.length === 0 && (
          <p className="muted">Chưa có thao tác quản trị nào được ghi lại.</p>
        )}
        <div className="stack">
          {page.data?.logs.map((log) => (
            <div key={log.id} className="row between">
              <span>
                <strong>{actionLabel(log.action)}</strong>
                {' '}· {log.targetName}
                <span className="tiny muted"> bởi {log.actorName}</span>
              </span>
              <span className="tiny muted">
                {new Date(log.createdAt).toLocaleString('vi-VN')}
              </span>
            </div>
          ))}
        </div>
      </section>
    </WorkspaceShell>
  )
}
export default AdminUsersPage
