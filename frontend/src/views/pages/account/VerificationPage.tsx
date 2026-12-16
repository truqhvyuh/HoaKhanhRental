import { useState } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import { useVerificationPage } from '../../../controllers/modules/useModulePages'

function statusLabel(status: string) {
  if (status === 'APPROVED') return { label: 'Đã xác minh', cls: 'status' }
  if (status === 'PENDING') return { label: 'Đang chờ duyệt', cls: 'status pending' }
  if (status === 'REJECTED') return { label: 'Bị từ chối', cls: 'status rejected' }
  return { label: 'Chưa nộp hồ sơ', cls: 'status neutral' }
}

function VerificationPage() {
  const { data, loading, error, notice, submit } = useVerificationPage()
  const [form, setForm] = useState({
    fullName: '', phone: '', idCardNumber: '', address: '', documentNote: '',
  })
  const set = (key: string, value: string) =>
    setForm((prev) => ({ ...prev, [key]: value }))
  const latest = data ? statusLabel(data.latestStatus) : statusLabel('NONE')
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Xác minh hồ sơ chủ trọ</h1>
          <p>Chủ trọ được xác minh mới đăng tin công khai được. Chưa xác minh, tin tạo ra chỉ ở dạng nháp.</p>
        </div>
        <span className={latest.cls}>{latest.label}</span>
      </div>
      {loading && <p className="loading-note">Đang tải hồ sơ...</p>}
      {error && <div className="alert error" role="alert">{error}</div>}
      {notice && <div className="alert success" role="status">{notice}</div>}
      {data && !data.verified && (
        <form
          className="surface work-panel form-panel"
          onSubmit={(e) => { e.preventDefault(); void submit(form) }}
        >
          <h2>{data.latestStatus === 'REJECTED' ? 'Gửi lại hồ sơ bổ sung' : 'Nộp hồ sơ xác minh'}</h2>
          <div className="pair">
            <div className="field">
              <label htmlFor="vf-name">Họ tên chủ trọ</label>
              <input id="vf-name" required value={form.fullName}
                onChange={(e) => set('fullName', e.target.value)} />
            </div>
            <div className="field">
              <label htmlFor="vf-phone">Số điện thoại</label>
              <input id="vf-phone" required value={form.phone}
                onChange={(e) => set('phone', e.target.value)} />
            </div>
          </div>
          <div className="pair">
            <div className="field">
              <label htmlFor="vf-id">Số căn cước công dân</label>
              <input id="vf-id" value={form.idCardNumber}
                onChange={(e) => set('idCardNumber', e.target.value)} />
            </div>
            <div className="field">
              <label htmlFor="vf-address">Địa chỉ liên hệ</label>
              <input id="vf-address" required value={form.address}
                onChange={(e) => set('address', e.target.value)} />
            </div>
          </div>
          <div className="field">
            <label htmlFor="vf-note">Ghi chú giấy tờ</label>
            <textarea id="vf-note" value={form.documentNote}
              placeholder="Ví dụ: đã chuẩn bị ảnh căn cước và giấy tờ nhà trọ"
              onChange={(e) => set('documentNote', e.target.value)} />
          </div>
          <div className="form-actions">
            <button type="submit" className="btn">Gửi hồ sơ xác minh</button>
          </div>
        </form>
      )}
      {data && data.verified && (
        <div className="notice">Hồ sơ chủ trọ của bạn đã được xác minh. Bạn có thể đăng tin công khai.</div>
      )}
      {data && data.history.length > 0 && (
        <section className="surface work-panel gutter">
          <h2 className="panel-heading">Lịch sử hồ sơ</h2>
          <div className="stack">
            {data.history.map((item) => {
              const st = statusLabel(item.status)
              return (
                <div key={item.id} className="row between">
                  <div>
                    <strong>{item.fullName}</strong>
                    <p className="tiny muted">
                      Gửi ngày {new Date(item.createdAt).toLocaleDateString('vi-VN')}
                      {item.reviewReason ? ` · Nhận xét: ${item.reviewReason}` : ''}
                    </p>
                  </div>
                  <span className={st.cls}>{st.label}</span>
                </div>
              )
            })}
          </div>
        </section>
      )}
    </WorkspaceShell>
  )
}
export default VerificationPage
