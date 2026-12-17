import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getRoomEstimate, getRoomReviews } from '../../../models/api/listing/roomApi'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import {
  useFavoritesPage, formatPrice, roomStatusLabel,
} from '../../../controllers/listing/useEngagement'

interface CompareExtra {
  firstMonthTotal: number | null
  averageRating: number | null
  reviewCount: number | null
}

function FavoritesPage() {
  const { items, loading, error, notice, remove } = useFavoritesPage()
  const [extras, setExtras] = useState<Record<number, CompareExtra>>({})

  useEffect(() => {
    let cancelled = false
    void Promise.all(items.map(async (room) => {
      const [estimate, reviews] = await Promise.all([
        getRoomEstimate(room.roomId).catch(() => null),
        room.averageRating == null
          ? getRoomReviews(room.roomId).catch(() => null)
          : Promise.resolve(null),
      ])
      return [room.roomId, {
        firstMonthTotal: estimate?.firstMonthTotal ?? null,
        averageRating: room.averageRating ?? reviews?.averageRating ?? null,
        reviewCount: room.reviewCount ?? reviews?.reviewCount ?? null,
      }] as const
    })).then((entries) => {
      if (!cancelled) setExtras(Object.fromEntries(entries))
    })
    return () => { cancelled = true }
  }, [items])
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
        <section className="surface work-panel">
          <h2 className="panel-heading">Bảng so sánh phòng đã lưu</h2>
          <div className="table-wrap">
            <table className="billing-table compare-table">
              <thead>
                <tr>
                  <th>Phòng</th><th>Giá thuê/tháng</th><th>Diện tích</th>
                  <th>Số người ở</th><th>Khoảng cách tới trường</th>
                  <th>Điểm đánh giá</th><th>Ước tính tháng đầu</th><th>Trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {items.map((room) => {
                  const extra = extras[room.roomId]
                  return (
                    <tr key={room.roomId}>
                      <td>
                        <Link to={`/rooms/${room.roomId}`} className="arrow-link">
                          {room.title}
                        </Link>
                        <p className="tiny muted">{room.address}</p>
                      </td>
                      <td>{formatPrice(room.price)}</td>
                      <td>{room.areaSqm} m²</td>
                      <td>{room.maxOccupants} người</td>
                      <td>
                        {room.distanceKm != null
                          ? `${room.distanceKm.toLocaleString('vi-VN')} km` : 'Chưa có dữ liệu'}
                      </td>
                      <td>
                        {extra?.averageRating != null
                          ? `${extra.averageRating.toLocaleString('vi-VN', { maximumFractionDigits: 1 })}/5`
                            + (extra.reviewCount ? ` (${extra.reviewCount} đánh giá)` : '')
                          : 'Chưa có đánh giá'}
                      </td>
                      <td>
                        {extra?.firstMonthTotal != null
                          ? formatPrice(extra.firstMonthTotal) : 'Đang cập nhật'}
                      </td>
                      <td><span className="status neutral">{roomStatusLabel(room)}</span></td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        </section>
      )}
      {!loading && items.length > 0 && (
        <div className="room-grid favorites-grid gutter">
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
                  {room.distanceKm != null && (
                    <span><Icon name="pin" /> Cách trường {room.distanceKm.toLocaleString('vi-VN')} km</span>
                  )}
                  {extras[room.roomId]?.averageRating != null && (
                    <span>
                      <Icon name="check" /> {extras[room.roomId].averageRating!
                        .toLocaleString('vi-VN', { maximumFractionDigits: 1 })}/5
                    </span>
                  )}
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
