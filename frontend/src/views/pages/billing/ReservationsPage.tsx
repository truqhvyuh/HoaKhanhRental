import { useState } from 'react'
import { Link } from 'react-router-dom'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import { useReservationsPage } from '../../../controllers/billing/useReservationsPage'
import { billingApi, type Reservation } from '../../../models/api/billing/billingApi'

const money = (value: number) =>
  `${Number(value).toLocaleString('vi-VN')} đ`
const date = (value: string | null) =>
  value ? new Date(value.length === 10 ? `${value}T00:00:00` : value)
    .toLocaleString('vi-VN') : 'Chưa chọn'

const labels: Record<string, string> = {
  PENDING: 'Đang chờ xác nhận',
  CONFIRMED: 'Đã xác nhận',
  REJECTED: 'Đã từ chối',
  EXPIRED: 'Đã hết hạn',
  CANCELLED: 'Đã hủy',
  CONVERTED: 'Đã lập hợp đồng',
}

function statusClass(status: string) {
  if (status === 'PENDING') return 'status pending'
  if (status === 'CONFIRMED' || status === 'CONVERTED') return 'status'
  if (status === 'REJECTED' || status === 'CANCELLED' || status === 'EXPIRED') {
    return 'status rejected'
  }
  return 'status neutral'
}

function ReservationsPage() {
  const c = useReservationsPage()
  const [contractForms, setContractForms] = useState<Record<number, {
    monthlyRent: string; depositAmount: string; startDate: string; endDate: string
    moveInDate: string; waterMode: string; occupantCount: string
    initialElectricReading: string; initialWaterReading: string
  }>>({})

  const contractForm = (item: Reservation) =>
    contractForms[item.id] ?? {
      monthlyRent: '', depositAmount: String(item.depositAmount),
      startDate: item.preferredMoveIn ?? '', endDate: '',
      moveInDate: item.preferredMoveIn ?? '', waterMode: 'METERED',
      occupantCount: '1', initialElectricReading: '0',
      initialWaterReading: '0',
    }
  const setContractForm = (
    item: Reservation,
    field: keyof ReturnType<typeof contractForm>,
    value: string,
  ) => setContractForms((current) => ({
    ...current,
    [item.id]: { ...contractForm(item), [field]: value },
  }))

  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Giữ phòng và đặt cọc</h1>
          <p>
            {c.user?.role === 'LANDLORD'
              ? 'Xác nhận yêu cầu, nhận tiền cọc và lập hợp đồng thuê.'
              : 'Theo dõi yêu cầu giữ phòng, tiền cọc và hợp đồng.'}
          </p>
        </div>
      </div>
      {c.error && <div className="alert error" role="alert">{c.error}</div>}
      {c.notice && <div className="alert success" role="status">{c.notice}</div>}
      {c.loading && <p className="loading-note">Đang tải yêu cầu giữ phòng...</p>}
      {!c.loading && c.items.length === 0 && (
        <div className="empty-state">
          <Icon name="home" />
          <h3>Chưa có yêu cầu giữ phòng</h3>
          <p>
            {c.user?.role === 'LANDLORD'
              ? 'Yêu cầu giữ phòng của người thuê sẽ xuất hiện tại đây.'
              : 'Mở trang chi tiết phòng để gửi yêu cầu giữ phòng.'}
          </p>
          <Link to="/" className="btn secondary">Tìm phòng</Link>
        </div>
      )}
      {!c.loading && c.items.length > 0 && (
        <div className="stack">
          {c.items.map((item) => (
            <section className="surface work-panel contact-card" key={item.id}>
              <div className="contact-head">
                <div>
                  <h2>{item.roomTitle}</h2>
                  <p className="tiny muted">
                    {c.user?.role === 'LANDLORD'
                      ? `${item.tenantName} · yêu cầu giữ phòng`
                      : `Chủ trọ: ${item.landlordName}`}
                  </p>
                </div>
                <span className={statusClass(item.status)}>
                  {labels[item.status] ?? item.status}
                </span>
              </div>
              <div className="facts-inline">
                <span><Icon name="clock" /> Vào ở dự kiến: {item.preferredMoveIn ?? 'Chưa chọn'}</span>
                <span>Cọc: {money(item.depositAmount)}</span>
                <span>Hết hạn: {date(item.expiresAt)}</span>
                <span>Cọc:
                  {item.depositStatus === 'CONFIRMED' ? ' đã xác nhận' : ' chưa xác nhận'}
                </span>
              </div>
              {item.note && <p className="contact-message">{item.note}</p>}
              <div className="row">
                {c.user?.role === 'LANDLORD' && item.status === 'PENDING' && (
                  <>
                    <button type="button" className="btn small" disabled={c.busy}
                      onClick={() => void c.act('Đã xác nhận yêu cầu giữ phòng.',
                        () => billingApi.confirmReservation(c.token!, item.id))}>
                      <Icon name="check" /> Xác nhận giữ phòng
                    </button>
                    <button type="button" className="btn danger small" disabled={c.busy}
                      onClick={() => void c.act('Đã từ chối yêu cầu giữ phòng.',
                        () => billingApi.rejectReservation(c.token!, item.id))}>
                      Từ chối
                    </button>
                  </>
                )}
                {c.user?.role === 'LANDLORD'
                  && item.status === 'CONFIRMED'
                  && item.depositStatus !== 'CONFIRMED' && (
                  <button type="button" className="btn small" disabled={c.busy}
                    onClick={() => void c.act('Đã xác nhận tiền cọc.',
                      () => billingApi.confirmReservationDeposit(c.token!, item.id))}>
                    Xác nhận tiền cọc
                  </button>
                )}
                {c.user?.role === 'LANDLORD'
                  && item.status === 'CONFIRMED'
                  && item.depositStatus === 'CONFIRMED'
                  && !item.contractId && (
                  <form className="billing-form" onSubmit={(e) => {
                    e.preventDefault()
                    const form = contractForm(item)
                    void c.act('Đã lập hợp đồng thuê và lượt thuê.',
                      () => billingApi.createContractFromReservation(
                        c.token!, item.id, {
                          monthlyRent: Number(form.monthlyRent),
                          depositAmount: Number(form.depositAmount),
                          startDate: form.startDate,
                          endDate: form.endDate,
                          moveInDate: form.moveInDate,
                          waterMode: form.waterMode,
                          occupantCount: Number(form.occupantCount),
                          initialElectricReading: Number(form.initialElectricReading),
                          initialWaterReading: Number(form.initialWaterReading),
                        }))
                  }}>
                    <div className="field">
                      <label htmlFor={`rent-${item.id}`}>Tiền thuê mỗi tháng</label>
                      <input id={`rent-${item.id}`} type="number" min="1" required
                        value={contractForm(item).monthlyRent}
                        onChange={(e) => setContractForm(item, 'monthlyRent', e.target.value)} />
                    </div>
                    <div className="field">
                      <label htmlFor={`deposit-${item.id}`}>Tiền cọc hợp đồng</label>
                      <input id={`deposit-${item.id}`} type="number" min="0" required
                        value={contractForm(item).depositAmount}
                        onChange={(e) => setContractForm(item, 'depositAmount', e.target.value)} />
                    </div>
                    <div className="field">
                      <label htmlFor={`start-${item.id}`}>Ngày bắt đầu</label>
                      <input id={`start-${item.id}`} type="date" required
                        value={contractForm(item).startDate}
                        onChange={(e) => setContractForm(item, 'startDate', e.target.value)} />
                    </div>
                    <div className="field">
                      <label htmlFor={`end-${item.id}`}>Ngày kết thúc</label>
                      <input id={`end-${item.id}`} type="date" required
                        value={contractForm(item).endDate}
                        onChange={(e) => setContractForm(item, 'endDate', e.target.value)} />
                    </div>
                    <div className="field">
                      <label htmlFor={`move-in-${item.id}`}>Ngày bàn giao/vào ở</label>
                      <input id={`move-in-${item.id}`} type="date" required
                        value={contractForm(item).moveInDate}
                        onChange={(e) => setContractForm(item, 'moveInDate', e.target.value)} />
                    </div>
                    <div className="field">
                      <label htmlFor={`occupants-${item.id}`}>Số người ở</label>
                      <input id={`occupants-${item.id}`} type="number" min="1" required
                        value={contractForm(item).occupantCount}
                        onChange={(e) => setContractForm(item, 'occupantCount', e.target.value)} />
                    </div>
                    <div className="field">
                      <label htmlFor={`water-mode-${item.id}`}>Cách tính nước</label>
                      <select id={`water-mode-${item.id}`}
                        value={contractForm(item).waterMode}
                        onChange={(e) => setContractForm(item, 'waterMode', e.target.value)}>
                        <option value="METERED">Theo chỉ số đồng hồ</option>
                        <option value="PER_PERSON">Khoán theo người</option>
                      </select>
                    </div>
                    <div className="field">
                      <label htmlFor={`electric-start-${item.id}`}>Chỉ số điện ban đầu</label>
                      <input id={`electric-start-${item.id}`} type="number" min="0"
                        step="0.01" required
                        value={contractForm(item).initialElectricReading}
                        onChange={(e) => setContractForm(
                          item, 'initialElectricReading', e.target.value)} />
                    </div>
                    <div className="field">
                      <label htmlFor={`water-start-${item.id}`}>Chỉ số nước ban đầu</label>
                      <input id={`water-start-${item.id}`} type="number" min="0"
                        step="0.01" required
                        value={contractForm(item).initialWaterReading}
                        onChange={(e) => setContractForm(
                          item, 'initialWaterReading', e.target.value)} />
                    </div>
                    <div className="billing-form-actions">
                      <button type="submit" className="btn" disabled={c.busy}>
                        Lập hợp đồng
                      </button>
                    </div>
                  </form>
                )}
                {c.user?.role !== 'LANDLORD'
                  && ['PENDING', 'CONFIRMED'].includes(item.status) && (
                  <button type="button" className="btn danger small" disabled={c.busy}
                    onClick={() => void c.act('Đã hủy yêu cầu giữ phòng.',
                      () => billingApi.cancelReservation(c.token!, item.id))}>
                    Hủy yêu cầu
                  </button>
                )}
                <Link to={`/rooms/${item.roomId}`} className="arrow-link">
                  Xem phòng <Icon name="arrow" />
                </Link>
              </div>
            </section>
          ))}
        </div>
      )}
    </WorkspaceShell>
  )
}
export default ReservationsPage
