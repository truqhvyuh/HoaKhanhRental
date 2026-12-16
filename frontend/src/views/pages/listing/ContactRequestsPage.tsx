import { Link } from 'react-router-dom'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import {
  useMyContactRequestsPage, contactStatusLabel, formatDateTime,
} from '../../../controllers/listing/useEngagement'

function ContactRequestsPage() {
  const { items, loading, error } = useMyContactRequestsPage()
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
