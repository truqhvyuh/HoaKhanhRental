import { useState } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import { useAdminAmenitiesPage } from '../../../controllers/modules/useModulePages'
import type { Amenity } from '../../../models/api/modules/moduleApi'

function AdminAmenitiesPage() {
  const page = useAdminAmenitiesPage()
  const [form, setForm] = useState({ name: '', description: '' })
  const [editing, setEditing] = useState<Amenity | null>(null)
  async function submit(e: React.FormEvent) {
    e.preventDefault()
    const ok = editing
      ? await page.update(editing.id, form)
      : await page.create(form)
    if (ok) { setForm({ name: '', description: '' }); setEditing(null) }
  }
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Danh mục tiện nghi</h1>
          <p>Quản trị viên tạo danh mục, chủ trọ gán tiện nghi có sẵn vào phòng. Tiện nghi đã dùng chỉ ngừng dùng, không xóa.</p>
        </div>
      </div>
      {page.error && <div className="alert error" role="alert">{page.error}</div>}
      {page.notice && <div className="alert success" role="status">{page.notice}</div>}
      <form className="surface work-panel form-panel" onSubmit={submit}>
        <h2>{editing ? `Sửa tiện nghi: ${editing.name}` : 'Thêm tiện nghi'}</h2>
        <div className="pair">
          <div className="field">
            <label htmlFor="amenity-name">Tên tiện nghi</label>
            <input id="amenity-name" required value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })} />
          </div>
          <div className="field">
            <label htmlFor="amenity-desc">Mô tả</label>
            <input id="amenity-desc" value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </div>
        </div>
        <div className="form-actions">
          {editing && (
            <button type="button" className="btn secondary"
              onClick={() => { setEditing(null); setForm({ name: '', description: '' }) }}>
              Hủy sửa
            </button>
          )}
          <button type="submit" className="btn">{editing ? 'Lưu tiện nghi' : 'Thêm tiện nghi'}</button>
        </div>
      </form>
      {page.loading && <p className="loading-note">Đang tải danh mục...</p>}
      <section className="surface work-panel gutter">
        <div className="stack">
          {page.data?.map((amenity) => (
            <div key={amenity.id} className="row between">
              <div>
                <strong>{amenity.name}</strong>
                <p className="tiny muted">
                  {amenity.description ?? ''}
                  {amenity.inUse ? ' · Đã gán cho phòng' : ' · Chưa dùng'}
                </p>
              </div>
              <div className="row">
                <span className={amenity.active ? 'status' : 'status neutral'}>
                  {amenity.active ? 'Đang dùng' : 'Đã ngừng'}
                </span>
                <button type="button" className="btn small secondary"
                  onClick={() => {
                    setEditing(amenity)
                    setForm({ name: amenity.name, description: amenity.description ?? '' })
                  }}>Sửa</button>
                {amenity.active ? (
                  <button type="button" className="btn small secondary"
                    onClick={() => void page.setActive(amenity.id, false)}>Ngừng dùng</button>
                ) : (
                  <button type="button" className="btn small secondary"
                    onClick={() => void page.setActive(amenity.id, true)}>Kích hoạt</button>
                )}
                <button type="button" className="btn small danger"
                  onClick={() => {
                    if (window.confirm('Xóa tiện nghi này?')) void page.remove(amenity.id)
                  }}>Xóa</button>
              </div>
            </div>
          ))}
        </div>
      </section>
    </WorkspaceShell>
  )
}
export default AdminAmenitiesPage
