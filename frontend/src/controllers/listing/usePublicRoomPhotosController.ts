import { useEffect, useState } from 'react'
import {
  getPublicRoomPhotos,
  type RoomPhoto,
} from '../../models/api/listing/roomPhotoApi'

export function usePublicRoomPhotosController(roomId: number) {
  const [photos, setPhotos] = useState<RoomPhoto[]>([])

  useEffect(() => {
    let cancelled = false

    getPublicRoomPhotos(roomId)
      .then((data) => {
        if (!cancelled) setPhotos(data)
      })
      .catch(() => {
        if (!cancelled) setPhotos([])
      })

    return () => {
      cancelled = true
    }
  }, [roomId])

  return { photos }
}
