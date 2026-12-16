import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useEditRoomController } from '../../../controllers/room/useEditRoomController'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import { useMyAreasList } from '../../../controllers/modules/useModulePages'

function EditRoomPage() {
  const { roomId, form, loading, saving, error, updateField, handleSubmit } =
    useEditRoomController()
  const areas = useMyAreasList()
  const [step, setStep] = useState(1)
  function goNext() {
    const formEl = document.getElementById('edit-room-form') as HTMLFormElement | null
    if (formEl && !formEl.reportValidity()) return
    setStep(2)
  }
  if (loading) {
    return (
      <WorkspaceShell>
        <p className="loading-note">Đang tải phòng...</p>
      </WorkspaceShell>
    )
  }
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Chỉnh sửa phòng trọ</h1>
          <p>Sau khi lưu, tin đăng sẽ chuyển về trạng thái chờ duyệt.</p>
        </div>
        <Link to={`/landlord/rooms/${roomId}`} className="btn secondary">
          <Icon name="back" /> Chi tiết phòng
        </Link>
      </div>
      <div className="form-layout">
        <form id="edit-room-form" onSubmit={handleSubmit} className="surface form-panel">
          <div className="step-indicator" aria-label={`Bước ${step} trên 2`}>
            <span className={step === 1 ? 'active' : 'done'}>1 · Thông tin phòng</span>
            <span className="step-line" />
            <span className={step === 2 ? 'active' : ''}>2 · Mô tả</span>
          </div>
          {step === 1 && (<>
          <h2>Thông tin phòng</h2>
          <div className="field">
            <label htmlFor="edit-title">Tên phòng</label>
            <input id="edit-title" required maxLength={200} value={form.title}
              onChange={(e) => updateField('title', e.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="edit-address">Địa chỉ</label>
            <input id="edit-address" required maxLength={255} value={form.address}
              onChange={(e) => updateField('address', e.target.value)} />
          </div>
          <div className="pair">
            <div className="field">
              <label htmlFor="edit-area-name">Khu vực</label>
              <input id="edit-area-name" maxLength={150} value={form.areaName}
                onChange={(e) => updateField('areaName', e.target.value)} />
            </div>
            <div className="field">
              <label htmlFor="edit-occupants">Số người tối đa</label>
              <input id="edit-occupants" required type="number" min="1" step="1"
                value={form.maxOccupants}
                onChange={(e) => updateField('maxOccupants', Number(e.target.value))} />
            </div>
          </div>
          <div className="pair">
            <div className="field">
              <label htmlFor="edit-price">Giá thuê (VNĐ/tháng)</label>
              <input id="edit-price" required type="number" min="1" step="0.01"
                value={form.price}
                onChange={(e) => updateField('price', Number(e.target.value))} />
            </div>
            <div className="field">
              <label htmlFor="edit-area">Diện tích (m²)</label>
              <input id="edit-area" required type="number" min="0.01" step="0.01"
                value={form.areaSqm}
                onChange={(e) => updateField('areaSqm', Number(e.target.value))} />
            </div>
          </div>
          <div className="field">
            <label htmlFor="edit-rental-area">Thuộc khu trọ</label>
            <select id="edit-rental-area" value={form.rentalAreaId ?? ''}
              onChange={(e) => updateField(
                'rentalAreaId', e.target.value ? Number(e.target.value) : null)}>
              <option value="">Chưa gắn khu trọ</option>
              {areas.map((area) => (
                <option key={area.id} value={area.id}>{area.name}</option>
              ))}
            </select>
          </div>
          <div className="form-actions">
            <Link to={`/landlord/rooms/${roomId}`} className="btn secondary">Hủy</Link>
            <button type="button" className="btn" onClick={goNext}>Tiếp tục</button>
          </div>
          </>)}
          {step === 2 && (<>
          <h2>Mô tả phòng</h2>
          <div className="field">
            <label htmlFor="edit-description">Mô tả phòng</label>
            <textarea id="edit-description" rows={8} value={form.description}
              onChange={(e) => updateField('description', e.target.value)} />
          </div>
          {error && <div className="alert error" role="alert">{error}</div>}
          <div className="form-actions">
            <button type="button" className="btn secondary" onClick={() => setStep(1)}>Quay lại</button>
            <button type="submit" className="btn" disabled={saving}>
              {saving ? 'Đang lưu...' : 'Lưu thay đổi'}
            </button>
          </div>
          </>)}
        </form>
        <aside className="tip-panel">
          <Icon name="info" />
          <h3>Lưu ý khi sửa tin</h3>
          <p>Sau khi lưu, tin đăng chuyển về trạng thái chờ duyệt và chỉ hiển thị lại sau khi được duyệt.</p>
          <div className="photo tip-image" />
        </aside>
      </div>
    </WorkspaceShell>
  )
}
export default EditRoomPage
