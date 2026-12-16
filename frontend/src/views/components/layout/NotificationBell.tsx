import { Link } from 'react-router-dom'
import { useUnreadNotificationCount } from '../../../controllers/listing/useEngagement'
import Icon from '../Icon'

function NotificationBell() {
  const count = useUnreadNotificationCount()
  return (
    <Link to="/notifications" className="bell-btn"
      aria-label={count > 0 ? `Thông báo, ${count} chưa đọc` : 'Thông báo'}>
      <Icon name="bell" />
      {count > 0 && (
        <span className="bell-badge">{count > 99 ? '99+' : count}</span>
      )}
    </Link>
  )
}
export default NotificationBell
