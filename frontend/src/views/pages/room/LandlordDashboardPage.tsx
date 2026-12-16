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
  return { label: status, cls: 'status neutral' }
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
  const { user, rooms, loading, error } = useLandlordDashboardController()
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
                  <th>Kiểm duyệt</th><th>Tình trạng</th><th></th>
                </tr>
              </thead>
              <tbody>
                {rooms.map((room) => {
                  const mod = moderation(room.moderationStatus)
                  const occ = occupancy(room.occupancyStatus)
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
