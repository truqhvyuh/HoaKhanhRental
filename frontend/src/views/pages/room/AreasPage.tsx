import { useState } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import { useAreasPage } from '../../../controllers/modules/useModulePages'
import {
  moduleApi, type AreaManager, type RentalArea,
} from '../../../models/api/modules/moduleApi'


function billingLabel(method: string) {
  if (method === 'PER_PERSON') return 'Tính theo người'
  if (method === 'PER_METER') return 'Tính theo khối hoặc số đo'
  return 'Cố định theo phòng'
}
const money = (v: number | null) =>
  v === null ? 'Chưa có giá' : `${Number(v).toLocaleString('vi-VN')} đ`

function AreasPage() {
  const page = useAreasPage()
  const [form, setForm] = useState({ name: '', address: '', rules: '', viewingHours: '', latitude: '', longitude: '' })
  const [editing, setEditing] = useState<RentalArea | null>(null)
  const [serviceForm, setServiceForm] = useState<Record<number, {
    name: string; unit: string; billingMethod: string; price: string; effectiveFrom: string
  }>>({})
  const [priceForm, setPriceForm] = useState<Record<number, { price: string; from: string }>>({})
  const [managers, setManagers] = useState<Record<number, AreaManager[]>>({})
  const [managerEmail, setManagerEmail] = useState<Record<number, string>>({})
  const [openManagers, setOpenManagers] = useState<Record<number, boolean>>({})
  const today = new Date().toISOString().slice(0, 10)



  async function submitArea(e: React.FormEvent) {
    e.preventDefault()
    const body = {
      name: form.name, address: form.address,
      rules: form.rules, viewingHours: form.viewingHours,
      latitude: form.latitude === '' ? null : Number(form.latitude),
      longitude: form.longitude === '' ? null : Number(form.longitude),
    }
    const ok = editing
      ? await page.update(editing.id, body)
      : await page.create(body)
    if (ok) {
      setForm({ name: '', address: '', rules: '', viewingHours: '', latitude: '', longitude: '' })
      setEditing(null)
    }
  }

  async function loadManagers(areaId: number) {
    if (!page.token) return
    try {
      const list = await moduleApi.areaManagers(page.token, areaId)
      setManagers((prev) => ({ ...prev, [areaId]: list }))
    } catch (err) {
      page.setError(err instanceof Error ? err.message : 'Không thể tải danh sách quản lý.')
    }
  }

  async function toggleManagers(areaId: number) {
    const next = !openManagers[areaId]
    setOpenManagers((prev) => ({ ...prev, [areaId]: next }))
    if (next) await loadManagers(areaId)
  }

  async function assignManager(areaId: number) {
    if (!page.token) return
    page.setError('')
    page.setNotice('')
    try {
      await moduleApi.assignAreaManager(
        page.token, areaId, (managerEmail[areaId] ?? '').trim())
      setManagerEmail((prev) => ({ ...prev, [areaId]: '' }))
      page.setNotice('Đã giao khu trọ cho quản lý. Quản lý chỉ làm việc trong khu được giao.')
      await loadManagers(areaId)
    } catch (err) {
      page.setError(err instanceof Error ? err.message : 'Không thể giao quản lý.')
    }
  }

  async function removeManager(areaId: number, manager: AreaManager) {
    if (!page.token) return
    const managerId = manager.managerId ?? manager.userId ?? manager.id
    page.setError('')
    page.setNotice('')
    try {
      await moduleApi.removeAreaManager(page.token, areaId, managerId)
      page.setNotice('Đã thu hồi quyền quản lý khu trọ.')
      await loadManagers(areaId)
    } catch (err) {
      page.setError(err instanceof Error ? err.message : 'Không thể thu hồi quyền quản lý.')
    }
  }

  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Khu trọ và dịch vụ</h1>
          <p>Quản lý khu trọ của bạn, nội quy, giờ nhận lịch xem phòng, dịch vụ và đơn giá theo khu.</p>
        </div>
      </div>
      {page.error && <div className="alert error" role="alert">{page.error}</div>}
      {page.notice && <div className="alert success" role="status">{page.notice}</div>}
      <form className="surface work-panel form-panel" onSubmit={submitArea}>
        <h2>{editing ? `Sửa khu trọ: ${editing.name}` : 'Thêm khu trọ'}</h2>
        <div className="pair">
          <div className="field">
            <label htmlFor="area-name">Tên khu trọ</label>
            <input id="area-name" required value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })} />
          </div>
          <div className="field">
            <label htmlFor="area-address">Địa chỉ</label>
            <input id="area-address" required value={form.address}
              onChange={(e) => setForm({ ...form, address: e.target.value })} />
          </div>
        </div>
        <div className="pair">
          <div className="field">
            <label htmlFor="area-hours">Giờ nhận lịch xem phòng</label>
            <input id="area-hours" placeholder="Ví dụ: 17:00 - 20:00 hằng ngày"
              value={form.viewingHours}
              onChange={(e) => setForm({ ...form, viewingHours: e.target.value })} />
          </div>
          <div className="field">
            <label htmlFor="area-rules">Nội quy khu trọ</label>
            <input id="area-rules" value={form.rules}
              onChange={(e) => setForm({ ...form, rules: e.target.value })} />
          </div>
        </div>
        <div className="pair">
          <div className="field">
            <label htmlFor="area-latitude">Vĩ độ (latitude)</label>
            <input id="area-latitude" type="number" step="any" min="-90" max="90"
              placeholder="Ví dụ: 16.0748" value={form.latitude}
              onChange={(e) => setForm({ ...form, latitude: e.target.value })} />
          </div>
          <div className="field">
            <label htmlFor="area-longitude">Kinh độ (longitude)</label>
            <input id="area-longitude" type="number" step="any" min="-180" max="180"
              placeholder="Ví dụ: 108.1499" value={form.longitude}
              onChange={(e) => setForm({ ...form, longitude: e.target.value })} />
          </div>
        </div>
        <p className="tiny muted">
          Tọa độ giúp tính khoảng cách tới trường và hiện bản đồ vị trí phòng.
        </p>
        <div className="form-actions">
          {editing && (
            <button type="button" className="btn secondary"
              onClick={() => { setEditing(null); setForm({ name: '', address: '', rules: '', viewingHours: '', latitude: '', longitude: '' }) }}>
              Hủy sửa
            </button>
          )}
          <button type="submit" className="btn">{editing ? 'Lưu khu trọ' : 'Thêm khu trọ'}</button>
        </div>
      </form>

      {page.loading && <p className="loading-note">Đang tải khu trọ...</p>}
      <div className="stack gutter">
        {page.data?.map((area) => {
          const sf = serviceForm[area.id] ?? {
            name: '', unit: '', billingMethod: 'FIXED', price: '', effectiveFrom: today,
          }
          return (
            <section key={area.id} className="surface work-panel">
              <div className="row between">
                <div>
                  <h2>{area.name}</h2>
                  <p className="tiny muted">
                    {area.address} · {area.roomCount} phòng
                    {area.viewingHours ? ` · Xem phòng: ${area.viewingHours}` : ''}
                    {area.latitude != null && area.longitude != null
                      ? ` · Tọa độ: ${area.latitude}, ${area.longitude}` : ''}
                  </p>
                  {area.rules && <p>{area.rules}</p>}
                </div>
                <span className={area.status === 'ACTIVE' ? 'status' : 'status neutral'}>
                  {area.status === 'ACTIVE' ? 'Đang hoạt động' : 'Ngừng hoạt động'}
                </span>
              </div>
              <div className="row gutter">
                <button type="button" className="btn small secondary"
                  onClick={() => {
                    setEditing(area)
                    setForm({
                      name: area.name, address: area.address,
                      rules: area.rules ?? '', viewingHours: area.viewingHours ?? '',
                      latitude: area.latitude != null ? String(area.latitude) : '',
                      longitude: area.longitude != null ? String(area.longitude) : '',
                    })
                  }}>Sửa khu trọ</button>
                {area.status === 'ACTIVE' ? (
                  <button type="button" className="btn small secondary"
                    onClick={() => void page.setActive(area.id, false)}>Ngừng hoạt động</button>
                ) : (
                  <button type="button" className="btn small secondary"
                    onClick={() => void page.setActive(area.id, true)}>Kích hoạt lại</button>
                )}
                <button type="button" className="btn small danger"
                  onClick={() => {
                    if (window.confirm('Xóa khu trọ này? Khu đã có phòng sẽ không xóa được.')) {
                      void page.remove(area.id)
                    }
                  }}>Xóa</button>
              </div>

              <h3 className="gutter">Quản lý được giao khu này</h3>
              <p className="tiny muted">
                Quản lý chỉ ghi chỉ số, lập hóa đơn, thu tiền, xử lý sự cố và xem
                thống kê trong khu được giao; không sửa giá thuê hay duyệt tin.
              </p>
              <div className="row gutter">
                <button type="button" className="btn small secondary"
                  onClick={() => void toggleManagers(area.id)}>
                  {openManagers[area.id] ? 'Ẩn danh sách quản lý' : 'Xem quản lý của khu'}
                </button>
              </div>
              {openManagers[area.id] && (
                <div className="stack gutter">
                  {(managers[area.id] ?? []).map((manager) => (
                    <div key={manager.id} className="row between">
                      <span>
                        {manager.fullName || manager.managerName || 'Quản lý'}
                        {manager.email ? ` · ${manager.email}` : ''}
                      </span>
                      <span className="row">
                        <span className="status">Đang được giao</span>
                        <button type="button" className="btn small danger"
                          onClick={() => {
                            if (window.confirm('Thu hồi quyền quản lý khu này?')) {
                              void removeManager(area.id, manager)
                            }
                          }}>Thu hồi</button>
                      </span>
                    </div>
                  ))}
                  {(managers[area.id] ?? []).length === 0 && (
                    <p className="muted">Khu này chưa giao cho quản lý nào.</p>
                  )}
                  <form className="row" onSubmit={(e) => {
                    e.preventDefault()
                    void assignManager(area.id)
                  }}>
                    <input aria-label={`Email quản lý cho khu ${area.name}`}
                      type="email" required placeholder="Email tài khoản quản lý"
                      style={{ maxWidth: 300 }}
                      value={managerEmail[area.id] ?? ''}
                      onChange={(e) => setManagerEmail((prev) => ({
                        ...prev, [area.id]: e.target.value }))} />
                    <button type="submit" className="btn small">Giao quản lý</button>
                  </form>
                </div>
              )}

              <h3 className="gutter">Dịch vụ và đơn giá</h3>
              <div className="stack">
                {(page.services[area.id] ?? []).map((service) => {
                  const pf = priceForm[service.id] ?? { price: '', from: today }
                  return (
                    <div key={service.id} className="surface work-panel">
                      <div className="row between">
                        <div>
                          <strong>{service.name}</strong>
                          <p className="tiny muted">
                            {billingLabel(service.billingMethod)} · Đơn vị: {service.unit}
                            {' '}· Giá hiện tại: {money(service.currentPrice)}
                          </p>
                        </div>
                        <span className={service.active ? 'status' : 'status neutral'}>
                          {service.active ? 'Đang dùng' : 'Đã ngừng'}
                        </span>
                      </div>
                      <p className="tiny muted">
                        Lịch sử giá: {service.priceHistory.map((p) =>
                          `${money(p.price)} từ ${p.effectiveFrom}` +
                          (p.effectiveTo ? ` đến ${p.effectiveTo}` : ' đến nay'),
                        ).join(' · ')}
                      </p>
                      <div className="row gutter">
                        <input aria-label={`Giá mới cho ${service.name}`}
                          placeholder="Giá mới" inputMode="numeric" value={pf.price}
                          style={{ maxWidth: 160 }}
                          onChange={(e) => setPriceForm((prev) => ({
                            ...prev, [service.id]: { ...pf, price: e.target.value },
                          }))} />
                        <input aria-label={`Ngày hiệu lực giá ${service.name}`}
                          type="date" value={pf.from} style={{ maxWidth: 180 }}
                          onChange={(e) => setPriceForm((prev) => ({
                            ...prev, [service.id]: { ...pf, from: e.target.value },
                          }))} />
                        <button type="button" className="btn small secondary"
                          onClick={() => void page.changePrice(
                            area.id, service.id, Number(pf.price), pf.from)}>
                          Đổi giá
                        </button>
                        {service.active ? (
                          <button type="button" className="btn small danger"
                            onClick={() => void page.setServiceActive(area.id, service.id, false)}>
                            Ngừng dịch vụ
                          </button>
                        ) : (
                          <button type="button" className="btn small secondary"
                            onClick={() => void page.setServiceActive(area.id, service.id, true)}>
                            Kích hoạt
                          </button>
                        )}
                      </div>
                    </div>
                  )
                })}
                {(page.services[area.id] ?? []).length === 0 && (
                  <p className="muted">Khu này chưa có dịch vụ nào.</p>
                )}
              </div>
              <form
                className="row gutter"
                onSubmit={(e) => {
                  e.preventDefault()
                  void page.createService(area.id, {
                    name: sf.name, unit: sf.unit, billingMethod: sf.billingMethod,
                    price: Number(sf.price), effectiveFrom: sf.effectiveFrom,
                  })
                }}
              >
                <input aria-label="Tên dịch vụ" placeholder="Tên dịch vụ, ví dụ: Nước"
                  required value={sf.name} style={{ maxWidth: 190 }}
                  onChange={(e) => setServiceForm((p) => ({
                    ...p, [area.id]: { ...sf, name: e.target.value } }))} />
                <input aria-label="Đơn vị tính" placeholder="Đơn vị, ví dụ: người/tháng"
                  required value={sf.unit} style={{ maxWidth: 190 }}
                  onChange={(e) => setServiceForm((p) => ({
                    ...p, [area.id]: { ...sf, unit: e.target.value } }))} />
                <select aria-label="Cách tính" value={sf.billingMethod} style={{ maxWidth: 210 }}
                  onChange={(e) => setServiceForm((p) => ({
                    ...p, [area.id]: { ...sf, billingMethod: e.target.value } }))}>
                  <option value="FIXED">Cố định theo phòng</option>
                  <option value="PER_PERSON">Theo người</option>
                  <option value="PER_METER">Theo khối hoặc số đo</option>
                </select>
                <input aria-label="Đơn giá" placeholder="Đơn giá" inputMode="numeric"
                  required value={sf.price} style={{ maxWidth: 140 }}
                  onChange={(e) => setServiceForm((p) => ({
                    ...p, [area.id]: { ...sf, price: e.target.value } }))} />
                <input aria-label="Ngày hiệu lực" type="date" required
                  value={sf.effectiveFrom} style={{ maxWidth: 180 }}
                  onChange={(e) => setServiceForm((p) => ({
                    ...p, [area.id]: { ...sf, effectiveFrom: e.target.value } }))} />
                <button type="submit" className="btn small">Thêm dịch vụ</button>
              </form>
            </section>
          )
        })}
      </div>
    </WorkspaceShell>
  )
}
export default AreasPage
