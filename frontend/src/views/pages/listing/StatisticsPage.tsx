import { Link } from 'react-router-dom'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import { useStatisticsPage } from '../../../controllers/modules/useModulePages'

const money = (v: number) => `${Number(v).toLocaleString('vi-VN')} đ`

function StatisticsPage() {
  const { data, loading, error } = useStatisticsPage()
  const s = data?.statistics
  const o = data?.operations
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Thống kê và nhắc việc</h1>
          <p>
            {s?.scope === 'ALL'
              ? 'Tổng hợp toàn bộ hệ thống.'
              : 'Tổng hợp phòng trọ của bạn.'}
          </p>
        </div>
      </div>
      {loading && <p className="loading-note">Đang tổng hợp số liệu...</p>}
      {error && <div className="alert error" role="alert">{error}</div>}
      {s && (
        <section className="surface work-panel">
          <h2 className="panel-heading">Tình trạng phòng và tỉ lệ lấp đầy</h2>
          <div className="fact-grid">
            <div><span>Tổng số phòng</span><strong>{s.totalRooms}</strong></div>
            <div><span>Phòng đã có người thuê</span><strong>{s.rentedRooms}</strong></div>
            <div><span>Phòng còn trống đã duyệt</span><strong>{s.availableRooms}</strong></div>
            <div><span>Tỉ lệ lấp đầy</span><strong>{s.occupancyRatePercent}%</strong></div>
            <div><span>Tin chờ duyệt</span><strong>{s.pendingRooms}</strong></div>
            <div><span>Tin nháp</span><strong>{s.draftRooms}</strong></div>
            <div><span>Tin đang ẩn</span><strong>{s.hiddenRooms}</strong></div>
            <div>
              <span>Khoản thu dự kiến mỗi tháng</span>
              <strong>{money(s.expectedMonthlyRent)}</strong>
            </div>
            <div>
              <span>Giá trị phòng còn trống mỗi tháng</span>
              <strong>{money(s.availableMonthlyRent)}</strong>
            </div>
            {(s.operatingExpenses ?? o?.operatingExpenses) != null && (
              <div>
                <span>Chi phí vận hành</span>
                <strong>{money((s.operatingExpenses ?? o?.operatingExpenses)!)}</strong>
              </div>
            )}
            {(s.estimatedProfit ?? o?.estimatedProfit) != null && (
              <div>
                <span>Lợi nhuận dự kiến</span>
                <strong>{money((s.estimatedProfit ?? o?.estimatedProfit)!)}</strong>
              </div>
            )}
          </div>
          <div className="notice">{s.moneyBasisNote}</div>
        </section>
      )}
      {o && (
        <section className="surface work-panel gutter">
          <h2 className="panel-heading">Công nợ, quá hạn và danh sách nhắc việc</h2>
          <div className="fact-grid">
            <div><span>Công nợ ghi nhận</span><strong>{money(o.debtAmount)}</strong></div>
            <div><span>Tin chờ duyệt</span><strong>{o.pendingListings}</strong></div>
            <div><span>Báo cáo chưa xử lý</span><strong>{o.pendingReports}</strong></div>
            <div><span>Chủ trọ chưa xác minh</span><strong>{o.unverifiedLandlords}</strong></div>
            <div><span>Tin đang ẩn</span><strong>{o.hiddenRooms}</strong></div>
            <div><span>Phòng đã cho thuê</span><strong>{o.rentedRooms}</strong></div>
          </div>
          <div className="notice">{o.debtNote}</div>
          <h3 className="gutter">Việc cần xử lý</h3>
          {o.reminders.length === 0 && (
            <p className="muted">Hiện không có việc nào cần xử lý.</p>
          )}
          <div className="stack">
            {o.reminders.map((item, index) => (
              <div key={`${item.type}-${index}`} className="row between">
                <div>
                  <strong>{item.title}</strong>
                  <p className="tiny muted">{item.detail}</p>
                </div>
                {item.roomId && (
                  <Link className="arrow-link" to={`/rooms/${item.roomId}`}>
                    Xem phòng
                  </Link>
                )}
              </div>
            ))}
          </div>
        </section>
      )}
    </WorkspaceShell>
  )
}
export default StatisticsPage
