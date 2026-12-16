import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useCreateRoomController } from '../../../controllers/room/useCreateRoomController'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import { useMyAreasList } from '../../../controllers/modules/useModulePages'

function CreateRoomPage() {
  const { user, form, photos, setPhotos, error, success, submitting, updateField, handleSubmit } =
    useCreateRoomController()
  const areas = useMyAreasList()
  const [step, setStep] = useState(1)

  function goNext() {
    const formEl = document.getElementById('create-room-form') as HTMLFormElement | null
    if (formEl && !formEl.reportValidity()) return
    setStep(2)
  }
  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Đăng tin phòng trọ</h1>
          <p>Chủ trọ: {user?.fullName}. Tin đăng sẽ được kiểm duyệt trước khi hiển thị.</p>
        </div>
        <Link to="/landlord" className="btn secondary"><Icon name="back" /> Quản lý phòng</Link>
      </div>
      <div className="form-layout">
        <form id="create-room-form" onSubmit={handleSubmit} className="surface form-panel">
          <div className="step-indicator" aria-label={`Bước ${step} trên 2`}>
            <span className={step === 1 ? 'active' : 'done'}>1 · Thông tin phòng</span>
            <span className="step-line" />
            <span className={step === 2 ? 'active' : ''}>2 · Mô tả và ảnh</span>
          </div>
          {step === 1 && (<>
          <h2>Thông tin phòng</h2>
          <div className="field">
            <label htmlFor="room-title">Tên phòng</label>
            <input id="room-title" value={form.title}
              onChange={(e) => updateField('title', e.target.value)}
              placeholder="Phòng trọ gần Đại học Bách khoa" required />
          </div>
          <div className="field">
            <label htmlFor="room-address">Địa chỉ</label>
            <input id="room-address" value={form.address}
              onChange={(e) => updateField('address', e.target.value)}
              placeholder="Đường Tôn Đức Thắng, Đà Nẵng" required />
          </div>
          <div className="pair">
            <div className="field">
              <label htmlFor="room-area-name">Khu vực</label>
              <input id="room-area-name" value={form.areaName}
                onChange={(e) => updateField('areaName', e.target.value)}
                placeholder="Hòa Khánh" required />
            </div>
            <div className="field">
              <label htmlFor="room-occupants">Số người tối đa</label>
              <input id="room-occupants" type="number" min="1" step="1" value={form.maxOccupants}
                onChange={(e) => updateField('maxOccupants', e.target.value)} required />
            </div>
          </div>
          <div className="pair">
            <div className="field">
              <label htmlFor="room-price">Giá thuê (VNĐ/tháng)</label>
              <input id="room-price" type="number" min="1" step="1" value={form.price}
                onChange={(e) => updateField('price', e.target.value)}
                placeholder="2000000" required />
            </div>
            <div className="field">
              <label htmlFor="room-area">Diện tích (m²)</label>
              <input id="room-area" type="number" min="0.1" step="0.1" value={form.areaSqm}
                onChange={(e) => updateField('areaSqm', e.target.value)}
                placeholder="20" required />
            </div>
          </div>
          <div className="field">
            <label htmlFor="room-rental-area">Thuộc khu trọ</label>
            <select id="room-rental-area" value={form.rentalAreaId}
              onChange={(e) => updateField('rentalAreaId', e.target.value)}>
              <option value="">Chưa gắn khu trọ</option>
              {areas.map((area) => (
                <option key={area.id} value={area.id}>{area.name}</option>
              ))}
            </select>
          </div>
          <div className="form-actions">
            <Link to="/landlord" className="btn secondary">Hủy</Link>
            <button type="button" className="btn" onClick={goNext}>Tiếp tục</button>
          </div>
          </>)}
          {step === 2 && (<>
          <h2>Mô tả và ảnh phòng</h2>
          <div className="field">
            <label htmlFor="room-description">Mô tả phòng</label>
            <textarea id="room-description" rows={5} value={form.description}
              onChange={(e) => updateField('description', e.target.value)}
              placeholder="Mô tả tiện ích, nội thất, giờ giấc..." />
          </div>
          <div className="field">
            <label htmlFor="room-photos">Ảnh phòng</label>
            <label className="photo-upload-box" htmlFor="room-photos">
              <Icon name="plus" />
              <span>Chọn ảnh phòng</span>
              <small>Tối đa 5 ảnh JPG hoặc PNG, mỗi ảnh không quá 5 MB. Ảnh đầu tiên là ảnh bìa.</small>
            </label>
            <input id="room-photos" type="file" accept="image/jpeg,image/png" multiple hidden
              onChange={(e) => {
                const picked = Array.from(e.target.files ?? [])
                setPhotos((prev) => [...prev, ...picked].slice(0, 5))
                e.target.value = ''
              }} />
            {photos.length > 0 && (
              <div className="photo-preview-grid">
                {photos.map((file, index) => (
                  <figure key={index}>
                    <img src={URL.createObjectURL(file)} alt={file.name} />
                    <button type="button" aria-label={`Xóa ảnh ${index + 1}`}
                      onClick={() => setPhotos(photos.filter((_, i) => i !== index))}>×</button>
                    {index === 0 && <figcaption>Ảnh bìa</figcaption>}
                  </figure>
                ))}
              </div>
            )}
          </div>
          {error && <div className="alert error" role="alert">{error}</div>}
          {success && <div className="alert success" role="status">{success}</div>}
          <div className="form-actions">
            <button type="button" className="btn secondary" onClick={() => setStep(1)}>Quay lại</button>
            <button type="submit" className="btn" disabled={submitting}>
              {submitting ? 'Đang đăng tin...' : 'Đăng tin phòng trọ'}
            </button>
          </div>
          </>)}
        </form>
        <aside className="tip-panel">
          <Icon name="info" />
          <h3>Tin rõ ràng dễ được duyệt</h3>
          <p>Ghi đúng địa chỉ, giá thuê và diện tích. Sau khi đăng, quản trị viên sẽ kiểm duyệt trước khi tin hiển thị cho sinh viên. Thêm ảnh phòng thật để tin dễ được duyệt và sinh viên dễ quyết định.</p>
          <div className="photo tip-image" />
        </aside>
      </div>
    </WorkspaceShell>
  )
}
export default CreateRoomPage
