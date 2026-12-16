import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useHomeController } from '../../../controllers/listing/useHomeController'
import PublicRoomPhotos from '../../components/listing/PublicRoomPhotos'
import Icon from '../../components/Icon'
import FavoriteButton from '../../components/listing/FavoriteButton'
import { useFavoriteState } from '../../../controllers/listing/useEngagement'

function HomePage() {
  const {
    draft, filters, page, result, loading, error,
    updateDraft, handleSearch, handleReset, changePage, changeSort, formatPrice,
  } = useHomeController()
  const [filterOpen, setFilterOpen] = useState(false)
  const favorites = useFavoriteState()
  const count = result?.content.length ?? 0

  return (
    <main className="wrap">
      <section className="hero">
        <div className="hero-copy">
          <div className="location"><Icon name="pin" /> Hòa Khánh, Đà Nẵng</div>
          <h1>Tìm phòng trọ phù hợp với bạn</h1>
          <p>Khám phá phòng trọ quanh khu vực Hòa Khánh. Tìm theo mức giá, diện tích và địa chỉ mong muốn.</p>
        </div>
        <div className="photo hero-art" role="img" aria-label="Ảnh minh họa khu trọ Hòa Khánh" />
      </section>

      <button type="button" className="btn secondary mobile-filter" onClick={() => setFilterOpen(!filterOpen)}>
        <Icon name="filter" /> Bộ lọc tìm kiếm
      </button>

      <div className="search-layout">
        <aside className={'surface filter' + (filterOpen ? ' open' : '')}>
          <h2 className="filter-title">Bộ lọc tìm kiếm <Icon name="filter" /></h2>
          <form onSubmit={handleSearch}>
            <div className="field">
              <label htmlFor="keyword">Từ khóa</label>
              <div className="input-icon">
                <Icon name="search" />
                <input id="keyword" placeholder="Tên phòng, địa chỉ..." value={draft.keyword}
                  onChange={(e) => updateDraft('keyword', e.target.value)} />
              </div>
            </div>
            <div className="field">
              <label htmlFor="area">Khu vực</label>
              <div className="input-icon">
                <Icon name="pin" />
                <input id="area" placeholder="Ví dụ: Hòa Khánh" value={draft.area}
                  onChange={(e) => updateDraft('area', e.target.value)} />
              </div>
            </div>
            <div className="field-group">
              <span className="field-label">Giá thuê (VNĐ/tháng)</span>
              <div className="pair">
                <div className="field">
                  <label htmlFor="minPrice">Từ</label>
                  <input id="minPrice" type="number" min="0" placeholder="0" value={draft.minPrice}
                    onChange={(e) => updateDraft('minPrice', e.target.value)} />
                </div>
                <div className="field">
                  <label htmlFor="maxPrice">Đến</label>
                  <input id="maxPrice" type="number" min="0" placeholder="3.000.000" value={draft.maxPrice}
                    onChange={(e) => updateDraft('maxPrice', e.target.value)} />
                </div>
              </div>
            </div>
            <div className="field-group">
              <span className="field-label">Diện tích (m²)</span>
              <div className="pair">
                <div className="field">
                  <label htmlFor="minArea">Từ</label>
                  <input id="minArea" type="number" min="0" placeholder="15" value={draft.minArea}
                    onChange={(e) => updateDraft('minArea', e.target.value)} />
                </div>
                <div className="field">
                  <label htmlFor="maxArea">Đến</label>
                  <input id="maxArea" type="number" min="0" placeholder="40" value={draft.maxArea}
                    onChange={(e) => updateDraft('maxArea', e.target.value)} />
                </div>
              </div>
            </div>
            <div className="filter-actions">
              <button className="btn block" type="submit"><Icon name="search" /> Tìm phòng</button>
              <button className="filter-reset" type="button" onClick={handleReset}>Xóa bộ lọc</button>
            </div>
          </form>
        </aside>

        <section>
          <div className="results-heading">
            <div>
              <h2>Danh sách phòng trọ</h2>
              <p className="tiny">{result ? `${result.totalElements} phòng phù hợp` : 'Đang cập nhật kết quả'}</p>
            </div>
            <label className="sort-select">
              Sắp xếp
              <select aria-label="Sắp xếp phòng trọ" value={filters.sort}
                onChange={(e) => changeSort(e.target.value)}>
                <option value="newest">Mới nhất</option>
                <option value="oldest">Cũ nhất</option>
                <option value="price_asc">Giá thấp đến cao</option>
                <option value="price_desc">Giá cao đến thấp</option>
                <option value="area_asc">Diện tích tăng dần</option>
                <option value="area_desc">Diện tích giảm dần</option>
              </select>
            </label>
          </div>

          {loading && <div className="empty-state"><p>Đang tải danh sách phòng trọ...</p></div>}
          {!loading && error && (
            <div className="empty-state">
              <Icon name="info" />
              <p>{error}. Hãy kiểm tra Spring Boot đang chạy.</p>
            </div>
          )}
          {!loading && !error && result?.content.length === 0 && (
            <div className="empty-state">
              <Icon name="search" />
              <h3>Không tìm thấy phòng phù hợp</h3>
              <p>Hãy thử thay đổi bộ lọc.</p>
              <button type="button" className="btn secondary" onClick={handleReset}>Xóa bộ lọc</button>
            </div>
          )}
          {!loading && !error && result && count > 0 && (
            <>
              <div className={'room-grid' + (count === 4 ? ' count-4' : '')}>
                {[...result.content].sort((a, b) => Number(favorites.ids.includes(b.id)) - Number(favorites.ids.includes(a.id))).map((room) => (
                  <article className="surface room-card" key={room.id}>
                    <div className="room-photo-wrap">
                      <PublicRoomPhotos roomId={room.id} coverOnly />
                      <FavoriteButton
                        saved={favorites.ids.includes(room.id)}
                        loggedIn={Boolean(favorites.user)}
                        onToggle={() => void favorites.toggle(room.id)} />
                    </div>
                    <div className="room-content">
                      <h3>{room.title}</h3>
                      <p className="address"><Icon name="pin" /> {room.address}</p>
                      <p className="room-description">{room.description || 'Chưa có mô tả'}</p>
                      <div className="facts-inline">
                        <span><Icon name="area" /> {room.areaSqm} m²</span>
                        <span><Icon name="users" /> {room.maxOccupants} người</span>
                      </div>
                      <div className="room-footer">
                        <span className="price">{formatPrice(room.price)} <span className="per">/tháng</span></span>
                        <Link to={`/rooms/${room.id}`} className="arrow-link">
                          Chi tiết <Icon name="arrow" />
                        </Link>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
              {result.totalPages > 1 && (
                <nav className="pagination" aria-label="Phân trang phòng trọ">
                  <button type="button" className="btn secondary small" disabled={result.first}
                    onClick={() => changePage(page - 1)}>← Trước</button>
                  <span className="tiny muted">Trang {result.page + 1} / {result.totalPages}</span>
                  <button type="button" className="btn secondary small" disabled={result.last}
                    onClick={() => changePage(page + 1)}>Sau →</button>
                </nav>
              )}
            </>
          )}
        </section>
      </div>
    </main>
  )
}
export default HomePage
