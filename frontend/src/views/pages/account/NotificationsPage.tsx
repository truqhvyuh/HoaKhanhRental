import { Link } from 'react-router-dom'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import {
  useNotificationsPage, formatDateTime,
} from '../../../controllers/listing/useEngagement'

function NotificationsPage() {
  const { items, unreadCount, loading, error, markRead, markAllRead } =
    useNotificationsPage()
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Thông báo</h1>
          <p>
            {unreadCount > 0
              ? `Bạn có ${unreadCount} thông báo chưa đọc.`
              : 'Tin duyệt, hồ sơ xác minh, yêu cầu liên hệ và báo cáo tin.'}
          </p>
        </div>
        {unreadCount > 0 && (
          <button type="button" className="btn secondary"
            onClick={() => void markAllRead()}>
            <Icon name="check" /> Đánh dấu đã đọc tất cả
          </button>
        )}
      </div>
      {error && <div className="alert error" role="alert">{error}</div>}
      {loading && <p className="loading-note">Đang tải thông báo...</p>}
      {!loading && !error && items.length === 0 && (
        <div className="empty-state">
          <Icon name="bell" />
          <h3>Chưa có thông báo nào</h3>
          <p>Thông báo về tin đăng, hồ sơ và yêu cầu liên hệ sẽ hiện tại đây.</p>
        </div>
      )}
      {!loading && items.length > 0 && (
        <div className="stack">
          {items.map((item) => (
            <section
              className={'surface work-panel notification-card'
                + (item.read ? '' : ' unread')}
              key={item.id}>
              <span className="notification-dot" aria-hidden="true" />
              <div className="notification-body">
                <h2>{item.title}</h2>
                {item.body && <p>{item.body}</p>}
                <p className="tiny muted">{formatDateTime(item.createdAt)}</p>
                <div className="row">
                  {item.link && (
                    <Link to={item.link} className="arrow-link"
                      onClick={() => void markRead(item.id)}>
                      Mở mục liên quan <Icon name="arrow" />
                    </Link>
                  )}
                  {!item.read && (
                    <button type="button" className="btn secondary small"
                      onClick={() => void markRead(item.id)}>
                      Đánh dấu đã đọc
                    </button>
                  )}
                </div>
              </div>
              {!item.read && <span className="status pending">Chưa đọc</span>}
            </section>
          ))}
        </div>
      )}
    </WorkspaceShell>
  )
}
export default NotificationsPage
