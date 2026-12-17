import { useCallback, useEffect, useState, type FormEvent } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import { useAuth } from '../../../controllers/account/useAuth'
import {
  moduleApi, type OperatingExpense, type OperatingExpenseSummary,
  type RentalArea,
} from '../../../models/api/modules/moduleApi'

const money = (v: number | null | undefined) =>
  `${Number(v ?? 0).toLocaleString('vi-VN')} đ`
const currentMonth = () => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}
const monthLabel = (value: string) => {
  const [y, m] = value.slice(0, 7).split('-')
  return m ? `Tháng ${Number(m)}/${y}` : value
}

function OperatingExpensesPage() {
  const { user, token } = useAuth()
  const [items, setItems] = useState<OperatingExpense[]>([])
  const [summary, setSummary] = useState<OperatingExpenseSummary | null>(null)
  const [areas, setAreas] = useState<RentalArea[]>([])
  const [form, setForm] = useState({
    areaId: '', category: '', amount: '', expenseMonth: currentMonth(), note: '',
  })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const reload = useCallback(async () => {
    if (!token) return
    const [list, sum] = await Promise.all([
      moduleApi.operatingExpenses(token),
      moduleApi.operatingExpenseSummary(token).catch(() => null),
    ])
    setItems(list)
    setSummary(sum)
  }, [token])

  useEffect(() => {
    if (!token) return
    let cancelled = false
    Promise.all([
      moduleApi.operatingExpenses(token),
      moduleApi.operatingExpenseSummary(token).catch(() => null),
    ])
      .then(([list, sum]) => {
        if (!cancelled) { setItems(list); setSummary(sum) }
      })
      .catch((err: unknown) => {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Không thể tải chi phí vận hành.')
        }
      })
      .finally(() => { if (!cancelled) setLoading(false) })
    if (token && user?.role === 'LANDLORD') {
      moduleApi.myAreas(token)
        .then((list) => { if (!cancelled) setAreas(list) })
        .catch(() => { if (!cancelled) setAreas([]) })
    }
    return () => { cancelled = true }
  }, [token, user])

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!token) return
    setError('')
    setNotice('')
    try {
      await moduleApi.createOperatingExpense(token, {
        areaId: form.areaId ? Number(form.areaId) : null,
        category: form.category.trim(),
        amount: Number(form.amount),
        expenseMonth: form.expenseMonth,
        note: form.note.trim() || null,
      })
      setForm({
        areaId: form.areaId, category: '', amount: '',
        expenseMonth: form.expenseMonth, note: '',
      })
      setNotice('Đã ghi chi phí vận hành.')
      await reload()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể ghi chi phí vận hành.')
    }
  }

  const summaryTotal = summary?.totalAmount ?? summary?.totalExpenses
    ?? summary?.total ?? items.reduce((sum, x) => sum + x.amount, 0)
  const categoryRows: { category: string; amount: number }[] = Array.isArray(summary?.byCategory)
    ? summary.byCategory.map((row) => ({
      category: row.category, amount: row.amount ?? row.totalAmount ?? 0,
    }))
    : summary?.byCategory
      ? Object.entries(summary.byCategory).map(([category, amount]) => ({ category, amount }))
      : []

  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Chi phí vận hành</h1>
          <p>Ghi chi phí theo khu và theo tháng để đối chiếu với khoản thu khi thống kê.</p>
        </div>
      </div>
      {error && <div className="alert error" role="alert">{error}</div>}
      {notice && <div className="alert success" role="status">{notice}</div>}
      <section className="surface work-panel">
        <h2 className="panel-heading">Tổng hợp chi phí</h2>
        <div className="fact-grid">
          <div><span>Tổng chi phí đã ghi</span><span className="stat-value">{money(summaryTotal)}</span></div>
          <div><span>Số khoản chi</span><span className="stat-value">{items.length}</span></div>
        </div>
        {categoryRows.length > 0 && (
          <div className="table-wrap gutter">
            <table className="billing-table">
              <thead><tr><th>Hạng mục</th><th>Số tiền</th></tr></thead>
              <tbody>
                {categoryRows.map((row) => (
                  <tr key={row.category}><td>{row.category}</td><td>{money(row.amount)}</td></tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <form className="surface work-panel form-panel gutter" onSubmit={submit}>
        <h2>Ghi chi phí mới</h2>
        <div className="pair">
          <div className="field">
            <label htmlFor="expense-area">Khu trọ</label>
            {areas.length > 0 ? (
              <select
                id="expense-area"
                value={form.areaId}
                onChange={(e) => setForm({ ...form, areaId: e.target.value })}
              >
                <option value="">Không gắn khu cụ thể</option>
                {areas.map((area) => (
                  <option key={area.id} value={area.id}>{area.name}</option>
                ))}
              </select>
            ) : (
              <input
                id="expense-area"
                type="number"
                min="1"
                placeholder="Mã khu trọ (không bắt buộc)"
                value={form.areaId}
                onChange={(e) => setForm({ ...form, areaId: e.target.value })}
              />
            )}
          </div>
          <div className="field">
            <label htmlFor="expense-category">Hạng mục chi</label>
            <input
              id="expense-category"
              required
              list="expense-categories"
              placeholder="Ví dụ: Bảo trì, Vệ sinh, Internet"
              value={form.category}
              onChange={(e) => setForm({ ...form, category: e.target.value })}
            />
            <datalist id="expense-categories">
              <option value="Điện" />
              <option value="Nước" />
              <option value="Internet" />
              <option value="Vệ sinh" />
              <option value="Bảo trì" />
              <option value="Nhân công" />
              <option value="Khác" />
            </datalist>
          </div>
        </div>
        <div className="pair">
          <div className="field">
            <label htmlFor="expense-amount">Số tiền (đồng)</label>
            <input
              id="expense-amount"
              type="number"
              min="1"
              required
              placeholder="500000"
              value={form.amount}
              onChange={(e) => setForm({ ...form, amount: e.target.value })}
            />
          </div>
          <div className="field">
            <label htmlFor="expense-month">Tháng chi</label>
            <input
              id="expense-month"
              type="month"
              required
              value={form.expenseMonth}
              onChange={(e) => setForm({ ...form, expenseMonth: e.target.value })}
            />
          </div>
        </div>
        <div className="field">
          <label htmlFor="expense-note">Ghi chú</label>
          <input
            id="expense-note"
            placeholder="Nội dung chi cụ thể"
            value={form.note}
            onChange={(e) => setForm({ ...form, note: e.target.value })}
          />
        </div>
        <div className="form-actions">
          <button type="submit" className="btn"><Icon name="plus" /> Ghi chi phí</button>
        </div>
      </form>

      <section className="surface work-panel gutter">
        <h2 className="panel-heading">Danh sách chi phí</h2>
        {loading && <p className="loading-note">Đang tải chi phí vận hành...</p>}
        {!loading && items.length === 0 && (
          <p className="muted">Chưa có khoản chi phí vận hành nào được ghi.</p>
        )}
        {items.length > 0 && (
          <div className="table-wrap">
            <table className="billing-table">
              <thead>
                <tr>
                  <th>Tháng chi</th><th>Hạng mục</th><th>Khu trọ</th>
                  <th>Số tiền</th><th>Ghi chú</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.id}>
                    <td>{monthLabel(item.expenseMonth)}</td>
                    <td>{item.category}</td>
                    <td>{item.areaName || (item.areaId ? `Khu #${item.areaId}` : 'Chung')}</td>
                    <td>{money(item.amount)}</td>
                    <td>{item.note || '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </WorkspaceShell>
  )
}
export default OperatingExpensesPage
