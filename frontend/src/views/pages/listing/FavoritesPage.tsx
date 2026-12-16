import { Link } from 'react-router-dom'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import {
  useFavoritesPage, formatPrice, roomStatusLabel,
} from '../../../controllers/listing/useEngagement'

function FavoritesPage() {
  const { items, loading, error, notice, remove } = useFavoritesPage()
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Phòng đã lưu</h1>
          <p>Những phòng bạn đã lưu để xem lại và so sánh trước khi liên hệ chủ trọ.</p>
        </div>
        <Link to="/" className="btn secondary"><Icon name="search" /> Tìm thêm phòng</Link>
      </div>
      {error && <div className="alert error" role="alert">{error}</div>}
      {notice && <div className="alert success" role="status">{notice}</div>}
      {loading && <p className="loading-note">Đang tải phòng đã lưu...</p>}
      {!loading && !error && items.length === 0 && (
        <div className="empty-state">
          <Icon name="heart" />
          <h3>Chưa có phòng nào được lưu</h3>
          <p>Bấm biểu tượng trái tim trên thẻ phòng để lưu lại tại đây.</p>
          <Link to="/" className="btn secondary">Xem danh sách phòng</Link>
        </div>
      )}
      {!loading && items.length > 0 && (
        <div className="room-grid favorites-grid">
          {items.map((room) => (
            <article className="surface room-card" key={room.roomId}>
              <div className={'photo room-photo' + (room.photoUrl ? '' : ' empty')}>
                {room.photoUrl
                  ? <img src={room.photoUrl} alt={`Ảnh phòng ${room.title}`} loading="lazy" />
                  : <Icon name="home" />}
                <span className="status">{roomStatusLabel(room)}</span>
              </div>
              <div className="room-content">
                <h3>{room.title}</h3>
                <p className="address"><Icon name="pin" /> {room.address}</p>
                <div className="facts-inline">
                  <span><Icon name="area" /> {room.areaSqm} m²</span>
                  <span><Icon name="users" /> {room.maxOccupants} người</span>
                </div>
                <div className="room-footer">
                  <span className="price">{formatPrice(room.price)} <span className="per">/tháng</span></span>
                  <Link to={`/rooms/${room.roomId}`} className="arrow-link">
                    Chi tiết <Icon name="arrow" />
                  </Link>
                </div>
                <button type="button" className="btn danger small block"
                  onClick={() => void remove(room.roomId)}>
                  <Icon name="heart" filled /> Bỏ lưu phòng này
                </button>
              </div>
            </article>
          ))}
        </div>
      )}
    </WorkspaceShell>
  )
}
export default FavoritesPage
