import { useEffect, useState } from 'react'
import { getMyRoomPhotoFile } from '../../models/api/listing/roomPhotoApi'

export function usePrivateRoomPhotoController(
  roomId: number,
  photoId: number,
  token: string
) {
  const [src, setSrc] = useState<string | null>(null)
  const [error, setError] = useState(false)

  useEffect(() => {
    const controller = new AbortController()
    let objectUrl: string | null = null

    async function loadPhoto() {
      try {
        const blob = await getMyRoomPhotoFile(
          roomId,
          photoId,
          token,
          controller.signal
        )

        if (controller.signal.aborted) return

        objectUrl = URL.createObjectURL(blob)
        setSrc(objectUrl)
      } catch {
        if (!controller.signal.aborted) {
          setError(true)
        }
      }
    }

    void loadPhoto()

    return () => {
      controller.abort()

      if (objectUrl) {
        URL.revokeObjectURL(objectUrl)
      }
    }
  }, [roomId, photoId, token])

  return { src, error }
}
