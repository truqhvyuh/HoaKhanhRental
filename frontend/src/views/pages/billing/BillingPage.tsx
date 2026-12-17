import { useState, type FormEvent } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import { useBillingPage } from '../../../controllers/billing/useBillingPage'
import { billingApi, type Invoice, type MeterReading, type OnlinePaymentSimulation } from '../../../models/api/billing/billingApi'

const money = (v: number | null | undefined) =>
  `${Number(v ?? 0).toLocaleString('vi-VN')} đ`
const num = (v: number | null | undefined) =>
  v === null || v === undefined ? '—' : Number(v).toLocaleString('vi-VN')
const date = (v: string | null | undefined) =>
  v ? new Date(`${v.slice(0, 10)}T00:00:00`).toLocaleDateString('vi-VN') : '—'
const periodLabel = (v: string | null) => {
  if (!v) return 'Không theo kỳ'
  const [y, m] = v.split('-')
  return `Tháng ${Number(m)}/${y}`
}
const currentPeriod = () => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

const readingStatus: Record<string, string> = {
  DRAFT: 'Chờ người thuê xác nhận', CONFIRMED: 'Người thuê đã xác nhận',
  DISPUTED: 'Người thuê đã phản hồi', LOCKED: 'Đã khóa theo hóa đơn',
}
const invoiceStatus: Record<string, string> = {
  DRAFT: 'Hóa đơn nháp', ISSUED: 'Đã chốt, chờ thanh toán',
  PARTIALLY_PAID: 'Đã thanh toán một phần', PAID: 'Đã thanh toán đủ',
  CANCELLED: 'Đã hủy',
}
const invoiceType: Record<string, string> = {
  MONTHLY: 'Hóa đơn tháng', ADJUSTMENT: 'Hóa đơn điều chỉnh',
  SETTLEMENT: 'Hóa đơn quyết toán',
}
const paymentType: Record<string, string> = {
  CASH: 'Tiền mặt', BANK_TRANSFER: 'Chuyển khoản',
  CREDIT_ALLOCATION: 'Dùng số dư nộp thừa',
  DEPOSIT_OFFSET: 'Đối trừ tiền cọc', ADJUSTMENT: 'Điều chỉnh',
}
const depositType: Record<string, string> = {
  RECEIPT: 'Thu tiền cọc', TRANSFER: 'Chuyển cọc',
  OFFSET: 'Đối trừ vào hóa đơn', ADJUSTMENT: 'Điều chỉnh cọc',
  REFUND: 'Hoàn tiền cọc',
}
const disputeStatus: Record<string, string> = {
  OPEN: 'Đang chờ xử lý', ACCEPTED: 'Đã chấp nhận và điều chỉnh',
  REJECTED: 'Không chấp nhận',
}

function Status({ value, map }: { value: string; map: Record<string, string> }) {
  const cls = ['PAID', 'CONFIRMED', 'LOCKED', 'ACCEPTED', 'ACTIVE', 'COMPLETED'].includes(value)
    ? 'status' : ['DISPUTED', 'OPEN', 'DRAFT', 'PENDING'].includes(value)
      ? 'status pending' : 'status neutral'
  return <span className={cls}>{map[value] ?? value}</span>
}

function BillingPage() {
  const c = useBillingPage()
  const manager = Boolean(c.selected?.manager)
  const [readingPeriod, setReadingPeriod] = useState(currentPeriod())
  const [electricEnd, setElectricEnd] = useState('')
  const [waterEnd, setWaterEnd] = useState('')
  const [editing, setEditing] = useState<MeterReading | null>(null)
  const [feedback, setFeedback] = useState<Record<number, string>>({})
  const [invoicePeriod, setInvoicePeriod] = useState(currentPeriod())
  const [payAmount, setPayAmount] = useState<Record<number, string>>({})
  const [payMethod, setPayMethod] = useState<Record<number, string>>({})
  const [payNote, setPayNote] = useState<Record<number, string>>({})
  const [disputeText, setDisputeText] = useState<Record<number, string>>({})
  const [resolveNote, setResolveNote] = useState<Record<number, string>>({})
  const [adjustAmount, setAdjustAmount] = useState<Record<number, string>>({})
  const [depositKind, setDepositKind] = useState('RECEIPT')
  const [depositAmount, setDepositAmount] = useState('')
  const [depositInvoice, setDepositInvoice] = useState('')
  const [depositNote, setDepositNote] = useState('')
  const [moveOutDate, setMoveOutDate] = useState('')
  const [settleElectric, setSettleElectric] = useState('')
  const [settleWater, setSettleWater] = useState('')
  const [deductionName, setDeductionName] = useState('')
  const [deductionAmount, setDeductionAmount] = useState('')
  const [extendEndDate, setExtendEndDate] = useState('')
  const [handoverNote, setHandoverNote] = useState('')
  const [tab, setTab] = useState<string | null>(null)
  const [simulations, setSimulations] = useState<Record<number, OnlinePaymentSimulation>>({})

  if (!c.token) return null

  const submitReading = (e: FormEvent) => {
    e.preventDefault()
    if (!c.selected) return
    const body = {
      period: readingPeriod, electricEnd: Number(electricEnd),
      waterEnd: c.selected.waterMode === 'METERED' ? Number(waterEnd) : null,
      electricPhotoUrl: null, waterPhotoUrl: null,
    }
    void c.act(editing ? 'Đã sửa chỉ số điện nước.' : 'Đã ghi chỉ số điện nước.', async () => {
      if (editing) await billingApi.updateReading(c.token!, editing.id, body)
      else await billingApi.createReading(c.token!, c.selected!.tenancyId, body)
      setEditing(null); setElectricEnd(''); setWaterEnd('')
    })
  }

  const startEdit = (r: MeterReading) => {
    setEditing(r); setReadingPeriod(r.period)
    setElectricEnd(String(r.electricEnd)); setWaterEnd(String(r.waterEnd ?? ''))
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const pay = (invoice: Invoice) => {
    const amount = Number(payAmount[invoice.id] || invoice.outstanding)
    void c.act('Đã ghi nhận thanh toán.', () => billingApi.recordPayment(
      c.token!, invoice.id, {
        method: payMethod[invoice.id] || 'CASH', amount,
        paidAt: null, referenceNo: null,
        note: payNote[invoice.id] || null,
      }))
  }

  const simulatePayment = async (invoice: Invoice) => {
    if (!c.token) return
    await c.act('Đã tạo giao dịch thanh toán mô phỏng.', async () => {
      const sim = await billingApi.simulateOnlinePayment(
        c.token!, invoice.id, invoice.outstanding)
      setSimulations((prev) => ({ ...prev, [invoice.id]: sim }))
    })
  }

  const finishSimulation = async (invoice: Invoice, confirm: boolean) => {
    const sim = simulations[invoice.id]
    if (!c.token || !sim) return
    await c.act(confirm
      ? 'Giao dịch mô phỏng thành công. Đây là bản trình diễn, không thu tiền thật và không ghi nhận vào hóa đơn.'
      : 'Đã hủy giao dịch mô phỏng.', async () => {
      const done = confirm
        ? await billingApi.confirmOnlinePayment(c.token!, sim.id)
        : await billingApi.cancelOnlinePayment(c.token!, sim.id)
      setSimulations((prev) => ({ ...prev, [invoice.id]: done }))
    })
  }

  const tabs = manager
    ? [
        { id: 'readings', label: 'Chỉ số điện nước' },
        { id: 'invoices', label: 'Hóa đơn' },
        { id: 'payments', label: 'Thanh toán và công nợ' },
        { id: 'deposit', label: 'Cọc và quyết toán' },
      ]
    : [
        { id: 'invoices', label: 'Hóa đơn của tôi' },
        { id: 'readings', label: 'Chỉ số điện nước' },
        { id: 'deposit', label: 'Cọc và quyết toán' },
      ]
  const activeTab = tab && tabs.some((t) => t.id === tab)
    ? tab : tabs[0].id
  const pendingReadings = c.readings.filter((r) =>
    manager ? r.status === 'DISPUTED' : r.status === 'DRAFT').length
  const openInvoices = c.invoices.filter((i) =>
    ['ISSUED', 'PARTIALLY_PAID'].includes(i.status)).length
  const draftInvoices = c.invoices.filter((i) => i.status === 'DRAFT').length
  const openDisputes = c.disputes.filter((d) => d.status === 'OPEN').length
  const tabBadge: Record<string, number> = {
    readings: pendingReadings,
    invoices: manager ? draftInvoices + openDisputes : openInvoices,
    payments: openInvoices,
    deposit: 0,
  }

  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Hóa đơn và thanh toán</h1>
          <p>{manager
            ? 'Ghi chỉ số, lập hóa đơn, thu tiền, quản lý cọc và quyết toán trả phòng.'
            : 'Xem hóa đơn, xác nhận chỉ số điện nước, theo dõi công nợ và gửi phản ánh.'}</p>
        </div>
      </div>

      {c.error && <div className="alert error" role="alert">{c.error}</div>}
      {c.notice && <div className="alert success" role="status">{c.notice}</div>}
      {c.loading && <p className="loading-note">Đang tải dữ liệu hóa đơn...</p>}

      {!c.loading && c.tenancies.length === 0 && (
        <section className="surface work-panel empty-state">
          <Icon name="info" />
          <h2>Chưa có lượt thuê nào</h2>
          <p>Hóa đơn chỉ xuất hiện khi đã có hợp đồng và lượt thuê. Phần tạo hợp đồng thuộc module của thành viên khác.</p>
        </section>
      )}

      {c.selected && (
        <>
          <section className="surface work-panel billing-tenancy">
            <div className="field">
              <label htmlFor="billing-tenancy">Lượt thuê đang xem</label>
              <select id="billing-tenancy" value={c.selected.tenancyId}
                onChange={(e) => void c.choose(Number(e.target.value))}>
                {c.tenancies.map((t) => (
                  <option key={t.tenancyId} value={t.tenancyId}>
                    {t.roomTitle} — {t.tenantName}
                  </option>
                ))}
              </select>
            </div>
            <div className="fact-grid gutter">
              <div><span>Phòng</span><strong>{c.selected.roomTitle}</strong></div>
              <div><span>Người thuê</span><strong>{c.selected.tenantName}</strong></div>
              <div><span>Chủ trọ</span><strong>{c.selected.landlordName}</strong></div>
              <div><span>Tiền thuê theo hợp đồng</span><strong>{money(c.selected.monthlyRent)}/tháng</strong></div>
              <div><span>Tiền cọc thỏa thuận</span><strong>{money(c.selected.depositAmount)}</strong></div>
              <div><span>Ngày vào ở</span><strong>{date(c.selected.moveInDate)}</strong></div>
              <div><span>Hợp đồng</span><strong>{date(c.selected.contractStartDate)} đến {date(c.selected.contractEndDate)}</strong></div>
              <div><span>Trạng thái lượt thuê</span><strong>{c.selected.tenancyStatus === 'ACTIVE' ? 'Đang thuê' : 'Đã kết thúc'}</strong></div>
              <div><span>Cách tính nước</span><strong>{c.selected.waterMode === 'METERED' ? 'Theo chỉ số đồng hồ' : `Khoán theo ${c.selected.occupantCount} người`}</strong></div>
            </div>
            <p className="tiny muted gutter">{c.selected.roomAddress} · {c.selected.tenantEmail}</p>
          </section>

          <section className="surface work-panel gutter">
            <h2 className="panel-heading">Bàn giao và nhận phòng</h2>
            <p>
              Trạng thái:{' '}
              <Status value={c.selected.handoverStatus} map={{
                SCHEDULED: 'Chờ bàn giao', READY: 'Sẵn sàng nhận phòng',
                RECEIVED: 'Đã xác nhận nhận phòng',
                ISSUE_REPORTED: 'Người thuê đã báo vấn đề',
              }} />
            </p>
            {c.selected.handoverNote && (
              <p className="contact-message">{c.selected.handoverNote}</p>
            )}
            {manager && c.selected.tenancyStatus === 'ACTIVE'
              && c.selected.handoverStatus !== 'RECEIVED' && (
              <div className="row">
                <div className="field">
                  <label htmlFor="handover-note">Ghi chú bàn giao</label>
                  <input id="handover-note" value={handoverNote}
                    onChange={(e) => setHandoverNote(e.target.value)} />
                </div>
                <button type="button" className="btn" disabled={c.busy}
                  onClick={() => void c.act('Đã thông báo phòng sẵn sàng bàn giao.', () =>
                    billingApi.markHandoverReady(
                      c.token!, c.selected!.tenancyId, handoverNote))}>
                  Đánh dấu sẵn sàng bàn giao
                </button>
              </div>
            )}
            {!manager && c.selected.tenancyStatus === 'ACTIVE'
              && ['READY', 'ISSUE_REPORTED'].includes(c.selected.handoverStatus) && (
              <div className="stack">
                <div className="field">
                  <label htmlFor="handover-note">Ghi chú nhận phòng (nếu có)</label>
                  <textarea id="handover-note" value={handoverNote}
                    onChange={(e) => setHandoverNote(e.target.value)} />
                </div>
                <div className="row">
                  <button type="button" className="btn" disabled={c.busy}
                    onClick={() => void c.act('Đã xác nhận nhận phòng.', () =>
                      billingApi.confirmRoomReceipt(
                        c.token!, c.selected!.tenancyId, true, handoverNote))}>
                    Xác nhận đã nhận phòng
                  </button>
                  <button type="button" className="btn secondary"
                    disabled={c.busy || !handoverNote.trim()}
                    onClick={() => void c.act('Đã gửi phản ánh về bàn giao phòng.', () =>
                      billingApi.confirmRoomReceipt(
                        c.token!, c.selected!.tenancyId, false, handoverNote))}>
                    Báo vấn đề khi nhận phòng
                  </button>
                </div>
              </div>
            )}
          </section>

          <section className="billing-summary" aria-label="Tóm tắt hóa đơn">
            <div><span>Còn phải trả</span><strong>{money(c.debt?.totalOutstanding)}</strong></div>
            <div><span>Hóa đơn chưa trả đủ</span><strong>{openInvoices}</strong></div>
            <div><span>{manager ? 'Chỉ số bị phản hồi' : 'Chỉ số chờ xác nhận'}</span><strong>{pendingReadings}</strong></div>
            <div><span>Quá hạn</span><strong>{money(c.debt?.overdueOutstanding)}</strong></div>
          </section>

          <nav className="billing-tabs" aria-label="Mục hóa đơn">
            {tabs.map((t) => (
              <button key={t.id} type="button"
                className={activeTab === t.id ? 'billing-tab active' : 'billing-tab'}
                aria-pressed={activeTab === t.id}
                onClick={() => setTab(t.id)}>
                {t.label}
                {tabBadge[t.id] > 0 && <span className="billing-tab-badge">{tabBadge[t.id]}</span>}
              </button>
            ))}
          </nav>

          {activeTab === 'readings' && (
          <section className="surface work-panel gutter">
            <h2 className="panel-heading">Chỉ số điện nước</h2>
            {manager && c.selected.tenancyStatus === 'ACTIVE' && (
              <form className="billing-form" onSubmit={submitReading}>
                <div className="field">
                  <label htmlFor="reading-period">Kỳ ghi chỉ số</label>
                  <input id="reading-period" type="month" required
                    value={readingPeriod} disabled={Boolean(editing)}
                    onChange={(e) => setReadingPeriod(e.target.value)} />
                </div>
                <div className="field">
                  <label htmlFor="electric-end">Chỉ số điện cuối kỳ (kWh)</label>
                  <input id="electric-end" type="number" min="0" step="0.01" required
                    value={electricEnd} onChange={(e) => setElectricEnd(e.target.value)} />
                </div>
                {c.selected.waterMode === 'METERED' && (
                  <div className="field">
                    <label htmlFor="water-end">Chỉ số nước cuối kỳ (m³)</label>
                    <input id="water-end" type="number" min="0" step="0.01" required
                      value={waterEnd} onChange={(e) => setWaterEnd(e.target.value)} />
                  </div>
                )}
                <div className="billing-form-actions">
                  <button className="btn" type="submit" disabled={c.busy}>
                    {editing ? 'Lưu chỉ số đã sửa' : 'Ghi chỉ số'}
                  </button>
                  {editing && (
                    <button className="btn secondary" type="button"
                      onClick={() => setEditing(null)}>Hủy sửa</button>
                  )}
                </div>
              </form>
            )}
            {c.readings.length === 0 && <p className="muted">Chưa có kỳ chỉ số nào.</p>}
            <div className="stack gutter">
              {c.readings.map((r) => (
                <article key={r.id} className="billing-card">
                  <div className="row between">
                    <strong>{periodLabel(r.period)}</strong>
                    <Status value={r.status} map={readingStatus} />
                  </div>
                  <p>Điện: {num(r.electricStart)} đến {num(r.electricEnd)} kWh, dùng {num(r.electricUsage)} kWh.</p>
                  {r.waterEnd !== null && (
                    <p>Nước: {num(r.waterStart)} đến {num(r.waterEnd)} m³, dùng {num(r.waterUsage)} m³.</p>
                  )}
                  {r.tenantFeedback && <p className="notice">Phản hồi của người thuê: {r.tenantFeedback}</p>}
                  <div className="row gutter">
                    {manager && !r.locked && (
                      <button className="btn secondary small" type="button"
                        disabled={c.busy} onClick={() => startEdit(r)}>Sửa chỉ số</button>
                    )}
                    {!manager && r.status === 'DRAFT' && (
                      <>
                        <button className="btn small" type="button" disabled={c.busy}
                          onClick={() => void c.act('Đã xác nhận chỉ số điện nước.',
                            () => billingApi.confirmReading(c.token!, r.id))}>
                          Xác nhận chỉ số đúng
                        </button>
                        <input aria-label="Nội dung phản hồi chỉ số"
                          placeholder="Nội dung phản hồi nếu chỉ số chưa đúng"
                          value={feedback[r.id] ?? ''}
                          onChange={(e) => setFeedback({ ...feedback, [r.id]: e.target.value })} />
                        <button className="btn danger small" type="button" disabled={c.busy}
                          onClick={() => void c.act('Đã gửi phản hồi chỉ số cho chủ trọ.',
                            () => billingApi.disputeReading(c.token!, r.id, feedback[r.id] ?? ''))}>
                          Gửi phản hồi
                        </button>
                      </>
                    )}
                  </div>
                </article>
              ))}
            </div>
          </section>

          )}

          {activeTab === 'invoices' && (
          <>
          <section className="surface work-panel gutter">
            <h2 className="panel-heading">{manager ? 'Hóa đơn' : 'Hóa đơn của tôi'}</h2>
            {manager && c.selected.tenancyStatus === 'ACTIVE' && (
              <form className="billing-form" onSubmit={(e) => {
                e.preventDefault()
                void c.act('Đã lập hóa đơn tháng dạng nháp.', () =>
                  billingApi.createMonthlyInvoice(c.token!, c.selected!.tenancyId, invoicePeriod))
              }}>
                <div className="field">
                  <label htmlFor="invoice-period">Kỳ lập hóa đơn</label>
                  <input id="invoice-period" type="month" required value={invoicePeriod}
                    onChange={(e) => setInvoicePeriod(e.target.value)} />
                </div>
                <div className="billing-form-actions">
                  <button className="btn" type="submit" disabled={c.busy}>Lập hóa đơn nháp</button>
                </div>
              </form>
            )}
            {c.invoices.length === 0 && <p className="muted">Chưa có hóa đơn nào.</p>}
            <div className="stack gutter">
              {c.invoices.map((invoice) => (
                <article key={invoice.id} className="billing-card">
                  <div className="row between">
                    <strong>{invoiceType[invoice.type] ?? invoice.type} · {periodLabel(invoice.period)}</strong>
                    <span className="row">
                      {invoice.overdue && <span className="status rejected">Đã quá hạn</span>}
                      <Status value={invoice.status} map={invoiceStatus} />
                    </span>
                  </div>
                  <div className="fact-grid gutter">
                    <div><span>Tổng hóa đơn</span><strong>{money(invoice.totalAmount)}</strong></div>
                    <div><span>Đã thanh toán</span><strong>{money(invoice.paidAmount)}</strong></div>
                    <div><span>Còn phải trả</span><strong>{money(invoice.outstanding)}</strong></div>
                    <div><span>Hạn thanh toán</span><strong>{date(invoice.dueDate)}</strong></div>
                  </div>
                  {invoice.items.length > 0 && (
                    <div className="table-wrap gutter">
                      <table className="billing-table">
                        <thead><tr><th>Nội dung</th><th>Số lượng</th><th>Đơn giá</th><th>Thành tiền</th></tr></thead>
                        <tbody>
                          {invoice.items.map((item) => (
                            <tr key={item.id}>
                              <td>{item.description}</td><td>{num(item.quantity)}</td>
                              <td>{money(item.unitPrice)}</td><td>{money(item.amount)}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                  {(c.payments[invoice.id] ?? []).length > 0 && (
                    <div className="stack gutter">
                      <strong>Lịch sử thanh toán</strong>
                      {(c.payments[invoice.id] ?? []).map((p) => (
                        <p key={p.id} className="tiny muted">
                          {date(p.paidAt)} · {paymentType[p.type] ?? p.type} · {money(p.amount)}
                          {p.overpaidAmount > 0 ? `, nộp thừa ${money(p.overpaidAmount)}` : ''}
                          {p.note ? ` · ${p.note}` : ''}
                        </p>
                      ))}
                    </div>
                  )}
                  {manager && invoice.status === 'DRAFT' && (
                    <div className="row gutter">
                      <button className="btn small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã chốt hóa đơn và khóa chỉ số của kỳ.',
                          () => billingApi.issueInvoice(c.token!, invoice.id))}>Chốt hóa đơn</button>
                      <button className="btn danger small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã hủy hóa đơn nháp.',
                          () => billingApi.cancelInvoice(c.token!, invoice.id))}>Hủy hóa đơn nháp</button>
                    </div>
                  )}
                  {!manager && ['ISSUED', 'PARTIALLY_PAID'].includes(invoice.status)
                    && invoice.outstanding > 0 && (
                    <div className="billing-card gutter">
                      <div className="row between">
                        <span>Thanh toán trực tuyến</span>
                        <span className="status neutral">Mô phỏng</span>
                      </div>
                      <p className="tiny muted">
                        Bản trình diễn trạng thái giao dịch, không thu tiền
                        thật và không ghi nhận thanh toán vào hóa đơn. Số tiền
                        mô phỏng: {money(invoice.outstanding)}.
                      </p>
                      {!simulations[invoice.id] ? (
                        <button className="btn small" type="button" disabled={c.busy}
                          onClick={() => void simulatePayment(invoice)}>
                          Tạo giao dịch mô phỏng
                        </button>
                      ) : simulations[invoice.id].status === 'PENDING_SIMULATION' ? (
                        <div className="stack">
                          <p className="tiny">
                            Mã giao dịch mô phỏng: {simulations[invoice.id].providerRef}
                          </p>
                          <div className="row">
                            <button className="btn small" type="button" disabled={c.busy}
                              onClick={() => void finishSimulation(invoice, true)}>
                              Xác nhận mô phỏng
                            </button>
                            <button className="btn danger small" type="button" disabled={c.busy}
                              onClick={() => void finishSimulation(invoice, false)}>
                              Hủy giao dịch
                            </button>
                          </div>
                        </div>
                      ) : (
                        <p className="notice">
                          {simulations[invoice.id].status === 'SIMULATED_SUCCESS'
                            ? 'Giao dịch mô phỏng thành công, không thu tiền thật.'
                            : 'Giao dịch mô phỏng đã hủy.'}
                        </p>
                      )}
                    </div>
                  )}
                  {!manager && ['ISSUED', 'PARTIALLY_PAID', 'PAID'].includes(invoice.status) && (
                    <div className="billing-inline-form gutter">
                      <div className="field">
                        <label htmlFor={`dispute-${invoice.id}`}>Phản ánh hóa đơn</label>
                        <input id={`dispute-${invoice.id}`}
                          placeholder="Nội dung cần chủ trọ kiểm tra lại"
                          value={disputeText[invoice.id] ?? ''}
                          onChange={(e) => setDisputeText({ ...disputeText, [invoice.id]: e.target.value })} />
                      </div>
                      <button className="btn secondary small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã gửi phản ánh hóa đơn.',
                          () => billingApi.raiseDispute(c.token!, invoice.id,
                            disputeText[invoice.id] ?? '', ''))}>
                        Gửi phản ánh
                      </button>
                    </div>
                  )}
                </article>
              ))}
            </div>
          </section>

          <section className="surface work-panel gutter">
            <h2 className="panel-heading">Phản ánh hóa đơn</h2>
            {c.disputes.length === 0 && <p className="muted">Chưa có phản ánh nào.</p>}
            <div className="stack">
              {c.disputes.map((d) => (
                <article key={d.id} className="billing-card">
                  <div className="row between">
                    <strong>Hóa đơn #{d.invoiceId}</strong>
                    <Status value={d.status} map={disputeStatus} />
                  </div>
                  <p>{d.content}</p>
                  {d.resolutionNote && <p className="notice">Kết quả xử lý: {d.resolutionNote}</p>}
                  {manager && d.status === 'OPEN' && (
                    <div className="billing-inline-form gutter">
                      <div className="field">
                        <label htmlFor={`resolve-note-${d.id}`}>Ghi chú xử lý</label>
                        <input id={`resolve-note-${d.id}`} required
                          value={resolveNote[d.id] ?? ''}
                          onChange={(e) => setResolveNote({ ...resolveNote, [d.id]: e.target.value })} />
                      </div>
                      <div className="field">
                        <label htmlFor={`adjust-${d.id}`}>Số tiền điều chỉnh nếu chấp nhận</label>
                        <input id={`adjust-${d.id}`} type="number"
                          placeholder="Âm là giảm, dương là tăng"
                          value={adjustAmount[d.id] ?? ''}
                          onChange={(e) => setAdjustAmount({ ...adjustAmount, [d.id]: e.target.value })} />
                      </div>
                      <button className="btn small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã chấp nhận phản ánh và tạo hóa đơn điều chỉnh.',
                          () => billingApi.resolveDispute(c.token!, d.id, {
                            accepted: true, note: resolveNote[d.id] ?? '',
                            lines: adjustAmount[d.id]
                              ? [{ description: 'Điều chỉnh theo phản ánh hóa đơn', amount: Number(adjustAmount[d.id]) }]
                              : [],
                          }))}>Chấp nhận và điều chỉnh</button>
                      <button className="btn danger small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã ghi kết quả không chấp nhận phản ánh.',
                          () => billingApi.resolveDispute(c.token!, d.id, {
                            accepted: false, note: resolveNote[d.id] ?? '', lines: [],
                          }))}>Không chấp nhận</button>
                    </div>
                  )}
                </article>
              ))}
            </div>
          </section>

          </>
          )}

          {manager && activeTab === 'payments' && (
          <>
          {c.debt && (
            <section className="surface work-panel gutter">
              <h2 className="panel-heading">Công nợ của lượt thuê</h2>
              <div className="fact-grid">
                <div><span>Tổng đã lập hóa đơn</span><strong>{money(c.debt.totalBilled)}</strong></div>
                <div><span>Tổng đã thanh toán</span><strong>{money(c.debt.totalPaid)}</strong></div>
                <div><span>Còn phải trả</span><strong>{money(c.debt.totalOutstanding)}</strong></div>
                <div><span>Quá hạn</span><strong>{money(c.debt.overdueOutstanding)}</strong></div>
                <div><span>Số dư nộp thừa</span><strong>{money(c.debt.creditBalance)}</strong></div>
                <div><span>Hóa đơn đang mở</span><strong>{c.debt.openInvoices.length}</strong></div>
              </div>
            </section>
          )}

          {manager && c.selected.contractStatus === 'ACTIVE' && (
            <section className="surface work-panel gutter">
              <h2 className="panel-heading">Gia hạn hợp đồng</h2>
              <form className="billing-form" onSubmit={(e) => {
                e.preventDefault()
                void c.act('Đã gia hạn hợp đồng thuê.',
                  () => billingApi.extendContract(
                    c.token!,
                    c.selected!.contractId,
                    extendEndDate,
                  ))
              }}>
                <div className="field">
                  <label htmlFor="extend-contract-end">Ngày kết thúc mới</label>
                  <input id="extend-contract-end" type="date" required
                    value={extendEndDate}
                    onChange={(e) => setExtendEndDate(e.target.value)} />
                </div>
                <div className="billing-form-actions">
                  <button type="submit" className="btn" disabled={c.busy}>
                    Gia hạn hợp đồng
                  </button>
                </div>
              </form>
            </section>
          )}

          <section className="surface work-panel gutter">
            <h2 className="panel-heading">Ghi nhận thanh toán</h2>
            {c.invoices.filter((i) => ['ISSUED', 'PARTIALLY_PAID'].includes(i.status)).length === 0 && (
              <p className="muted">Không có hóa đơn nào đang chờ thanh toán.</p>
            )}
            <div className="stack gutter">
              {c.invoices.filter((i) => ['ISSUED', 'PARTIALLY_PAID'].includes(i.status)).map((invoice) => (
                <article key={invoice.id} className="billing-card">
                  <div className="row between">
                    <strong>{invoiceType[invoice.type] ?? invoice.type} · {periodLabel(invoice.period)}</strong>
                    <span className="row">
                      {invoice.overdue && <span className="status rejected">Đã quá hạn</span>}
                      <Status value={invoice.status} map={invoiceStatus} />
                    </span>
                  </div>
                  <div className="fact-grid gutter">
                    <div><span>Tổng hóa đơn</span><strong>{money(invoice.totalAmount)}</strong></div>
                    <div><span>Đã thanh toán</span><strong>{money(invoice.paidAmount)}</strong></div>
                    <div><span>Còn phải trả</span><strong>{money(invoice.outstanding)}</strong></div>
                    <div><span>Hạn thanh toán</span><strong>{date(invoice.dueDate)}</strong></div>
                  </div>
                  {(c.payments[invoice.id] ?? []).length > 0 && (
                    <div className="stack gutter">
                      <strong>Lịch sử thanh toán</strong>
                      {(c.payments[invoice.id] ?? []).map((p) => (
                        <p key={p.id} className="tiny muted">
                          {date(p.paidAt)} · {paymentType[p.type] ?? p.type} · {money(p.amount)}
                          {p.overpaidAmount > 0 ? `, nộp thừa ${money(p.overpaidAmount)}` : ''}
                          {p.note ? ` · ${p.note}` : ''}
                        </p>
                      ))}
                    </div>
                  )}
                  {manager && ['ISSUED', 'PARTIALLY_PAID'].includes(invoice.status) && (
                    <div className="billing-inline-form gutter">
                      <div className="field">
                        <label htmlFor={`pay-amount-${invoice.id}`}>Số tiền thu</label>
                        <input id={`pay-amount-${invoice.id}`} type="number" min="1"
                          placeholder={String(invoice.outstanding)}
                          value={payAmount[invoice.id] ?? ''}
                          onChange={(e) => setPayAmount({ ...payAmount, [invoice.id]: e.target.value })} />
                      </div>
                      <div className="field">
                        <label htmlFor={`pay-method-${invoice.id}`}>Cách thu</label>
                        <select id={`pay-method-${invoice.id}`}
                          value={payMethod[invoice.id] ?? 'CASH'}
                          onChange={(e) => setPayMethod({ ...payMethod, [invoice.id]: e.target.value })}>
                          <option value="CASH">Tiền mặt</option>
                          <option value="BANK_TRANSFER">Chuyển khoản</option>
                        </select>
                      </div>
                      <div className="field">
                        <label htmlFor={`pay-note-${invoice.id}`}>Ghi chú</label>
                        <input id={`pay-note-${invoice.id}`} value={payNote[invoice.id] ?? ''}
                          onChange={(e) => setPayNote({ ...payNote, [invoice.id]: e.target.value })} />
                      </div>
                      <button className="btn small" type="button" disabled={c.busy}
                        onClick={() => pay(invoice)}>Ghi nhận thanh toán</button>
                      {c.debt && c.debt.creditBalance > 0 && (
                        <button className="btn secondary small" type="button" disabled={c.busy}
                          onClick={() => void c.act('Đã dùng số dư nộp thừa để trả hóa đơn.',
                            () => billingApi.allocateCredit(c.token!, invoice.id,
                              Math.min(c.debt!.creditBalance, invoice.outstanding)))}>
                          Dùng số dư nộp thừa
                        </button>
                      )}
                    </div>
                  )}
                </article>
              ))}
            </div>
          </section>
          </>
          )}

          {activeTab === 'deposit' && (
          <>
          {c.deposit && (
            <section className="surface work-panel gutter">
              <h2 className="panel-heading">Tiền cọc</h2>
              <div className="fact-grid">
                <div><span>Cọc thỏa thuận</span><strong>{money(c.deposit.agreedDeposit)}</strong></div>
                <div><span>Đã thu</span><strong>{money(c.deposit.totalReceived)}</strong></div>
                <div><span>Cọc còn lại</span><strong>{money(c.deposit.balance)}</strong></div>
              </div>
              {manager && (
                <form className="billing-form gutter" onSubmit={(e) => {
                  e.preventDefault()
                  void c.act('Đã ghi giao dịch tiền cọc.', () =>
                    billingApi.recordDeposit(c.token!, c.selected!.contractId, {
                      type: depositKind,
                      effect: depositKind === 'ADJUSTMENT' ? 'CREDIT' : null,
                      amount: Number(depositAmount),
                      invoiceId: depositKind === 'OFFSET' ? Number(depositInvoice) : null,
                      referenceNo: null, note: depositNote || null,
                    }))
                }}>
                  <div className="field">
                    <label htmlFor="deposit-kind">Loại giao dịch cọc</label>
                    <select id="deposit-kind" value={depositKind}
                      onChange={(e) => setDepositKind(e.target.value)}>
                      <option value="RECEIPT">Thu tiền cọc</option>
                      <option value="OFFSET">Đối trừ vào hóa đơn</option>
                      <option value="ADJUSTMENT">Điều chỉnh tăng cọc</option>
                    </select>
                  </div>
                  <div className="field">
                    <label htmlFor="deposit-amount">Số tiền</label>
                    <input id="deposit-amount" type="number" min="1" required
                      value={depositAmount} onChange={(e) => setDepositAmount(e.target.value)} />
                  </div>
                  {depositKind === 'OFFSET' && (
                    <div className="field">
                      <label htmlFor="deposit-invoice">Hóa đơn được đối trừ</label>
                      <select id="deposit-invoice" required value={depositInvoice}
                        onChange={(e) => setDepositInvoice(e.target.value)}>
                        <option value="">Chọn hóa đơn còn nợ</option>
                        {c.invoices.filter((i) => i.outstanding > 0).map((i) => (
                          <option key={i.id} value={i.id}>
                            {invoiceType[i.type]} {periodLabel(i.period)} — còn {money(i.outstanding)}
                          </option>
                        ))}
                      </select>
                    </div>
                  )}
                  <div className="field">
                    <label htmlFor="deposit-note">Ghi chú</label>
                    <input id="deposit-note" value={depositNote}
                      onChange={(e) => setDepositNote(e.target.value)} />
                  </div>
                  <div className="billing-form-actions">
                    <button className="btn" type="submit" disabled={c.busy}>Ghi giao dịch cọc</button>
                  </div>
                </form>
              )}
              <div className="stack gutter">
                {c.deposit.transactions.map((t) => (
                  <p key={t.id} className="tiny muted">
                    {date(t.createdAt)} · {depositType[t.type] ?? t.type} · {money(t.amount)}
                    {t.invoiceId ? ` · hóa đơn #${t.invoiceId}` : ''}
                    {t.note ? ` · ${t.note}` : ''}
                  </p>
                ))}
              </div>
            </section>
          )}

          <section className="surface work-panel gutter">
            <h2 className="panel-heading">Quyết toán trả phòng</h2>
            {!c.settlement && manager && c.selected.tenancyStatus === 'ACTIVE' && (
              <form className="billing-form" onSubmit={(e) => {
                e.preventDefault()
                void c.act('Đã lập quyết toán trả phòng.', () =>
                  billingApi.createSettlement(c.token!, c.selected!.tenancyId, {
                    moveOutDate,
                    electricEnd: settleElectric ? Number(settleElectric) : null,
                    waterEnd: settleWater ? Number(settleWater) : null,
                    electricPhotoUrl: null, waterPhotoUrl: null,
                    deductions: deductionName && deductionAmount
                      ? [{ description: deductionName, amount: Number(deductionAmount) }]
                      : [],
                  }))
              }}>
                <div className="field">
                  <label htmlFor="move-out">Ngày trả phòng</label>
                  <input id="move-out" type="date" required value={moveOutDate}
                    onChange={(e) => setMoveOutDate(e.target.value)} />
                </div>
                <div className="field">
                  <label htmlFor="settle-electric">Chỉ số điện lúc trả phòng</label>
                  <input id="settle-electric" type="number" min="0" step="0.01"
                    value={settleElectric} onChange={(e) => setSettleElectric(e.target.value)} />
                </div>
                {c.selected.waterMode === 'METERED' && (
                  <div className="field">
                    <label htmlFor="settle-water">Chỉ số nước lúc trả phòng</label>
                    <input id="settle-water" type="number" min="0" step="0.01"
                      value={settleWater} onChange={(e) => setSettleWater(e.target.value)} />
                  </div>
                )}
                <div className="field">
                  <label htmlFor="deduction-name">Khoản khấu trừ nếu có</label>
                  <input id="deduction-name" placeholder="Ví dụ: sửa ổ khóa"
                    value={deductionName} onChange={(e) => setDeductionName(e.target.value)} />
                </div>
                <div className="field">
                  <label htmlFor="deduction-amount">Số tiền khấu trừ</label>
                  <input id="deduction-amount" type="number" min="1"
                    value={deductionAmount} onChange={(e) => setDeductionAmount(e.target.value)} />
                </div>
                <div className="billing-form-actions">
                  <button className="btn" type="submit" disabled={c.busy}>Lập quyết toán</button>
                </div>
              </form>
            )}
            {!c.settlement && !manager && (
              <p className="muted">Chưa có quyết toán trả phòng cho lượt thuê này.</p>
            )}
            {c.settlement && (
              <>
                <div className="row between">
                  <strong>Ngày trả phòng {date(c.settlement.moveOutDate)}</strong>
                  <Status value={c.settlement.status}
                    map={{ PENDING: 'Đang chờ hoàn tất', COMPLETED: 'Đã thanh lý xong' }} />
                </div>
                <div className="fact-grid gutter">
                  <div><span>Tổng phải quyết toán</span><strong>{money(c.settlement.totalDue)}</strong></div>
                  <div><span>Cọc trước quyết toán</span><strong>{money(c.settlement.depositBalanceBefore)}</strong></div>
                  <div><span>Đã đối trừ cọc</span><strong>{money(c.settlement.offsetAmount)}</strong></div>
                  <div><span>Kết quả</span><strong>
                    {c.settlement.result === 'REFUND' ? 'Hoàn cọc cho người thuê'
                      : c.settlement.result === 'COLLECT_MORE' ? 'Người thuê nộp thêm' : 'Vừa đủ'}
                  </strong></div>
                  <div><span>Số tiền hoàn cọc</span><strong>{money(c.settlement.refundAmount)}</strong></div>
                  <div><span>Số tiền thu thêm</span><strong>{money(c.settlement.collectAmount)}</strong></div>
                  <div><span>Cọc còn lại hiện tại</span><strong>{money(c.settlement.depositBalanceNow)}</strong></div>
                  <div><span>Số dư nộp thừa</span><strong>{money(c.settlement.creditBalance)}</strong></div>
                </div>
                {manager && c.settlement.status !== 'COMPLETED' && (
                  <div className="row gutter">
                    {c.settlement.refundAmount > 0 && !c.settlement.refundRecorded && (
                      <button className="btn small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã ghi nhận hoàn tiền cọc.',
                          () => billingApi.refundSettlement(c.token!, c.selected!.tenancyId))}>
                        Ghi nhận đã hoàn cọc
                      </button>
                    )}
                    <button className="btn secondary small" type="button" disabled={c.busy}
                      onClick={() => void c.act('Đã hoàn tất thanh lý lượt thuê.',
                        () => billingApi.completeSettlement(c.token!, c.selected!.tenancyId))}>
                      Hoàn tất thanh lý
                    </button>
                  </div>
                )}
              </>
            )}
          </section>
          </>
          )}
        </>
      )}
    </WorkspaceShell>
  )
}

export default BillingPage
