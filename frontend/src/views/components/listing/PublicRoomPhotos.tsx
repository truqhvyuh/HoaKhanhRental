import { usePublicRoomPhotosController } from '../../../controllers/listing/usePublicRoomPhotosController'
import Icon from '../Icon'

interface Props {
  roomId: number
  coverOnly?: boolean
}

function PublicRoomPhotos({ roomId, coverOnly = false }: Props) {
  const { photos } = usePublicRoomPhotosController(roomId)

  if (coverOnly) {
    return (
      <div className={'photo room-photo' + (photos.length === 0 ? ' empty' : '')}>
        {photos.length > 0 ? (
          <img src={photos[0].url} alt={`Ảnh phòng ${roomId}`} loading="lazy" />
        ) : (
          <Icon name="home" />
        )}
        <span className="status">Còn phòng</span>
      </div>
    )
  }

  if (photos.length === 0) {
    return (
      <div className="gallery single">
        <div className="photo empty">
          <span>
            <Icon name="home" />
            <br />
            Phòng này chưa có ảnh.
          </span>
        </div>
      </div>
    )
  }

  const side = photos.slice(1, 3)
  return (
    <div className={'gallery' + (side.length === 0 ? ' single' : '')}>
      <div className="photo gallery-main">
        <img src={photos[0].url} alt={`Ảnh phòng ${roomId}`} />
      </div>
      {side.length > 0 && (
        <div className="gallery-side">
          {side.map((photo) => (
            <div className="photo" key={photo.id}>
              <img src={photo.url} alt={`Ảnh phòng ${roomId}`} loading="lazy" />
            </div>
          ))}
          {side.length === 1 && (
            <div className="photo">
              <img src={photos[0].url} alt={`Ảnh phòng ${roomId}`} loading="lazy" />
            </div>
          )}
        </div>
      )}
    </div>
  )
}
export default PublicRoomPhotos
