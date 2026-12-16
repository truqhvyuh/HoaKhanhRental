
import { usePrivateRoomPhotoController } from '../../../controllers/listing/usePrivateRoomPhotoController'

interface Props {
  roomId: number
  photoId: number
  token: string
}

function PrivateRoomPhoto({ roomId, photoId, token }: Props) {
  const { src, error } = usePrivateRoomPhotoController(
    roomId,
    photoId,
    token
  )

  if (error) {
    return <p>Không tải được ảnh.</p>
  }

  if (!src) {
    return <p>Đang tải ảnh...</p>
  }

  return (
    <img
      src={src}
      alt={`Ảnh phòng ${photoId}`}
      loading="lazy"
    />
  )
}

export default PrivateRoomPhoto
