import PrivateRoomPhoto from './PrivateRoomPhoto'
import { useLandlordRoomPhotosController } from '../../../controllers/listing/useLandlordRoomPhotosController'
import Icon from '../Icon'

interface Props {
  roomId: number
  token: string
}

function LandlordRoomPhotos({ roomId, token }: Props) {
  const { photos, loading, processing, error, handleUpload, handleDelete } =
    useLandlordRoomPhotosController(roomId, token)
  return (
    <section className="surface work-panel gutter">
      <h2 className="panel-heading">Ảnh phòng trọ ({photos.length}/5)</h2>
      <p className="tiny">Chọn ảnh JPG hoặc PNG, tối đa 5 MB mỗi ảnh.</p>
      {loading && <p className="loading-note">Đang tải ảnh...</p>}
      {error && <div className="alert error" role="alert">{error}</div>}
      {!loading && (
        <div className="work-photo-grid">
          {photos.map((photo) => (
            <div className="work-photo" key={photo.id}>
              <div className="photo">
                <PrivateRoomPhoto roomId={roomId} photoId={photo.id} token={token} />
              </div>
              <button type="button" disabled={processing} onClick={() => handleDelete(photo.id)}>
                Xóa ảnh
              </button>
            </div>
          ))}
          {photos.length < 5 && (
            <label className="upload-tile">
              <Icon name="upload" />
              <span>{processing ? 'Đang xử lý...' : 'Thêm ảnh phòng'}</span>
              <input type="file" accept="image/jpeg,image/png" multiple
                disabled={processing} onChange={handleUpload} />
            </label>
          )}
        </div>
      )}
    </section>
  )
}
export default LandlordRoomPhotos
