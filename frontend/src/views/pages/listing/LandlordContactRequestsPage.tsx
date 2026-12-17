import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import {
  useLandlordContactRequestsPage, contactStatusLabel, formatDateTime,
} from '../../../controllers/listing/useEngagement'

function LandlordContactRequestsPage() {
  const { items, loading, error, notice, handle } =
    useLandlordContactRequestsPage()
  const pending = items.filter((i) => i.status === 'PENDING').length
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Yêu cầu liên hệ tới phòng của tôi</h1>
          <p>
            {pending > 0
              ? `Có ${pending} yêu cầu đang chờ bạn phản hồi.`
              : 'Người thuê gửi yêu cầu liên hệ và hẹn xem phòng tại đây.'}
          </p>
        </div>
      </div>
      {error && <div className="alert error" role="alert">{error}</div>}
      {notice && <div className="alert success" role="status">{notice}</div>}
      {loading && <p className="loading-note">Đang tải yêu cầu liên hệ...</p>}
      {!loading && !error && items.length === 0 && (
        <div className="empty-state">
          <Icon name="mail" />
          <h3>Chưa có yêu cầu nào</h3>
          <p>Khi người thuê quan tâm tới phòng của bạn, yêu cầu sẽ hiện tại đây.</p>
        </div>
      )}
      {!loading && items.length > 0 && (
        <div className="stack">
          {items.map((item) => (
            <section className="surface work-panel contact-card" key={item.id}>
              <div className="contact-head">
                <div>
                  <h2>{item.roomTitle}</h2>
                  <p className="tiny muted">
                    {item.senderName} · {item.senderEmail}
                  </p>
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
              {item.status !== 'RESOLVED' && (
                <div className="row">
                  {item.status === 'PENDING' && (
                    <button type="button" className="btn small"
                      onClick={() => void handle(item.id, 'CONTACTED')}>
                      <Icon name="check" /> Đã liên hệ
                    </button>
                  )}
                  <button type="button" className="btn secondary small"
                    onClick={() => void handle(item.id, 'RESOLVED')}>
                    Đánh dấu đã xử lý
                  </button>
                </div>
              )}
            </section>
          ))}
        </div>
      )}
    </WorkspaceShell>
  )
}
export default LandlordContactRequestsPage
