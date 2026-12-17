import { useState } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import { useRentalOperationsPage } from '../../../controllers/billing/useRentalOperationsPage'
import { billingApi } from '../../../models/api/billing/billingApi'

const today = () => {
  const date = new Date()
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

const dateLabel = (value: string | null | undefined) =>
  value ? new Date(`${value.slice(0, 10)}T00:00:00`).toLocaleDateString('vi-VN') : '—'
const money = (value: number) => `${Number(value).toLocaleString('vi-VN')} đ`
const label = (value: string) => ({
  PENDING: 'Chờ duyệt',
  REQUESTED: 'Đã yêu cầu',
  SCHEDULED: 'Đã lên lịch',
  INSPECTED: 'Đã kiểm tra',
  CANCELLED: 'Đã hủy',
  APPROVED: 'Đã duyệt',
  REJECTED: 'Từ chối',
  REMOVED: 'Đã gỡ',
  COMPLETED: 'Đã hoàn tất',
  OPEN: 'Mới báo',
  ASSIGNED: 'Đã phân công',
  IN_PROGRESS: 'Đang xử lý',
  RESOLVED: 'Đã giải quyết',
  GOOD: 'Tốt',
  DAMAGED: 'Hư hỏng',
  MISSING: 'Bị mất',
  MOTORBIKE: 'Xe máy',
  BICYCLE: 'Xe đạp',
  CAR: 'Ô tô',
  OTHER: 'Khác',
}[value] ?? value)
const statusClass = (value: string) =>
  ['REJECTED', 'CANCELLED', 'REMOVED'].includes(value)
    ? 'status rejected'
    : ['PENDING', 'REQUESTED', 'OPEN', 'ASSIGNED', 'IN_PROGRESS'].includes(value)
      ? 'status pending' : 'status'

function RentalOperationsPage() {
  const c = useRentalOperationsPage()
  const [targetRoomId, setTargetRoomId] = useState('')
  const [roomChangeReason, setRoomChangeReason] = useState('')
  const [residentName, setResidentName] = useState('')
  const [residentPhone, setResidentPhone] = useState('')
  const [residentEmail, setResidentEmail] = useState('')
  const [residentNote, setResidentNote] = useState('')
  const [moveOutDate, setMoveOutDate] = useState('')
  const [moveOutNote, setMoveOutNote] = useState('')
  const [scheduleDates, setScheduleDates] = useState<Record<number, string>>({})
  const [assetName, setAssetName] = useState('')
  const [assetCondition, setAssetCondition] = useState('GOOD')
  const [assetNote, setAssetNote] = useState('')
  const [assetCharge, setAssetCharge] = useState('0')
  const [inspectionNotes, setInspectionNotes] = useState<Record<number, string>>({})
  const [vehiclePlate, setVehiclePlate] = useState('')
  const [vehicleType, setVehicleType] = useState('MOTORBIKE')
  const [vehicleDescription, setVehicleDescription] = useState('')
  const [parkingFees, setParkingFees] = useState<Record<number, string>>({})
  const [stayName, setStayName] = useState('')
  const [stayPhone, setStayPhone] = useState('')
  const [stayStart, setStayStart] = useState('')
  const [stayEnd, setStayEnd] = useState('')
  const [stayPurpose, setStayPurpose] = useState('')
  const [incidentTitle, setIncidentTitle] = useState('')
  const [incidentDescription, setIncidentDescription] = useState('')
  const [incidentPriority, setIncidentPriority] = useState('NORMAL')
  const [incidentMessages, setIncidentMessages] = useState<Record<number, string>>({})
  const [incidentStatuses, setIncidentStatuses] = useState<Record<number, string>>({})
  const [incidentAssignees, setIncidentAssignees] = useState<Record<number, number>>({})
  const [decisionNotes, setDecisionNotes] = useState<Record<number, string>>({})

  if (!c.token) return null
  const manager = Boolean(c.selected?.manager)
  const active = c.selected?.tenancyStatus === 'ACTIVE'
  const roomChanges = c.roomChanges.filter((item) =>
    item.tenancyId === c.selected?.tenancyId)

  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Quản lý cư trú</h1>
          <p>
            {manager
              ? 'Quản lý chuyển phòng, người ở, phương tiện, lưu trú và sự cố.'
              : 'Gửi yêu cầu và theo dõi các hoạt động trong lượt thuê của bạn.'}
          </p>
        </div>
      </div>
      {c.error && <div className="alert error" role="alert">{c.error}</div>}
      {c.notice && <div className="alert success" role="status">{c.notice}</div>}
      {c.loading && <p className="loading-note">Đang tải dữ liệu cư trú...</p>}
      {!c.loading && c.tenancies.length === 0 && (
        <div className="empty-state">
          <h3>Chưa có lượt thuê</h3>
          <p>Các chức năng cư trú sẽ hiện khi lượt thuê được tạo.</p>
        </div>
      )}
      {!c.loading && c.selected && (
        <div className="stack">
          <section className="surface work-panel">
            <div className="field">
              <label htmlFor="operations-tenancy">Lượt thuê</label>
              <select id="operations-tenancy" value={c.selected.tenancyId}
                onChange={(event) => void c.choose(Number(event.target.value))}>
                {c.tenancies.map((tenancy) => (
                  <option key={tenancy.tenancyId} value={tenancy.tenancyId}>
                    {tenancy.roomTitle} — {tenancy.tenantName}
                  </option>
                ))}
              </select>
            </div>
            <p className="tiny muted gutter">
              {c.selected.roomAddress} · {c.selected.tenantName}
              {' '}· Sức chứa đã đăng ký: {c.selected.occupantCount} người
            </p>
          </section>

          <section className="surface work-panel">
            <h2>Yêu cầu đổi phòng</h2>
            {!manager && active && (
              <form className="billing-form gutter" onSubmit={(event) => {
                event.preventDefault()
                void c.act('Đã gửi yêu cầu đổi phòng.', async () => {
                  await billingApi.createRoomChange(c.token!, c.selected!.tenancyId, {
                    targetRoomId: Number(targetRoomId), reason: roomChangeReason,
                  })
                  setTargetRoomId(''); setRoomChangeReason('')
                })
              }}>
                <div className="field">
                  <label htmlFor="target-room">Phòng muốn chuyển đến</label>
                  <select id="target-room" required value={targetRoomId}
                    onChange={(event) => setTargetRoomId(event.target.value)}>
                    <option value="">Chọn phòng còn trống</option>
                    {c.roomOptions.map((room) => (
                      <option key={room.id} value={room.id}>
                        {room.title} — {room.address}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="room-change-reason">Lý do</label>
                  <input id="room-change-reason" value={roomChangeReason}
                    onChange={(event) => setRoomChangeReason(event.target.value)} />
                </div>
                <button className="btn" type="submit" disabled={c.busy || !targetRoomId}>
                  Gửi yêu cầu
                </button>
              </form>
            )}
            <div className="stack gutter">
              {roomChanges.length === 0 && <p className="muted">Chưa có yêu cầu đổi phòng.</p>}
              {roomChanges.map((item) => (
                <article className="surface work-panel" key={item.id}>
                  <div className="row between">
                    <strong>{item.fromRoomTitle} → {item.targetRoomTitle}</strong>
                    <span className={statusClass(item.status)}>{label(item.status)}</span>
                  </div>
                  <p className="tiny muted">
                    {item.requestedBy} · {dateLabel(item.createdAt)}
                    {item.reason ? ` · ${item.reason}` : ''}
                  </p>
                  {item.newMonthlyRent !== null && (
                    <p className="tiny">
                      Tiền thuê: {money(item.previousMonthlyRent ?? 0)}
                      {' '}→ {money(item.newMonthlyRent)}/tháng
                    </p>
                  )}
                  {item.resolutionNote && <p>{item.resolutionNote}</p>}
                  {manager && item.status === 'PENDING' && (
                    <div className="row gutter">
                      <input aria-label="Ghi chú đổi phòng"
                        value={decisionNotes[item.id] ?? ''}
                        onChange={(event) => setDecisionNotes((current) => ({
                          ...current, [item.id]: event.target.value,
                        }))} />
                      <button className="btn" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã duyệt chuyển phòng.', () =>
                          billingApi.decideRoomChange(c.token!, item.id, true,
                            decisionNotes[item.id] ?? ''))}>Duyệt</button>
                      <button className="btn danger" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã từ chối yêu cầu đổi phòng.', () =>
                          billingApi.decideRoomChange(c.token!, item.id, false,
                            decisionNotes[item.id] ?? ''))}>Từ chối</button>
                    </div>
                  )}
                </article>
              ))}
            </div>
          </section>

          <section className="surface work-panel">
            <h2>Người ở cùng</h2>
            {active && (
              <form className="billing-form gutter" onSubmit={(event) => {
                event.preventDefault()
                void c.act('Đã thêm thành viên cư trú.', async () => {
                  await billingApi.addResident(c.token!, c.selected!.tenancyId, {
                    fullName: residentName, phone: residentPhone,
                    email: residentEmail, note: residentNote,
                  })
                  setResidentName(''); setResidentPhone('')
                  setResidentEmail(''); setResidentNote('')
                })
              }}>
                <div className="field"><label htmlFor="resident-name">Họ tên</label>
                  <input id="resident-name" required value={residentName}
                    onChange={(event) => setResidentName(event.target.value)} /></div>
                <div className="field"><label htmlFor="resident-phone">Điện thoại</label>
                  <input id="resident-phone" value={residentPhone}
                    onChange={(event) => setResidentPhone(event.target.value)} /></div>
                <div className="field"><label htmlFor="resident-email">Email</label>
                  <input id="resident-email" type="email" value={residentEmail}
                    onChange={(event) => setResidentEmail(event.target.value)} /></div>
                <div className="field"><label htmlFor="resident-note">Ghi chú</label>
                  <input id="resident-note" value={residentNote}
                    onChange={(event) => setResidentNote(event.target.value)} /></div>
                <button className="btn" type="submit" disabled={c.busy}>Thêm người ở</button>
              </form>
            )}
            <div className="stack gutter">
              {c.residents.filter((resident) => resident.active).length === 0
                && <p className="muted">Chưa khai báo người ở cùng.</p>}
              {c.residents.filter((resident) => resident.active).map((resident) => (
                <div className="row between" key={resident.id}>
                  <span>{resident.fullName}
                    {resident.phone ? ` · ${resident.phone}` : ''}
                    {resident.email ? ` · ${resident.email}` : ''}
                    {resident.note ? ` · ${resident.note}` : ''}
                  </span>
                  <button type="button" className="btn danger small" disabled={c.busy}
                    onClick={() => void c.act('Đã gỡ thành viên khỏi lượt thuê.', () =>
                      billingApi.removeResident(c.token!, resident.id))}>Gỡ</button>
                </div>
              ))}
            </div>
          </section>

          <section className="surface work-panel">
            <h2>Đăng ký trả phòng và kiểm tra tài sản</h2>
            {!manager && active && !c.moveOuts.some((item) =>
              ['REQUESTED', 'SCHEDULED'].includes(item.status)) && (
              <form className="billing-form gutter" onSubmit={(event) => {
                event.preventDefault()
                void c.act('Đã gửi yêu cầu trả phòng.', async () => {
                  await billingApi.createMoveOutRequest(c.token!, c.selected!.tenancyId, {
                    requestedDate: moveOutDate, note: moveOutNote,
                  })
                  setMoveOutDate(''); setMoveOutNote('')
                })
              }}>
                <div className="field"><label htmlFor="move-out-date">Ngày dự kiến trả</label>
                  <input id="move-out-date" type="date" min={today()} required
                    value={moveOutDate}
                    onChange={(event) => setMoveOutDate(event.target.value)} /></div>
                <div className="field"><label htmlFor="move-out-note">Ghi chú</label>
                  <input id="move-out-note" value={moveOutNote}
                    onChange={(event) => setMoveOutNote(event.target.value)} /></div>
                <button className="btn" type="submit" disabled={c.busy}>Đăng ký trả phòng</button>
              </form>
            )}
            <div className="stack gutter">
              {c.moveOuts.length === 0 && <p className="muted">Chưa có yêu cầu trả phòng.</p>}
              {c.moveOuts.map((request) => (
                <article className="surface work-panel" key={request.id}>
                  <div className="row between">
                    <strong>Ngày yêu cầu: {dateLabel(request.requestedDate)}
                      {request.scheduledDate
                        ? ` · Lịch kiểm tra: ${dateLabel(request.scheduledDate)}` : ''}
                    </strong>
                    <span className={statusClass(request.status)}>{label(request.status)}</span>
                  </div>
                  {request.note && <p>{request.note}</p>}
                  {request.inspectionNote && <p>Ghi chú kiểm tra: {request.inspectionNote}</p>}
                  {request.assets.map((asset) => (
                    <p className="tiny" key={asset.id}>
                      {asset.assetName}: {label(asset.condition)}
                      {asset.note ? ` — ${asset.note}` : ''}
                      {asset.estimatedCharge > 0
                        ? ` · Dự kiến khấu trừ ${money(asset.estimatedCharge)}` : ''}
                    </p>
                  ))}
                  {manager && ['REQUESTED', 'SCHEDULED'].includes(request.status) && (
                    <div className="stack gutter">
                      <form className="row" onSubmit={(event) => {
                        event.preventDefault()
                        void c.act('Đã cập nhật lịch kiểm tra.', () =>
                          billingApi.scheduleMoveOut(c.token!, request.id,
                            scheduleDates[request.id] ?? request.requestedDate, ''))
                      }}>
                        <div className="field"><label htmlFor={`schedule-${request.id}`}>Ngày kiểm tra</label>
                          <input id={`schedule-${request.id}`} type="date" min={today()}
                            required value={scheduleDates[request.id] ?? request.scheduledDate ?? request.requestedDate}
                            onChange={(event) => setScheduleDates((current) => ({
                              ...current, [request.id]: event.target.value,
                            }))} /></div>
                        <button className="btn small" type="submit" disabled={c.busy}>Lên lịch</button>
                      </form>
                      {request.status === 'SCHEDULED' && (
                        <>
                          <form className="billing-form" onSubmit={(event) => {
                            event.preventDefault()
                            void c.act('Đã ghi nhận tài sản khi trả phòng.', async () => {
                              await billingApi.addMoveOutAsset(c.token!, request.id, {
                                assetName, condition: assetCondition,
                                note: assetNote, estimatedCharge: Number(assetCharge),
                              })
                              setAssetName(''); setAssetNote(''); setAssetCharge('0')
                            })
                          }}>
                            <div className="field"><label htmlFor={`asset-name-${request.id}`}>Tài sản</label>
                              <input id={`asset-name-${request.id}`} required value={assetName}
                                onChange={(event) => setAssetName(event.target.value)} /></div>
                            <div className="field"><label htmlFor={`asset-condition-${request.id}`}>Tình trạng</label>
                              <select id={`asset-condition-${request.id}`} value={assetCondition}
                                onChange={(event) => setAssetCondition(event.target.value)}>
                                <option value="GOOD">Tốt</option>
                                <option value="DAMAGED">Hư hỏng</option>
                                <option value="MISSING">Bị mất</option>
                              </select></div>
                            <div className="field"><label htmlFor={`asset-note-${request.id}`}>Ghi chú</label>
                              <input id={`asset-note-${request.id}`} value={assetNote}
                                onChange={(event) => setAssetNote(event.target.value)} /></div>
                            <div className="field"><label htmlFor={`asset-charge-${request.id}`}>Khấu trừ dự kiến</label>
                              <input id={`asset-charge-${request.id}`} type="number" min="0"
                                step="1000" value={assetCharge}
                                onChange={(event) => setAssetCharge(event.target.value)} /></div>
                            <button className="btn small" type="submit" disabled={c.busy}>Thêm tài sản</button>
                          </form>
                          <div className="row">
                            <input aria-label="Kết luận kiểm tra"
                              placeholder="Kết luận kiểm tra tài sản"
                              value={inspectionNotes[request.id] ?? ''}
                              onChange={(event) => setInspectionNotes((current) => ({
                                ...current, [request.id]: event.target.value,
                              }))} />
                            <button className="btn" type="button"
                              disabled={c.busy || request.scheduledDate! > today()}
                              onClick={() => void c.act('Đã hoàn tất kiểm tra trả phòng.', () =>
                                billingApi.completeMoveOutInspection(c.token!, request.id,
                                  inspectionNotes[request.id] ?? ''))}>
                              Hoàn tất kiểm tra
                            </button>
                          </div>
                        </>
                      )}
                    </div>
                  )}
                  {!manager && ['REQUESTED', 'SCHEDULED'].includes(request.status) && (
                    <button className="btn danger small gutter" type="button" disabled={c.busy}
                      onClick={() => void c.act('Đã hủy yêu cầu trả phòng.', () =>
                        billingApi.cancelMoveOut(c.token!, request.id))}>Hủy yêu cầu</button>
                  )}
                </article>
              ))}
            </div>
          </section>

          <section className="surface work-panel">
            <h2>Phương tiện và phí gửi xe</h2>
            {!manager && active && (
              <form className="billing-form gutter" onSubmit={(event) => {
                event.preventDefault()
                void c.act('Đã gửi đăng ký phương tiện.', async () => {
                  await billingApi.registerVehicle(c.token!, c.selected!.tenancyId, {
                    licensePlate: vehiclePlate, vehicleType,
                    description: vehicleDescription,
                  })
                  setVehiclePlate(''); setVehicleDescription('')
                })
              }}>
                <div className="field"><label htmlFor="vehicle-plate">Biển số</label>
                  <input id="vehicle-plate" required value={vehiclePlate}
                    onChange={(event) => setVehiclePlate(event.target.value)} /></div>
                <div className="field"><label htmlFor="vehicle-type">Loại xe</label>
                  <select id="vehicle-type" value={vehicleType}
                    onChange={(event) => setVehicleType(event.target.value)}>
                    <option value="MOTORBIKE">Xe máy</option>
                    <option value="BICYCLE">Xe đạp</option>
                    <option value="CAR">Ô tô</option>
                    <option value="OTHER">Khác</option>
                  </select></div>
                <div className="field"><label htmlFor="vehicle-description">Mô tả</label>
                  <input id="vehicle-description" value={vehicleDescription}
                    onChange={(event) => setVehicleDescription(event.target.value)} /></div>
                <button className="btn" type="submit" disabled={c.busy}>Đăng ký xe</button>
              </form>
            )}
            <div className="stack gutter">
              {c.vehicles.length === 0 && <p className="muted">Chưa đăng ký phương tiện.</p>}
              {c.vehicles.map((vehicle) => (
                <article className="surface work-panel" key={vehicle.id}>
                  <div className="row between">
                    <strong>{vehicle.licensePlate} · {label(vehicle.vehicleType)}</strong>
                    <span className={statusClass(vehicle.status)}>{label(vehicle.status)}</span>
                  </div>
                  {vehicle.description && <p>{vehicle.description}</p>}
                  <p className="tiny">Phí gửi xe: {money(vehicle.monthlyParkingFee)}/tháng</p>
                  {vehicle.decisionNote && <p>{vehicle.decisionNote}</p>}
                  {manager && vehicle.status === 'PENDING' && (
                    <div className="row gutter">
                      <input aria-label={`Phí gửi xe ${vehicle.licensePlate}`} type="number"
                        min="0" step="1000"
                        value={parkingFees[vehicle.id] ?? '0'}
                        onChange={(event) => setParkingFees((current) => ({
                          ...current, [vehicle.id]: event.target.value,
                        }))} />
                      <button className="btn small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã duyệt phương tiện và phí gửi xe.', () =>
                          billingApi.decideVehicle(c.token!, vehicle.id, true,
                            Number(parkingFees[vehicle.id] ?? 0), ''))}>Duyệt</button>
                      <button className="btn danger small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã từ chối đăng ký phương tiện.', () =>
                          billingApi.decideVehicle(c.token!, vehicle.id, false, 0, ''))}>Từ chối</button>
                    </div>
                  )}
                  {vehicle.status === 'APPROVED' && active && (
                    <button className="btn danger small gutter" type="button" disabled={c.busy}
                      onClick={() => void c.act('Đã gỡ phương tiện khỏi lượt thuê.', () =>
                        billingApi.removeVehicle(c.token!, vehicle.id))}>Gỡ phương tiện</button>
                  )}
                </article>
              ))}
            </div>
          </section>

          <section className="surface work-panel">
            <h2>Đăng ký lưu trú tạm thời</h2>
            {!manager && active && (
              <form className="billing-form gutter" onSubmit={(event) => {
                event.preventDefault()
                void c.act('Đã gửi đăng ký lưu trú.', async () => {
                  await billingApi.registerTemporaryStay(c.token!, c.selected!.tenancyId, {
                    guestName: stayName, guestPhone: stayPhone,
                    startDate: stayStart, endDate: stayEnd, purpose: stayPurpose,
                  })
                  setStayName(''); setStayPhone(''); setStayStart('')
                  setStayEnd(''); setStayPurpose('')
                })
              }}>
                <div className="field"><label htmlFor="stay-name">Tên khách</label>
                  <input id="stay-name" required value={stayName}
                    onChange={(event) => setStayName(event.target.value)} /></div>
                <div className="field"><label htmlFor="stay-phone">Điện thoại khách</label>
                  <input id="stay-phone" value={stayPhone}
                    onChange={(event) => setStayPhone(event.target.value)} /></div>
                <div className="field"><label htmlFor="stay-start">Từ ngày</label>
                  <input id="stay-start" type="date" min={today()} required value={stayStart}
                    onChange={(event) => setStayStart(event.target.value)} /></div>
                <div className="field"><label htmlFor="stay-end">Đến ngày</label>
                  <input id="stay-end" type="date" min={stayStart || today()} required value={stayEnd}
                    onChange={(event) => setStayEnd(event.target.value)} /></div>
                <div className="field"><label htmlFor="stay-purpose">Mục đích</label>
                  <input id="stay-purpose" value={stayPurpose}
                    onChange={(event) => setStayPurpose(event.target.value)} /></div>
                <button className="btn" type="submit" disabled={c.busy}>Gửi đăng ký</button>
              </form>
            )}
            <div className="stack gutter">
              {c.temporaryStays.length === 0 && <p className="muted">Chưa có đăng ký lưu trú.</p>}
              {c.temporaryStays.map((stay) => (
                <article className="surface work-panel" key={stay.id}>
                  <div className="row between">
                    <strong>{stay.guestName} · {dateLabel(stay.startDate)} đến {dateLabel(stay.endDate)}</strong>
                    <span className={statusClass(stay.status)}>{label(stay.status)}</span>
                  </div>
                  <p>{stay.guestPhone ?? 'Không có số điện thoại'}
                    {stay.purpose ? ` · ${stay.purpose}` : ''}</p>
                  {stay.decisionNote && <p>{stay.decisionNote}</p>}
                  {manager && stay.status === 'PENDING' && (
                    <div className="row gutter">
                      <button className="btn small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã duyệt đăng ký lưu trú.', () =>
                          billingApi.decideTemporaryStay(c.token!, stay.id, true, ''))}>Duyệt</button>
                      <button className="btn danger small" type="button" disabled={c.busy}
                        onClick={() => void c.act('Đã từ chối đăng ký lưu trú.', () =>
                          billingApi.decideTemporaryStay(c.token!, stay.id, false, ''))}>Từ chối</button>
                    </div>
                  )}
                  {manager && stay.status === 'APPROVED' && stay.endDate <= today() && (
                    <button className="btn secondary small gutter" type="button" disabled={c.busy}
                      onClick={() => void c.act('Đã hoàn tất lưu trú.', () =>
                        billingApi.completeTemporaryStay(c.token!, stay.id))}>Đánh dấu hoàn tất</button>
                  )}
                </article>
              ))}
            </div>
          </section>

          <section className="surface work-panel">
            <h2>Báo cáo và xử lý sự cố</h2>
            {!manager && active && (
              <form className="billing-form gutter" onSubmit={(event) => {
                event.preventDefault()
                void c.act('Đã gửi báo cáo sự cố.', async () => {
                  await billingApi.createIncident(c.token!, c.selected!.tenancyId, {
                    title: incidentTitle, description: incidentDescription,
                    priority: incidentPriority,
                  })
                  setIncidentTitle(''); setIncidentDescription('')
                })
              }}>
                <div className="field"><label htmlFor="incident-title">Tiêu đề</label>
                  <input id="incident-title" required value={incidentTitle}
                    onChange={(event) => setIncidentTitle(event.target.value)} /></div>
                <div className="field"><label htmlFor="incident-priority">Mức độ</label>
                  <select id="incident-priority" value={incidentPriority}
                    onChange={(event) => setIncidentPriority(event.target.value)}>
                    <option value="LOW">Thấp</option><option value="NORMAL">Bình thường</option>
                    <option value="HIGH">Cao</option><option value="URGENT">Khẩn cấp</option>
                  </select></div>
                <div className="field"><label htmlFor="incident-description">Mô tả</label>
                  <textarea id="incident-description" required value={incidentDescription}
                    onChange={(event) => setIncidentDescription(event.target.value)} /></div>
                <button className="btn" type="submit" disabled={c.busy}>Gửi báo cáo</button>
              </form>
            )}
            <div className="stack gutter">
              {c.incidents.length === 0 && <p className="muted">Chưa có báo cáo sự cố.</p>}
              {c.incidents.map((incident) => (
                <article className="surface work-panel" key={incident.id}>
                  <div className="row between">
                    <strong>{incident.title} · {label(incident.priority)}</strong>
                    <span className={statusClass(incident.status)}>{label(incident.status)}</span>
                  </div>
                  <p>{incident.description}</p>
                  <p className="tiny muted">
                    Người báo: {incident.reporterName}
                    {' '}· Phụ trách: {incident.assigneeName ?? 'Chưa phân công'}
                  </p>
                  {incident.updates.map((update) => (
                    <p className="tiny" key={update.id}>
                      {dateLabel(update.createdAt)} · {update.actorName}
                      {' '}· {label(update.status)} · {update.message}
                    </p>
                  ))}
                  {manager && !['RESOLVED', 'REJECTED'].includes(incident.status) && (
                    <div className="stack gutter">
                      {!incident.assigneeId && (
                        <div className="row">
                          <select aria-label="Người phụ trách sự cố"
                            value={incidentAssignees[incident.id] ?? c.user?.id ?? ''}
                            onChange={(event) => setIncidentAssignees((current) => ({
                              ...current, [incident.id]: Number(event.target.value),
                            }))}>
                            {c.user && <option value={c.user.id}>Giao cho tôi</option>}
                            {c.selected && c.user?.id !== c.selected.landlordId
                              && <option value={c.selected.landlordId}>Giao cho chủ trọ</option>}
                          </select>
                          <button className="btn small" type="button"
                            disabled={c.busy || !c.user}
                            onClick={() => void c.act('Đã phân công sự cố.', () =>
                              billingApi.assignIncident(c.token!, incident.id,
                                incidentAssignees[incident.id] ?? c.user!.id,
                                'Đã phân công xử lý sự cố.'))}>Phân công</button>
                        </div>
                      )}
                      {incident.assigneeId && (
                        <div className="row">
                          <select aria-label="Trạng thái xử lý"
                            value={incidentStatuses[incident.id] ?? 'IN_PROGRESS'}
                            onChange={(event) => setIncidentStatuses((current) => ({
                              ...current, [incident.id]: event.target.value,
                            }))}>
                            <option value="IN_PROGRESS">Đang xử lý</option>
                            <option value="RESOLVED">Đã giải quyết</option>
                            <option value="REJECTED">Đóng / không xử lý</option>
                          </select>
                          <input aria-label="Cập nhật tiến độ"
                            placeholder="Ghi chú tiến độ"
                            value={incidentMessages[incident.id] ?? ''}
                            onChange={(event) => setIncidentMessages((current) => ({
                              ...current, [incident.id]: event.target.value,
                            }))} />
                          <button className="btn small" type="button" disabled={c.busy
                            || !incidentMessages[incident.id]?.trim()}
                            onClick={() => void c.act('Đã cập nhật tiến độ sự cố.', () =>
                              billingApi.updateIncident(c.token!, incident.id,
                                incidentStatuses[incident.id] ?? 'IN_PROGRESS',
                                incidentMessages[incident.id] ?? ''))}>
                            Cập nhật
                          </button>
                        </div>
                      )}
                    </div>
                  )}
                </article>
              ))}
            </div>
          </section>
        </div>
      )}
    </WorkspaceShell>
  )
}

export default RentalOperationsPage
