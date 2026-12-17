import { useState } from 'react'
import { useAdminDashboardController } from '../../../controllers/listing/useAdminDashboardController'
import { usePublicRoomPhotosController } from '../../../controllers/listing/usePublicRoomPhotosController'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'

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

function AdminDashboardPage() {
  const { rooms, loading, error, notice, processingId, handleModeration, handleRemove } =
    useAdminDashboardController()
  const [removeReasons, setRemoveReasons] = useState<Record<number, string>>({})
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Kiểm duyệt tin đăng</h1>
          <p>Xem xét các tin đăng phòng trọ trước khi hiển thị công khai.</p>
        </div>
      </div>
      <div className="list-head">
        <h2>Danh sách chờ duyệt</h2>
        <span className="status pending">{rooms.length} tin chờ duyệt</span>
      </div>
      {loading && <p className="loading-note">Đang tải danh sách...</p>}
      {error && <div className="alert error" role="alert">{error}</div>}
      {notice && <div className="alert success" role="status">{notice}</div>}
      {!loading && !error && rooms.length === 0 && (
        <div className="empty-state">
          <Icon name="check" />
          <h3>Hiện không có tin đăng nào chờ duyệt</h3>
          <p>Tin mới của chủ trọ sẽ xuất hiện tại đây.</p>
        </div>
      )}
      <div className="moderation-list">
        {rooms.map((room) => (
          <article className="surface moderation-card" key={room.id}>
            <RoomThumb roomId={room.id} />
            <div className="moderation-data">
              <div className="row">
                <span className="status pending">Chờ duyệt</span>
                <span className="tiny muted">Phòng #{room.id} · Chủ trọ #{room.landlordId}</span>
              </div>
              <h3>{room.title}</h3>
              <p className="address"><Icon name="pin" /> {room.address}</p>
              <div className="row">
                <span className="price">
                  {Number(room.price).toLocaleString('vi-VN')} đ <span className="per">/tháng</span>
                </span>
                <span className="facts-inline">
                  <span><Icon name="area" /> {room.areaSqm} m²</span>
                  <span><Icon name="users" /> {room.maxOccupants} người</span>
                </span>
              </div>
              <p className="tiny">{room.description || 'Chưa có mô tả'}</p>
            </div>
            <div className="mod-actions">
              <button type="button" className="btn" disabled={processingId !== null}
                onClick={() => handleModeration(room.id, 'approve')}>
                <Icon name="check" />
                {processingId === room.id ? 'Đang xử lý...' : 'Duyệt tin'}
              </button>
              <button type="button" className="btn danger" disabled={processingId !== null}
                onClick={() => handleModeration(room.id, 'reject')}>
                <Icon name="x" /> Từ chối
              </button>
              <div className="field">
                <label htmlFor={`remove-reason-${room.id}`}>Lý do gỡ tin vi phạm</label>
                <input id={`remove-reason-${room.id}`}
                  placeholder="Ví dụ: Thông tin sai sự thật"
                  value={removeReasons[room.id] ?? ''}
                  onChange={(e) => setRemoveReasons({
                    ...removeReasons, [room.id]: e.target.value })} />
              </div>
              <button type="button" className="btn danger" disabled={processingId !== null}
                onClick={() => void handleRemove(room.id, removeReasons[room.id] ?? '')}>
                <Icon name="x" /> Gỡ tin vi phạm
              </button>
            </div>
          </article>
        ))}
      </div>
    </WorkspaceShell>
  )
}
export default AdminDashboardPage
