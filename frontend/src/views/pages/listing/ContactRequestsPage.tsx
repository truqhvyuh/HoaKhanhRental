import { useState } from 'react'
import { Link } from 'react-router-dom'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import {
  useMyContactRequestsPage, contactStatusLabel, formatDateTime,
} from '../../../controllers/listing/useEngagement'

function ContactRequestsPage() {
  const { items, loading, error, notice, reschedule, cancel, accept } =
    useMyContactRequestsPage()
  const [editingId, setEditingId] = useState<number | null>(null)
  const [preferredTime, setPreferredTime] = useState('')
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Yêu cầu liên hệ đã gửi</h1>
          <p>Theo dõi các yêu cầu liên hệ và hẹn xem phòng bạn đã gửi cho chủ trọ.</p>
        </div>
        <Link to="/" className="btn secondary"><Icon name="search" /> Tìm phòng</Link>
      </div>
      {error && <div className="alert error" role="alert">{error}</div>}
      {notice && <div className="alert success" role="status">{notice}</div>}
      {loading && <p className="loading-note">Đang tải yêu cầu liên hệ...</p>}
      {!loading && !error && items.length === 0 && (
        <div className="empty-state">
          <Icon name="mail" />
          <h3>Chưa gửi yêu cầu nào</h3>
          <p>Mở trang chi tiết một phòng và gửi yêu cầu liên hệ cho chủ trọ.</p>
          <Link to="/" className="btn secondary">Xem danh sách phòng</Link>
        </div>
      )}
      {!loading && items.length > 0 && (
        <div className="stack">
          {items.map((item) => (
            <section className="surface work-panel contact-card" key={item.id}>
              <div className="contact-head">
                <div>
                  <h2>{item.roomTitle}</h2>
                  <p className="tiny muted">Chủ trọ: {item.landlordName}</p>
                </div>
                <span className={'status' + (item.status === 'PENDING' ? ' pending' : '')}>
                  {contactStatusLabel(item.status)}
                </span>
              </div>
              <p className="contact-message">{item.message}</p>
              <div className="facts-inline">
                <span><Icon name="clock" /> Hẹn xem: {formatDateTime(item.preferredTime)}</span>
                <span>Gửi lúc {formatDateTime(item.createdAt)}</span>
              </div>
              {!['CANCELLED', 'RESOLVED'].includes(item.status) && (
                <>
                  {item.status === 'RESCHEDULED' && (
                    <button type="button" className="btn small"
                      onClick={() => void accept(item.id)}>
                      <Icon name="check" /> Xác nhận lịch mới
                    </button>
                  )}
                  {editingId === item.id ? (
                    <form className="row" onSubmit={(e) => {
                      e.preventDefault()
                      void reschedule(item.id, preferredTime)
                        .then(() => { setEditingId(null); setPreferredTime('') })
                    }}>
                      <div className="field">
                        <label htmlFor={`reschedule-${item.id}`}>Thời gian mới</label>
                        <input id={`reschedule-${item.id}`} type="datetime-local"
                          required value={preferredTime}
                          onChange={(e) => setPreferredTime(e.target.value)} />
                      </div>
                      <button type="submit" className="btn small">
                        Gửi lịch mới
                      </button>
                      <button type="button" className="btn secondary small"
                        onClick={() => { setEditingId(null); setPreferredTime('') }}>
                        Hủy
                      </button>
                    </form>
                  ) : (
                    <div className="row">
                      <button type="button" className="btn secondary small"
                        onClick={() => {
                          setEditingId(item.id)
                          setPreferredTime(item.preferredTime?.slice(0, 16) ?? '')
                        }}>
                        Đổi lịch
                      </button>
                      <button type="button" className="btn danger small"
                        onClick={() => void cancel(item.id)}>
                        Hủy lịch xem
                      </button>
                    </div>
                  )}
                </>
              )}
              <Link to={`/rooms/${item.roomId}`} className="arrow-link">
                Xem phòng <Icon name="arrow" />
              </Link>
            </section>
          ))}
        </div>
      )}
    </WorkspaceShell>
  )
}
export default ContactRequestsPage
