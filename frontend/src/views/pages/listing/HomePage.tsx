import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useHomeController } from '../../../controllers/listing/useHomeController'
import PublicRoomPhotos from '../../components/listing/PublicRoomPhotos'
import Icon from '../../components/Icon'
import FavoriteButton from '../../components/listing/FavoriteButton'
import { useFavoriteState } from '../../../controllers/listing/useEngagement'
import './HomePage.css'
import RoomCover from '../../components/listing/RoomCover'
import { moduleApi } from '../../../models/api/modules/moduleApi'
import type { Amenity } from '../../../models/api/modules/moduleApi'

function HomePage() {
  const {
    draft, filters, page, result, loading, error,
    updateDraft, handleSearch, handleReset, changePage, changeSort, formatPrice,
  } = useHomeController()
  const [filterOpen, setFilterOpen] = useState(false)
  const favorites = useFavoriteState()
  const [amenityCatalog, setAmenityCatalog] = useState<Amenity[]>([])
  const [draftAmenities, setDraftAmenities] = useState<number[]>([])
  const [appliedAmenities, setAppliedAmenities] = useState<number[]>([])
  const [roomAmenityIds, setRoomAmenityIds] = useState<Record<number, number[]>>({})
  const [checkedAmenityKey, setCheckedAmenityKey] = useState('')

  useEffect(() => {
    let cancelled = false
    moduleApi.amenities()
      .then((items) => { if (!cancelled) setAmenityCatalog(items.filter((item) => item.active)) })
      .catch(() => { if (!cancelled) setAmenityCatalog([]) })
    return () => { cancelled = true }
  }, [])

  const amenityKey = result && appliedAmenities.length > 0
    ? `${result.content.map((room) => room.id).join(',')}|${appliedAmenities.join(',')}`
    : ''
  const amenityChecking = amenityKey !== '' && checkedAmenityKey !== amenityKey

  useEffect(() => {
    if (!result || amenityKey === '' || checkedAmenityKey === amenityKey) return
    let cancelled = false
    Promise.all(result.content.map(async (room) => {
      try {
        const items = await moduleApi.roomAmenities(room.id)
        return [room.id, items.map((item) => item.id)] as const
      } catch {
        return [room.id, []] as const
      }
    })).then((entries) => {
      if (!cancelled) {
        setRoomAmenityIds(Object.fromEntries(entries))
        setCheckedAmenityKey(amenityKey)
      }
    })
    return () => { cancelled = true }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [amenityKey])

  const visibleRooms = useMemo(() => {
    if (!result) return []
    const sorted = [...result.content].sort(
      (a, b) => Number(favorites.ids.includes(b.id)) - Number(favorites.ids.includes(a.id)),
    )
    if (appliedAmenities.length === 0) return sorted
    return sorted.filter((room) =>
      appliedAmenities.every((id) => roomAmenityIds[room.id]?.includes(id)),
    )
  }, [result, favorites.ids, appliedAmenities, roomAmenityIds])
  const count = visibleRooms.length
  const refreshing = loading || amenityChecking
  const [stableRooms, setStableRooms] = useState<typeof visibleRooms>([])
  const [stableHeading, setStableHeading] = useState('Danh sách phòng trọ')
  const [hasStable, setHasStable] = useState(false)
  const settledHeading = result
    ? `${appliedAmenities.length > 0 ? count : result.totalElements} phòng phù hợp`
    : 'Danh sách phòng trọ'
  useEffect(() => {
    if (result && !refreshing) {
      setStableRooms(visibleRooms)
      setStableHeading(settledHeading)
      setHasStable(true)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [result, refreshing, visibleRooms])
  const displayedRooms = refreshing && hasStable ? stableRooms : visibleRooms
  const heading = refreshing && hasStable ? stableHeading : settledHeading

  function toggleDraftAmenity(id: number) {
    setDraftAmenities((current) =>
      current.includes(id) ? current.filter((item) => item !== id) : [...current, id],
    )
  }

  function resetAll() {
    setDraftAmenities([])
    setAppliedAmenities([])
    handleReset()
  }

  const extraCount = Number(draft.maxDistanceKm !== '') + Number(draft.minArea !== '' || draft.maxArea !== '') + Number(draftAmenities.length > 0)
  const hasFilters = extraCount > 0 || [draft.keyword, draft.minPrice, draft.maxPrice,
    filters.keyword, filters.minPrice, filters.maxPrice, filters.minArea,
    filters.maxArea, filters.maxDistanceKm].some(value => value !== '') || draftAmenities.length > 0 || appliedAmenities.length > 0

  return (
    <main className="hk-home coast-home">
      <section className="coast-hero" aria-labelledby="find-title">
        <div className="hk-container">
          <p className="coast-place"><Icon name="pin" /> Hòa Khánh, Đà Nẵng</p>
          <h1 id="find-title">Tìm phòng trọ<br />gần <em>trường</em></h1>
          <p className="coast-intro">So sánh giá thuê, diện tích và khoảng cách đến trường.</p>
        </div>
      </section>
      <div className="hk-container coast-content">
        <form className="coast-search" id="room-filters" onSubmit={(event) => { setAppliedAmenities(draftAmenities); handleSearch(event) }} role="search" aria-label="Tìm phòng trọ">
          <div className="coast-field">
            <Icon name="search" />
            <label htmlFor="keyword">Địa chỉ</label>
            <input id="keyword" type="search" placeholder="Tên đường, ví dụ Mẹ Suốt, Âu Cơ, Tôn Đức Thắng" value={draft.keyword}
              onChange={(e) => updateDraft('keyword', e.target.value)} />
          </div>
          <div className="coast-field" role="group" aria-labelledby="price-label">
            <svg className="icon" viewBox="0 0 24 24" aria-hidden="true">
              <rect x="2" y="5" width="20" height="14" rx="2" />
              <circle cx="12" cy="12" r="3" />
              <path d="M5 12h.5M18.5 12h.5" />
            </svg>
            <span id="price-label">Khoảng giá <small>(đ/tháng)</small></span>
            <div className="coast-range">
              <input id="minPrice" aria-label="Giá thuê từ" type="number" inputMode="numeric"
                min="0" placeholder="Từ" value={draft.minPrice}
                onChange={(e) => updateDraft('minPrice', e.target.value)} />
              <span aria-hidden="true">–</span>
              <input id="maxPrice" aria-label="Giá thuê đến" type="number" inputMode="numeric"
                min="0" placeholder="Đến" value={draft.maxPrice}
                onChange={(e) => updateDraft('maxPrice', e.target.value)} />
            </div>
          </div>
          <button className="btn hk-primary" type="submit"><Icon name="search" /> Tìm phòng</button>
        </form>

        <section className="hk-results" aria-labelledby="rooms-title">
          <div className="hk-toolbar">
            <h2 id="rooms-title" aria-live="polite">{heading}</h2>
            <div className="coast-tools">
              <button className={`hk-clear${hasFilters || filterOpen ? '' : ' is-reserved'}`}
                type="button" onClick={resetAll} disabled={!(hasFilters || filterOpen)}
                aria-hidden={!(hasFilters || filterOpen)} tabIndex={hasFilters || filterOpen ? 0 : -1}>
                Xóa bộ lọc
              </button>
              <button type="button" className="btn secondary hk-toggle" aria-expanded={filterOpen}
                aria-controls="more-filters" onClick={() => setFilterOpen(!filterOpen)}>
                <Icon name="filter" /> Bộ lọc{extraCount > 0 ? ` (${extraCount})` : ''}
              </button>
            <label className="hk-sort">
              <span>Sắp xếp</span>
              <select aria-label="Sắp xếp phòng trọ" value={filters.sort}
                onChange={(e) => changeSort(e.target.value)}>
                <option value="newest">Mới nhất</option>
                <option value="oldest">Cũ nhất</option>
                <option value="price_asc">Giá thấp đến cao</option>
                <option value="price_desc">Giá cao đến thấp</option>
                <option value="area_asc">Diện tích tăng dần</option>
                <option value="area_desc">Diện tích giảm dần</option>
                <option value="distance">Gần trường nhất</option>
                <option value="rating">Đánh giá cao nhất</option>
              </select>
              <Icon name="chev" />
            </label>
            </div>
          </div>
          <div className="hk-filters coast-more" id="more-filters" hidden={!filterOpen}>
            <fieldset>
              <legend>Diện tích <span>(m²)</span></legend>
              <div className="hk-range">
                <input form="room-filters" onInvalid={() => setFilterOpen(true)} id="minArea" aria-label="Diện tích từ" type="number" min="0" placeholder="Từ" value={draft.minArea}
                  onChange={(e) => updateDraft('minArea', e.target.value)} />
                <span aria-hidden="true">–</span>
                <input form="room-filters" onInvalid={() => setFilterOpen(true)} id="maxArea" aria-label="Diện tích đến" type="number" min="0" placeholder="Đến" value={draft.maxArea}
                  onChange={(e) => updateDraft('maxArea', e.target.value)} />
              </div>
            </fieldset>
            <label htmlFor="maxDistanceKm">Cách trường tối đa
              <span className="hk-input hk-distance">
                <input form="room-filters" onInvalid={() => setFilterOpen(true)} id="maxDistanceKm" type="number" min="0" step="0.1" placeholder="Ví dụ: 2"
                  value={draft.maxDistanceKm} onChange={(e) => updateDraft('maxDistanceKm', e.target.value)} />
                <span>km</span>
              </span>
            </label>
            <fieldset className="hk-amenities">
              <legend>Tiện nghi</legend>
              <div className="hk-amenity-options">
                {amenityCatalog.length === 0 && <span className="hk-amenity-empty">Đang tải tiện nghi…</span>}
                {amenityCatalog.map((amenity) => (
                  <label key={amenity.id} className={draftAmenities.includes(amenity.id) ? 'selected' : ''}>
                    <input
                      form="room-filters"
                      type="checkbox"
                      checked={draftAmenities.includes(amenity.id)}
                      onChange={() => toggleDraftAmenity(amenity.id)}
                    />
                    {amenity.name}
                  </label>
                ))}
              </div>
            </fieldset>
            <button form="room-filters" className="btn hk-primary" type="submit"><Icon name="filter" /> Áp dụng bộ lọc</button>
          </div>

          {refreshing && !result && (
            <div className="hk-grid four-rooms hk-skeleton" aria-hidden="true">
              {[0, 1, 2, 3].map((item) => (
                <div className="hk-skeleton-card" key={item}>
                  <div className="hk-skeleton-photo" />
                  <div className="hk-skeleton-line wide" />
                  <div className="hk-skeleton-line" />
                  <div className="hk-skeleton-line short" />
                </div>
              ))}
            </div>
          )}
          {refreshing && !result && <p className="hk-loading-note" role="status">Đang tải danh sách phòng trọ…</p>}
          {!refreshing && error && !result && (
            <div className="hk-message" role="alert">
              <Icon name="info" />
              <h3>Chưa tải được danh sách phòng</h3>
              <p>{error}. Vui lòng thử lại sau.</p>
            </div>
          )}
          {!refreshing && !error && result && count === 0 && (
            <div className="hk-message">
              <Icon name="search" />
              <h3>Không tìm thấy phòng phù hợp</h3>
              <p>Thử mở rộng khoảng giá hoặc khoảng cách đến trường.</p>
              <button type="button" className="hk-clear" onClick={resetAll}>Xóa bộ lọc</button>
            </div>
          )}
          {result && displayedRooms.length > 0 && (
            <div className={`hk-grid-wrap${refreshing ? ' is-refreshing' : ''}`} aria-busy={refreshing}>
              {refreshing && (
                <p className="hk-refresh-pill" role="status">
                  <span className="hk-spinner" aria-hidden="true" /> Đang cập nhật danh sách…
                </p>
              )}
              {!refreshing && error && (
                <p className="hk-refresh-pill is-error" role="alert">{error}. Đang hiện danh sách trước đó.</p>
              )}
              <div className={displayedRooms.length === 4 ? 'hk-grid four-rooms' : 'hk-grid'}>
                {displayedRooms.map((room) => (
                  <article className="hk-card" key={room.id}>
                    <RoomCover title={room.title} price={formatPrice(room.price)}>
                      <PublicRoomPhotos roomId={room.id} coverOnly />
                      <FavoriteButton
                        saved={favorites.ids.includes(room.id)}
                        loggedIn={Boolean(favorites.user)}
                        onToggle={() => void favorites.toggle(room.id)} />
                    </RoomCover>
                    <div className="hk-copy">
                      <p className="hk-address"><Icon name="pin" />{room.address}</p>
                      <div className="hk-facts">
                        <span><Icon name="area" /> {room.areaSqm} m²</span>
                        <span><Icon name="users" /> {room.maxOccupants} người</span>
                        {room.distanceKm != null && (
                          <span title="Khoảng cách đến trường">
                            <svg className="icon" viewBox="0 0 24 24" aria-label="Cách trường" role="img">
                              <path d="m2 9 10-5 10 5-10 5zM6 11v6q6 5 12 0v-6M22 9v7" />
                            </svg>
                            {room.distanceKm.toLocaleString('vi-VN')} km
                          </span>
                        )}
                      </div>
                      <p className="hk-description" title={room.description || undefined}>{room.description || 'Chưa có mô tả'}</p>
                      <div className="hk-card-end">
                        {room.averageRating != null && (room.reviewCount ?? 0) > 0 ? (
                          <span className="hk-rating" aria-label={`Đánh giá ${room.averageRating.toLocaleString('vi-VN', { maximumFractionDigits: 1 })} trên 5, ${room.reviewCount} lượt đánh giá`}>
                            <svg viewBox="0 0 24 24" aria-hidden="true">
                              <path d="m12 2 3.1 6.4 7 .9-5.1 5 1.3 7L12 18l-6.3 3.3 1.3-7-5.1-5 7-.9z" />
                            </svg>
                            {room.averageRating.toLocaleString('vi-VN', { minimumFractionDigits: 1, maximumFractionDigits: 1 })}/5
                            {` (${room.reviewCount} đánh giá)`}
                          </span>
                        ) : (
                          <span className="hk-rating is-empty">
                            <svg viewBox="0 0 24 24" aria-hidden="true">
                              <path d="m12 2 3.1 6.4 7 .9-5.1 5 1.3 7L12 18l-6.3 3.3 1.3-7-5.1-5 7-.9z" />
                            </svg>
                            Chưa có đánh giá
                          </span>
                        )}
                        <Link to={`/rooms/${room.id}`} aria-label={`Xem chi tiết ${room.title}`}>
                          Chi tiết <Icon name="arrow" />
                        </Link>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
              {result.totalPages > 1 && (
                <nav className="hk-pages" aria-label="Phân trang phòng trọ">
                  <button className="btn secondary" type="button" disabled={result.first || refreshing} onClick={() => changePage(page - 1)}>
                    <Icon name="back" /> Trước
                  </button>
                  <span>Trang {result.page + 1} / {result.totalPages}</span>
                  <button className="btn secondary" type="button" disabled={result.last || refreshing} onClick={() => changePage(page + 1)}>
                    Sau <Icon name="arrow" />
                  </button>
                </nav>
              )}
            </div>
          )}
        </section>
      </div>
    </main>
  )
}
export default HomePage
