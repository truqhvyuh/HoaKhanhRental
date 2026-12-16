import { useState } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import { useAdminReportsPage } from '../../../controllers/modules/useModulePages'

function AdminReportsPage() {
  const page = useAdminReportsPage()
  const [notes, setNotes] = useState<Record<number, string>>({})
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Báo cáo tin vi phạm</h1>
          <p>Tin bị 3 tài khoản khác nhau báo cáo sẽ tự ẩn chờ xử lý. Mỗi tài khoản chỉ báo một lần cho mỗi tin.</p>
        </div>
        <span className="status pending">{page.data?.length ?? 0} báo cáo chờ xử lý</span>
      </div>
      {page.error && <div className="alert error" role="alert">{page.error}</div>}
      {page.notice && <div className="alert success" role="status">{page.notice}</div>}
      {page.loading && <p className="loading-note">Đang tải báo cáo...</p>}
      {page.data && page.data.length === 0 && !page.loading && (
        <div className="empty-state"><h3>Không có báo cáo chờ xử lý</h3>
        <p>Báo cáo tin đăng từ người dùng sẽ hiện tại đây.</p></div>
      )}
      <div className="moderation-list">
        {page.data?.map((report) => (
          <section key={report.id} className="surface work-panel">
            <div className="row between">
              <h3>{report.roomTitle}</h3>
              <span className="status pending">
                {report.pendingReportCount} báo cáo đang chờ
              </span>
            </div>
            <p className="tiny muted">
              Phòng #{report.roomId} · Người báo: {report.reporterName}
              {' '}· {new Date(report.createdAt).toLocaleString('vi-VN')}
            </p>
            <p><strong>{report.reason}</strong>{report.detail ? ` — ${report.detail}` : ''}</p>
            <div className="field gutter">
              <label htmlFor={`note-${report.id}`}>Kết quả xử lý</label>
              <input id={`note-${report.id}`} placeholder="Ghi kết quả xử lý báo cáo"
                value={notes[report.id] ?? ''}
                onChange={(e) => setNotes((p) => ({ ...p, [report.id]: e.target.value }))} />
            </div>
            <div className="row gutter">
              <button type="button" className="btn"
                onClick={() => void page.resolve(report.id, 'HIDE_LISTING', notes[report.id] ?? '')}>
                Ẩn tin đăng
              </button>
              <button type="button" className="btn secondary"
                onClick={() => void page.resolve(report.id, 'RESTORE_LISTING', notes[report.id] ?? '')}>
                Hiện lại tin
              </button>
              <button type="button" className="btn danger"
                onClick={() => void page.resolve(report.id, 'DISMISS', notes[report.id] ?? '')}>
                Bỏ qua báo cáo
              </button>
            </div>
          </section>
        ))}
      </div>
    </WorkspaceShell>
  )
}
export default AdminReportsPage
