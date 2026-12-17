import { Link } from 'react-router-dom'
import { useRoomDetailController } from '../../../controllers/listing/useRoomDetailController'
import PublicRoomPhotos from '../../components/listing/PublicRoomPhotos'
import Icon from '../../components/Icon'
import { useEffect, useState } from 'react'
import { useReportRoom, useRoomAmenities } from '../../../controllers/modules/useModulePages'
import FavoriteButton from '../../components/listing/FavoriteButton'
import {
  useFavoriteState, useContactForm,
} from '../../../controllers/listing/useEngagement'
import { useAuth } from '../../../controllers/account/useAuth'
import { billingApi } from '../../../models/api/billing/billingApi'
import {
  getRoomEstimate, getRoomReviews,
  type RoomEstimate, type RoomReviews,
} from '../../../models/api/listing/roomApi'
import { engagementApi } from '../../../models/api/listing/engagementApi'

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
  const [estimate, setEstimate] = useState<RoomEstimate | null>(null)
  const [reviews, setReviews] = useState<RoomReviews | null>(null)
  const [chatMessage, setChatMessage] = useState(
    'Em chào anh/chị, em muốn hỏi thêm về phòng này ạ.')
  const [chatError, setChatError] = useState('')
  const [chatNotice, setChatNotice] = useState('')
  const [chatSending, setChatSending] = useState(false)

  useEffect(() => {
    if (!room) return
    let cancelled = false
    getRoomEstimate(room.id)
      .then((data) => { if (!cancelled) setEstimate(data) })
      .catch(() => { if (!cancelled) setEstimate(null) })
    getRoomReviews(room.id)
      .then((data) => { if (!cancelled) setReviews(data) })
      .catch(() => { if (!cancelled) setReviews(null) })
    return () => { cancelled = true }
  }, [room])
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
                  {room.distanceKm != null && (
                    <div>
                      <Icon name="pin" />
                      <span>Khoảng cách tới trường</span>
                      <strong>{room.distanceKm.toLocaleString('vi-VN')} km</strong>
                    </div>
                  )}
                  {(reviews?.averageRating ?? room.averageRating) != null && (
                    <div>
                      <Icon name="check" />
                      <span>Điểm đánh giá</span>
                      <strong>
                        {(reviews?.averageRating ?? room.averageRating)!
                          .toLocaleString('vi-VN', { maximumFractionDigits: 1 })}/5
                        {(reviews?.reviewCount ?? room.reviewCount)
                          ? ` (${reviews?.reviewCount ?? room.reviewCount} đánh giá)` : ''}
                      </strong>
                    </div>
                  )}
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
              {estimate && (
                <section className="detail-section">
                  <h2>Ước tính chi phí tháng đầu</h2>
                  <div className="estimate-list">
                    <div><span>Giá thuê tháng đầu</span><span>{formatPrice(estimate.monthlyRent)}</span></div>
                    <div><span>Tiền cọc</span><span>{formatPrice(estimate.deposit)}</span></div>
                    <div><span>Điện dự kiến</span><span>{formatPrice(estimate.estimatedElectric)}</span></div>
                    <div><span>Nước dự kiến</span><span>{formatPrice(estimate.estimatedWater)}</span></div>
                    {Array.isArray(estimate.serviceFees)
                      ? estimate.serviceFees.map((fee, index) => (
                        <div key={index}>
                          <span>{fee.name || 'Phí dịch vụ'}</span>
                          <span>{formatPrice(fee.amount)}</span>
                        </div>
                      ))
                      : (
                        <div><span>Phí dịch vụ</span><span>{formatPrice(estimate.serviceFees)}</span></div>
                      )}
                    <div>
                      <span>Tổng tháng đầu dự kiến</span>
                      <span className="price">{formatPrice(estimate.firstMonthTotal)}</span>
                    </div>
                  </div>
                  {estimate.note && <p className="tiny muted gutter">{estimate.note}</p>}
                </section>
              )}
              <section className="detail-section">
                <h2>Địa chỉ</h2>
                <p className="address"><Icon name="pin" /> {room.address}</p>
                {room.latitude != null && room.longitude != null && (
                  <iframe
                    className="map-frame gutter"
                    title={`Bản đồ vị trí phòng ${room.title}`}
                    loading="lazy"
                    src={`https://www.openstreetmap.org/export/embed.html?bbox=${room.longitude - 0.01}%2C${room.latitude - 0.01}%2C${room.longitude + 0.01}%2C${room.latitude + 0.01}&layer=mapnik&marker=${room.latitude}%2C${room.longitude}`}
                  />
                )}
              </section>
              <section className="detail-section">
                <h2>Đánh giá của người đã thuê</h2>
                {reviews && reviews.averageRating != null && (
                  <p>
                    Điểm trung bình {reviews.averageRating
                      .toLocaleString('vi-VN', { maximumFractionDigits: 1 })}/5
                    {reviews.reviewCount ? ` từ ${reviews.reviewCount} đánh giá` : ''}.
                  </p>
                )}
                {(!reviews || reviews.reviews.length === 0) && (
                  <p className="muted">Phòng này chưa có đánh giá nào.</p>
                )}
                <div className="stack gutter">
                  {reviews?.reviews.map((review) => (
                    <article key={review.id} className="billing-card">
                      <div className="row between">
                        <span>
                          {review.reviewerName || review.fullName
                            || review.studentName || 'Người đã thuê'}
                        </span>
                        <span className="status">{review.rating}/5 sao</span>
                      </div>
                      {review.comment && <p>{review.comment}</p>}
                      {review.createdAt && (
                        <p className="tiny muted">
                          {new Intl.DateTimeFormat('vi-VN', { dateStyle: 'medium' })
                            .format(new Date(review.createdAt))}
                        </p>
                      )}
                    </article>
                  ))}
                </div>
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
              <div className="contact-box">
                <h3>Nhắn tin chủ trọ</h3>
                {chatError && <div className="alert error" role="alert">{chatError}</div>}
                {chatNotice && (
                  <div className="alert success" role="status">
                    {chatNotice} <Link to="/messages">Mở Tin nhắn</Link>
                  </div>
                )}
                {contact.user ? (
                  <form onSubmit={(e) => {
                    e.preventDefault()
                    if (!token) return
                    setChatError('')
                    setChatNotice('')
                    setChatSending(true)
                    void engagementApi.createConversation(token, room.id, chatMessage.trim())
                      .then(() => setChatNotice('Đã gửi tin nhắn tới chủ trọ.'))
                      .catch((err: unknown) => setChatError(
                        err instanceof Error ? err.message : 'Không thể gửi tin nhắn.'))
                      .finally(() => setChatSending(false))
                  }}>
                    <div className="field">
                      <label htmlFor="chat-message">Nội dung tin nhắn</label>
                      <textarea id="chat-message" value={chatMessage} required
                        maxLength={2000}
                        onChange={(e) => setChatMessage(e.target.value)} />
                    </div>
                    <button type="submit" className="btn block" disabled={chatSending}>
                      <Icon name="mail" /> {chatSending ? 'Đang gửi...' : 'Nhắn tin chủ trọ'}
                    </button>
                  </form>
                ) : (
                  <p className="tiny muted">
                    <Link to="/login">Đăng nhập</Link> để nhắn tin trực tiếp với chủ trọ.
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
