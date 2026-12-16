import { useState } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import { useAdminVerificationsPage } from '../../../controllers/modules/useModulePages'

function AdminVerificationsPage() {
  const { data, loading, error, notice, review } = useAdminVerificationsPage()
  const [reasons, setReasons] = useState<Record<number, string>>({})
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Duyệt hồ sơ chủ trọ</h1>
          <p>Xem xét hồ sơ xác minh trước khi chủ trọ được đăng tin công khai.</p>
        </div>
        <span className="status pending">{data?.length ?? 0} hồ sơ chờ duyệt</span>
      </div>
      {loading && <p className="loading-note">Đang tải hồ sơ...</p>}
      {error && <div className="alert error" role="alert">{error}</div>}
      {notice && <div className="alert success" role="status">{notice}</div>}
      {data && data.length === 0 && !loading && (
        <div className="empty-state"><h3>Không có hồ sơ chờ duyệt</h3>
        <p>Hồ sơ chủ trọ gửi lên sẽ hiện tại đây.</p></div>
      )}
      <div className="moderation-list">
        {data?.map((item) => (
          <section key={item.id} className="surface work-panel">
            <div className="row between">
              <h3>{item.fullName}</h3>
              <span className="status pending">Chờ duyệt</span>
            </div>
            <p className="tiny muted">
              {item.landlordEmail} · {item.phone}
              {item.idCardNumber ? ` · CCCD ${item.idCardNumber}` : ''} · {item.address}
            </p>
            {item.documentNote && <p>{item.documentNote}</p>}
            <div className="field gutter">
              <label htmlFor={`reason-${item.id}`}>Lý do hoặc nhận xét</label>
              <input id={`reason-${item.id}`}
                placeholder="Bắt buộc ghi lý do khi từ chối"
                value={reasons[item.id] ?? ''}
                onChange={(e) => setReasons((p) => ({ ...p, [item.id]: e.target.value }))} />
            </div>
            <div className="row gutter">
              <button type="button" className="btn"
                onClick={() => void review(item.id, true, reasons[item.id] ?? '')}>
                Duyệt hồ sơ
              </button>
              <button type="button" className="btn danger"
                onClick={() => void review(item.id, false, reasons[item.id] ?? '')}>
                Từ chối
              </button>
            </div>
          </section>
        ))}
      </div>
    </WorkspaceShell>
  )
}
export default AdminVerificationsPage
