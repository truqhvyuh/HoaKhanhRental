import { Link } from 'react-router-dom'
import LandlordRoomPhotos from '../../components/listing/LandlordRoomPhotos'
import { useLandlordRoomDetailController } from '../../../controllers/room/useLandlordRoomDetailController'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import { useAssignAmenities } from '../../../controllers/modules/useModulePages'

function moderation(status: string) {
  if (status === 'DRAFT') return { label: 'Tin nháp, chưa xác minh', cls: 'status neutral' }
  if (status === 'PENDING') return { label: 'Chờ duyệt', cls: 'status pending' }
  if (status === 'APPROVED') return { label: 'Đã duyệt', cls: 'status' }
  if (status === 'REJECTED') return { label: 'Bị từ chối', cls: 'status rejected' }
  return { label: status, cls: 'status neutral' }
}

function occupancyLabel(status: string) {
  if (status === 'AVAILABLE') return 'Còn phòng'
  if (status === 'RENTED') return 'Đã có người thuê'
  if (status === 'MAINTENANCE') return 'Đang bảo trì'
  return status
}
function expiryInfo(value?: string | null) {
  if (!value) return null
  const date = new Date(value)
  const days = Math.ceil((date.getTime() - Date.now()) / 86400000)
  const text = new Intl.DateTimeFormat('vi-VN', {
    dateStyle: 'medium', timeStyle: 'short',
  }).format(date)
  return { text, soon: days <= 3, expired: days < 0 }
}

function LandlordRoomDetailPage() {
  const { token, room, loading, error, processing, actionError, actionNotice, changeStatus, renew, handleDelete } =
    useLandlordRoomDetailController()
  const amenityAssign = useAssignAmenities(room?.id ?? null)
  return (
    <WorkspaceShell>
      <nav className="breadcrumb">
        <Link to="/landlord">Quản lý phòng</Link>
        <Icon name="chev" />
        <span>Chi tiết phòng</span>
      </nav>
      {loading && <p className="loading-note">Đang tải thông tin phòng...</p>}
      {!loading && error && <div className="alert error" role="alert">{error}</div>}
      {!loading && !error && room && (
        <>
          <div className="work-heading">
            <div>
              <span className={moderation(room.moderationStatus).cls}>
                {moderation(room.moderationStatus).label}
              </span>
              <h1>{room.title}</h1>
              <p>Mã phòng: #{room.id} · {room.address}</p>
            </div>
            <Link to={`/landlord/rooms/${room.id}/edit`} className="btn secondary">Chỉnh sửa phòng</Link>
          </div>
          <div className="work-detail-grid">
            <div>
              <section className="surface work-panel">
                <h2 className="panel-heading">Thông tin phòng trọ</h2>
                <div className="info-list">
                  <div>
                    <span className="label">Giá thuê</span>
                    <strong>{Number(room.price).toLocaleString('vi-VN')} đ/tháng</strong>
                  </div>
                  <div>
                    <span className="label">Diện tích</span>
                    <strong>{room.areaSqm} m²</strong>
                  </div>
                  <div>
                    <span className="label">Số người tối đa</span>
                    <strong>{room.maxOccupants} người</strong>
                  </div>
                  <div>
                    <span className="label">Khu vực</span>
                    <strong>{room.areaName || 'Chưa cập nhật'}</strong>
                  </div>
                  <div>
                    <span className="label">Tình trạng phòng</span>
                    <strong>{occupancyLabel(room.occupancyStatus)}</strong>
                  </div>
                  <div>
                    <span className="label">Hạn tin đăng</span>
                    <strong>
                      {expiryInfo(room.listingExpiresAt)?.text || 'Chưa có hạn tin'}
                    </strong>
                    {expiryInfo(room.listingExpiresAt)?.soon && (
                      <span className="status pending">
                        {expiryInfo(room.listingExpiresAt)?.expired
                          ? 'Đã hết hạn' : 'Sắp hết hạn'}
                      </span>
                    )}
                  </div>
                  <div>
                    <span className="label">Trạng thái hiển thị</span>
                    <strong>{room.visibilityStatus === 'VISIBLE' ? 'Đang hiển thị' : 'Đã ẩn'}</strong>
                  </div>
                  <div>
                    <span className="label">Địa chỉ</span>
                    <strong>{room.address}</strong>
                  </div>
                  <div>
                    <span className="label">Mô tả phòng</span>
                    <strong>{room.description || 'Chưa có mô tả.'}</strong>
                  </div>
                </div>
              </section>
              <section className="surface work-panel gutter">
                <h2 className="panel-heading">Tiện nghi của phòng</h2>
                <p className="tiny muted">
                  Chọn tiện nghi có sẵn trong danh mục. Sửa tiện nghi của tin đang
                  hiển thị sẽ khiến tin được duyệt lại.
                </p>
                {amenityAssign.error && (
                  <div className="alert error" role="alert">{amenityAssign.error}</div>
                )}
                {amenityAssign.notice && (
                  <div className="alert success" role="status">{amenityAssign.notice}</div>
                )}
                <div className="amenity-checks">
                  {amenityAssign.catalog.map((amenity) => (
                    <label key={amenity.id} className="amenity-check">
                      <input
                        type="checkbox"
                        checked={amenityAssign.selected.includes(amenity.id)}
                        onChange={() => amenityAssign.toggle(amenity.id)}
                      />
                      {amenity.name}
                    </label>
                  ))}
                </div>
                <button type="button" className="btn gutter"
                  onClick={() => void amenityAssign.save()}>
                  Lưu tiện nghi
                </button>
              </section>
              {token && <LandlordRoomPhotos roomId={room.id} token={token} />}
            </div>
            <aside className="surface work-panel actions-panel">
              <h2>Quản lý tin đăng</h2>
              {actionError && <div className="alert error" role="alert">{actionError}</div>}
              {actionNotice && <div className="alert success" role="status">{actionNotice}</div>}
              <Link to="/landlord" className="btn secondary">
                <Icon name="back" /> Danh sách phòng
              </Link>
              <Link to={`/landlord/rooms/${room.id}/edit`} className="btn secondary">
                Chỉnh sửa phòng
              </Link>
              <button type="button" className="btn secondary" disabled={processing}
                onClick={() => changeStatus(
                  room.visibilityStatus === 'VISIBLE' ? 'HIDDEN' : 'VISIBLE',
                  room.occupancyStatus as 'AVAILABLE' | 'RENTED' | 'MAINTENANCE',
                )}>
                {room.visibilityStatus === 'VISIBLE' ? 'Ẩn tin đăng' : 'Hiện tin đăng'}
              </button>
              <button type="button" className="btn secondary" disabled={processing}
                onClick={() => changeStatus(
                  room.visibilityStatus as 'VISIBLE' | 'HIDDEN',
                  room.occupancyStatus === 'AVAILABLE' ? 'RENTED' : 'AVAILABLE',
                )}>
                {room.occupancyStatus === 'AVAILABLE'
                  ? 'Đánh dấu đã có người thuê'
                  : 'Đánh dấu còn phòng'}
              </button>
              {room.occupancyStatus !== 'MAINTENANCE' ? (
                <button type="button" className="btn secondary" disabled={processing}
                  onClick={() => changeStatus(
                    room.visibilityStatus as 'VISIBLE' | 'HIDDEN',
                    'MAINTENANCE',
                  )}>
                  Đánh dấu đang bảo trì
                </button>
              ) : (
                <span className="status pending">Đang bảo trì</span>
              )}
              <button type="button" className="btn secondary" disabled={processing}
                onClick={() => void renew()}>
                <Icon name="clock" /> Gia hạn tin
              </button>
              <button type="button" className="btn danger" disabled={processing} onClick={handleDelete}>
                {processing ? 'Đang xử lý...' : 'Xóa phòng'}
              </button>
            </aside>
          </div>
        </>
      )}
    </WorkspaceShell>
  )
}
export default LandlordRoomDetailPage
