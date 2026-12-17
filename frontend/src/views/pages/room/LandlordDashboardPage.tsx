import { Link } from 'react-router-dom'
import { useLandlordDashboardController } from '../../../controllers/room/useLandlordDashboardController'
import { usePublicRoomPhotosController } from '../../../controllers/listing/usePublicRoomPhotosController'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'

function moderation(status: string) {
  if (status === 'PENDING') return { label: 'Chờ duyệt', cls: 'status pending' }
  if (status === 'APPROVED') return { label: 'Đã duyệt', cls: 'status' }
  if (status === 'REJECTED') return { label: 'Bị từ chối', cls: 'status rejected' }
  return { label: status, cls: 'status neutral' }
}
function occupancy(status: string) {
  if (status === 'AVAILABLE') return { label: 'Còn phòng', cls: 'status' }
  if (status === 'RENTED') return { label: 'Đã cho thuê', cls: 'status neutral' }
  if (status === 'MAINTENANCE') return { label: 'Đang bảo trì', cls: 'status pending' }
  return { label: status, cls: 'status neutral' }
}
function expiryLabel(value?: string | null) {
  if (!value) return null
  const date = new Date(value)
  const days = Math.ceil((date.getTime() - Date.now()) / 86400000)
  const text = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'medium' }).format(date)
  if (days < 0) return { text: `Tin đã hết hạn ${text}`, soon: true, expired: true }
  if (days <= 3) return { text: `Sắp hết hạn: ${text}`, soon: true, expired: false }
  return { text: `Hạn tin: ${text}`, soon: false, expired: false }
}

function RoomThumb({ roomId }: { roomId: number }) {
  const { photos } = usePublicRoomPhotosController(roomId)
  return (
    <div className={'photo' + (photos.length === 0 ? ' empty' : '')}>
      {photos.length > 0
        ? <img src={photos[0].url} alt="" loading="lazy" />
        : <Icon name="home" />}
    </div>
  )
}

function LandlordDashboardPage() {
  const { user, rooms, loading, error, notice, renewingId, renew } = useLandlordDashboardController()
  if (!user) return null
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Quản lý phòng trọ</h1>
          <p>Xin chào, {user.fullName}.</p>
        </div>
        <Link to="/landlord/rooms/new" className="btn"><Icon name="plus" /> Đăng tin phòng trọ</Link>
      </div>
      <section className="surface work-panel">
        <div className="list-head">
          <h2>Danh sách phòng đã đăng</h2>
          <span className="tiny muted">{rooms.length} phòng</span>
        </div>
        {notice && <div className="alert success" role="status">{notice}</div>}
        {loading && <p className="loading-note">Đang tải danh sách phòng...</p>}
        {error && <div className="alert error" role="alert">{error}</div>}
        {!loading && !error && rooms.length === 0 && (
          <div className="empty-state">
            <Icon name="home" />
            <h3>Bạn chưa đăng phòng trọ nào</h3>
            <p>Đăng tin đầu tiên để sinh viên tìm thấy phòng của bạn.</p>
            <Link to="/landlord/rooms/new" className="btn"><Icon name="plus" /> Đăng tin phòng trọ</Link>
          </div>
        )}
        {!loading && !error && rooms.length > 0 && (
          <div className="table-wrap">
            <table className="room-table">
              <thead>
                <tr>
                  <th>Phòng trọ</th><th>Giá thuê/tháng</th><th>Diện tích</th>
                  <th>Kiểm duyệt</th><th>Tình trạng</th><th>Hạn tin</th><th></th>
                </tr>
              </thead>
              <tbody>
                {rooms.map((room) => {
                  const mod = moderation(room.moderationStatus)
                  const occ = occupancy(room.occupancyStatus)
                  const expiry = expiryLabel(room.listingExpiresAt)
                  return (
                    <tr key={room.id}>
                      <td>
                        <div className="table-room">
                          <RoomThumb roomId={room.id} />
                          <div>
                            <strong>{room.title}</strong>
                            <p>#{room.id} · {room.areaName || room.address}</p>
                          </div>
                        </div>
                      </td>
                      <td className="table-price">{Number(room.price).toLocaleString('vi-VN')} đ</td>
                      <td>{room.areaSqm} m²<br /><span className="muted">{room.maxOccupants} người</span></td>
                      <td><span className={mod.cls}>{mod.label}</span></td>
                      <td>
                        <span className={occ.cls}>{occ.label}</span>
                        <br />
                        <span className="muted">{room.visibilityStatus === 'VISIBLE' ? 'Đang hiển thị' : 'Đã ẩn'}</span>
                      </td>
                      <td>
                        {expiry ? (
                          <>
                            <span className={expiry.soon ? 'status pending' : 'status neutral'}>
                              {expiry.expired ? 'Đã hết hạn' : expiry.soon ? 'Sắp hết hạn' : 'Còn hạn'}
                            </span>
                            <br />
                            <span className="muted">{expiry.text}</span>
                          </>
                        ) : (
                          <span className="muted">Chưa có hạn tin</span>
                        )}
                        <br />
                        <button type="button" className="btn small secondary"
                          disabled={renewingId !== null}
                          onClick={() => void renew(room.id)}>
                          {renewingId === room.id ? 'Đang gia hạn...' : 'Gia hạn tin'}
                        </button>
                      </td>
                      <td>
                        <Link to={`/landlord/rooms/${room.id}`} className="arrow-link">
                          Chi tiết <Icon name="arrow" />
                        </Link>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </WorkspaceShell>
  )
}
export default LandlordDashboardPage
