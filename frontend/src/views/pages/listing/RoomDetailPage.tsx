import { Link } from 'react-router-dom'
import { useRoomDetailController } from '../../../controllers/listing/useRoomDetailController'
import PublicRoomPhotos from '../../components/listing/PublicRoomPhotos'
import Icon from '../../components/Icon'
import { useState } from 'react'
import { useReportRoom, useRoomAmenities } from '../../../controllers/modules/useModulePages'
import FavoriteButton from '../../components/listing/FavoriteButton'
import {
  useFavoriteState, useContactForm,
} from '../../../controllers/listing/useEngagement'
import { useAuth } from '../../../controllers/account/useAuth'
import { billingApi } from '../../../models/api/billing/billingApi'

function RoomDetailPage() {
  const { loading, error, room, formatPrice } = useRoomDetailController()
  const amenities = useRoomAmenities(room?.id ?? null)
  const reportCtl = useReportRoom()
  const [reportReason, setReportReason] = useState('Thông tin không đúng')
  const [reportDetail, setReportDetail] = useState('')
  const favorites = useFavoriteState()
  const contact = useContactForm()
  const [contactMessage, setContactMessage] = useState(
    'Em chào anh/chị, em muốn hỏi thêm về phòng này và hẹn lịch xem phòng.')
  const [preferredTime, setPreferredTime] = useState('')
  const { token } = useAuth()
  const [reservationDeposit, setReservationDeposit] = useState('')
  const [preferredMoveIn, setPreferredMoveIn] = useState('')
  const [reservationError, setReservationError] = useState('')
  const [reservationNotice, setReservationNotice] = useState('')
  return (
    <main className="wrap">
      <nav className="breadcrumb">
        <Link to="/">Tìm phòng</Link>
        <Icon name="chev" />
        <span>Chi tiết phòng</span>
      </nav>
      {loading && <p className="loading-note">Đang tải thông tin phòng trọ...</p>}
      {!loading && error && (
        <div className="empty-state">
          <Icon name="info" />
          <h3>{error}</h3>
          <p>Phòng có thể đã bị ẩn hoặc không còn tồn tại.</p>
          <Link to="/" className="btn secondary">Quay lại danh sách phòng</Link>
        </div>
      )}
      {!loading && !error && room && (
        <>
          <div className="detail-title">
            <span className="status">Còn phòng</span>
            <h1>{room.title}</h1>
            <p className="address"><Icon name="pin" /> {room.address}</p>
          </div>
          <div className="detail-columns">
            <div>
              <PublicRoomPhotos roomId={room.id} />
              <section className="detail-section">
                <h2>Thông tin phòng trọ</h2>
                <div className="fact-grid">
                  <div>
                    <Icon name="area" />
                    <span>Diện tích</span>
                    <strong>{room.areaSqm} m²</strong>
                  </div>
                  <div>
                    <Icon name="users" />
                    <span>Số người tối đa</span>
                    <strong>{room.maxOccupants} người</strong>
                  </div>
                  <div>
                    <Icon name="pin" />
                    <span>Khu vực</span>
                    <strong>{room.areaName || 'Chưa cập nhật'}</strong>
                  </div>
                </div>
              </section>
              {amenities.length > 0 && (
                <section className="detail-section">
                  <h2>Tiện nghi</h2>
                  <div className="row">
                    {amenities.map((amenity) => (
                      <span key={amenity.id} className="status">{amenity.name}</span>
                    ))}
                  </div>
                </section>
              )}
              <section className="detail-section">
                <h2>Mô tả phòng</h2>
                <p>{room.description || 'Chưa có mô tả phòng trọ.'}</p>
              </section>
              <section className="detail-section">
                <h2>Địa chỉ</h2>
                <p className="address"><Icon name="pin" /> {room.address}</p>
              </section>
              <section className="detail-section report-section">
                <h2>Báo cáo tin đăng</h2>
                {reportCtl.error && (
                  <div className="alert error" role="alert">{reportCtl.error}</div>
                )}
                {reportCtl.notice && (
                  <div className="alert success" role="status">{reportCtl.notice}</div>
                )}
                {reportCtl.user ? (
                  <form onSubmit={(e) => {
                    e.preventDefault()
                    void reportCtl.report(room.id, reportReason, reportDetail)
                  }}>
                    <div className="field">
                      <label htmlFor="report-reason">Lý do báo cáo</label>
                      <select id="report-reason" value={reportReason}
                        onChange={(e) => setReportReason(e.target.value)}>
                        <option>Thông tin không đúng</option>
                        <option>Giá không đúng thực tế</option>
                        <option>Ảnh không đúng phòng</option>
                        <option>Tin giả hoặc lừa đảo</option>
                        <option>Nội dung không phù hợp</option>
                      </select>
                    </div>
                    <div className="field">
                      <label htmlFor="report-detail">Chi tiết</label>
                      <textarea id="report-detail" value={reportDetail}
                        placeholder="Mô tả ngắn vấn đề của tin đăng"
                        onChange={(e) => setReportDetail(e.target.value)} />
                    </div>
                    <button type="submit" className="btn danger block">
                      Gửi báo cáo
                    </button>
                  </form>
                ) : (
                  <p className="tiny muted">
                    <Link to="/login">Đăng nhập</Link> để báo cáo tin đăng vi phạm.
                  </p>
                )}
              </section>
            </div>
            <aside className="surface price-box">
              <h3>Giá thuê mỗi tháng</h3>
              <div className="price">{formatPrice(room.price)} <span className="per">/tháng</span></div>
              <p className="gutter"><span className="status">Còn phòng</span></p>
              <FavoriteButton variant="block"
                saved={favorites.ids.includes(room.id)}
                loggedIn={Boolean(favorites.user)}
                onToggle={() => void favorites.toggle(room.id)} />
              {favorites.error && (
                <div className="alert error" role="alert">{favorites.error}</div>
              )}
              <div className="contact-box">
                <h3>Liên hệ chủ trọ</h3>
                {contact.error && (
                  <div className="alert error" role="alert">{contact.error}</div>
                )}
                {contact.notice && (
                  <div className="alert success" role="status">{contact.notice}</div>
                )}
                {contact.user ? (
                  <form onSubmit={(e) => {
                    e.preventDefault()
                    void contact.send(room.id, contactMessage, preferredTime)
                  }}>
                    <div className="field">
                      <label htmlFor="contact-message">Nội dung</label>
                      <textarea id="contact-message" value={contactMessage}
                        required maxLength={1000}
                        onChange={(e) => setContactMessage(e.target.value)} />
                    </div>
                    <div className="field">
                      <label htmlFor="contact-time">Thời gian hẹn xem phòng (không bắt buộc)</label>
                      <input id="contact-time" type="datetime-local"
                        value={preferredTime}
                        onChange={(e) => setPreferredTime(e.target.value)} />
                    </div>
                    <button type="submit" className="btn block" disabled={contact.sending}>
                      <Icon name="mail" /> Gửi yêu cầu liên hệ
                    </button>
                  </form>
                ) : (
                  <p className="tiny muted">
                    <Link to="/login">Đăng nhập</Link> để liên hệ chủ trọ và hẹn xem phòng.
                  </p>
                )}
              </div>
              {contact.user?.role === 'STUDENT' && (
                <div className="contact-box">
                  <h3>Giữ phòng</h3>
                  {reservationError && (
                    <div className="alert error" role="alert">{reservationError}</div>
                  )}
                  {reservationNotice && (
                    <div className="alert success" role="status">{reservationNotice}</div>
                  )}
                  <form onSubmit={(e) => {
                    e.preventDefault()
                    if (!token) return
                    setReservationError('')
                    setReservationNotice('')
                    void billingApi.createReservation(token, room.id, {
                      depositAmount: reservationDeposit ? Number(reservationDeposit) : 0,
                      preferredMoveIn: preferredMoveIn || null,
                      note: 'Yêu cầu giữ phòng',
                    }).then(() => {
                      setReservationNotice('Đã gửi yêu cầu giữ phòng. Chủ trọ sẽ xác nhận.')
                      setReservationDeposit('')
                      setPreferredMoveIn('')
                    }).catch((err: unknown) => {
                      setReservationError(err instanceof Error
                        ? err.message
                        : 'Gửi yêu cầu giữ phòng thất bại.')
                    })
                  }}>
                    <div className="field">
                      <label htmlFor="reservation-deposit">Tiền cọc dự kiến</label>
                      <input id="reservation-deposit" type="number" min="0"
                        value={reservationDeposit}
                        onChange={(e) => setReservationDeposit(e.target.value)} />
                    </div>
                    <div className="field">
                      <label htmlFor="reservation-move-in">Ngày dự kiến vào ở</label>
                      <input id="reservation-move-in" type="date"
                        value={preferredMoveIn}
                        onChange={(e) => setPreferredMoveIn(e.target.value)} />
                    </div>
                    <button type="submit" className="btn block secondary">
                      <Icon name="clock" /> Gửi yêu cầu giữ phòng
                    </button>
                  </form>
                </div>
              )}
              <Link to="/" className="btn secondary block">
                Xem các phòng khác <Icon name="arrow" />
              </Link>
            </aside>
          </div>
        </>
      )}
    </main>
  )
}
export default RoomDetailPage
