import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'

import { getRoomById } from '../../models/api/listing/roomApi'
import type { Room } from '../../models/types/listing/room'

type RoomState = {
  roomId: number
  room: Room | null
  error: string
}

export function useRoomDetailController() {
  const { id } = useParams<{ id: string }>()

  const roomId = id ? Number(id) : NaN

  const validRoomId =
    Number.isSafeInteger(roomId) && roomId > 0

  const [roomState, setRoomState] = useState<RoomState | null>(null)

  useEffect(() => {
    if (!validRoomId) {
      return
    }

    const controller = new AbortController()

    getRoomById(roomId, controller.signal)
      .then((data) => {
        if (controller.signal.aborted) return

        setRoomState({
          roomId,
          room: data,
          error: '',
        })
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) return

        setRoomState({
          roomId,
          room: null,
          error:
            err instanceof Error
              ? err.message
              : 'Không thể tải thông tin phòng',
        })
      })

    return () => {
      controller.abort()
    }
  }, [roomId, validRoomId])

  const loading =
    validRoomId &&
    (roomState === null || roomState.roomId !== roomId)

  const error = !validRoomId
    ? 'ID phòng không hợp lệ'
    : roomState?.roomId === roomId
      ? roomState.error
      : ''

  const room =
    validRoomId && roomState?.roomId === roomId
      ? roomState.room
      : null

  const formatPrice = (price: number) =>
    new Intl.NumberFormat('vi-VN', {
      style: 'currency',
      currency: 'VND',
      maximumFractionDigits: 0,
    }).format(price)

  return { loading, error, room, formatPrice }
}
