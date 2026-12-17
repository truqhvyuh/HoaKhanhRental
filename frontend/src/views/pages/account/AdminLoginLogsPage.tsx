import { useEffect, useState } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import { useAuth } from '../../../controllers/account/useAuth'
import { moduleApi, type LoginLog } from '../../../models/api/modules/moduleApi'
import { roleLabel } from '../../../models/types/account/auth'

function timeLabel(value?: string | null) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('vi-VN', {
    dateStyle: 'medium', timeStyle: 'short',
  }).format(new Date(value))
}

function AdminLoginLogsPage() {
  const { token } = useAuth()
  const [items, setItems] = useState<LoginLog[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!token) return
    let cancelled = false
    moduleApi.loginLogs(token)
      .then((list) => { if (!cancelled) setItems(list) })
      .catch((err: unknown) => {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Không thể tải nhật ký đăng nhập.')
        }
      })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [token])

  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Nhật ký đăng nhập</h1>
          <p>Theo dõi các lần đăng nhập vào hệ thống để phát hiện truy cập bất thường.</p>
        </div>
      </div>
      {error && <div className="alert error" role="alert">{error}</div>}
      {loading && <p className="loading-note">Đang tải nhật ký đăng nhập...</p>}
      {!loading && !error && items.length === 0 && (
        <div className="empty-state">
          <Icon name="clock" />
          <h3>Chưa có lượt đăng nhập nào</h3>
          <p>Nhật ký sẽ xuất hiện khi có tài khoản đăng nhập vào hệ thống.</p>
        </div>
      )}
      {items.length > 0 && (
        <section className="surface work-panel">
          <div className="table-wrap">
            <table className="billing-table">
              <thead>
                <tr>
                  <th>Thời gian</th><th>Tài khoản</th><th>Vai trò</th>
                  <th>Kết quả</th><th>Địa chỉ IP</th><th>Thiết bị</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => {
                  const ok = item.success
                    ?? (item.status ? item.status === 'SUCCESS' : null)
                  return (
                    <tr key={item.id}>
                      <td>{timeLabel(item.createdAt ?? item.loginAt)}</td>
                      <td>
                        {item.fullName || item.userName || item.email
                          || (item.userId ? `Tài khoản #${item.userId}` : '—')}
                        {item.email && (item.fullName || item.userName)
                          ? <span className="tiny muted"> · {item.email}</span> : null}
                      </td>
                      <td>{item.role ? roleLabel(item.role) : '—'}</td>
                      <td>
                        {ok === null
                          ? <span className="status neutral">{item.status || 'Đã ghi nhận'}</span>
                          : ok
                            ? <span className="status">Đăng nhập thành công</span>
                            : <span className="status rejected">Đăng nhập thất bại</span>}
                      </td>
                      <td>{item.ipAddress || '—'}</td>
                      <td className="tiny muted">{item.userAgent || '—'}</td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        </section>
      )}
    </WorkspaceShell>
  )
}
export default AdminLoginLogsPage
