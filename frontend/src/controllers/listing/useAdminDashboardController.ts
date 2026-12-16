import { useEffect, useState } from 'react'
import { useAuth } from '../account/useAuth'
import {
  getPendingRoomsApi,
  approveRoomApi,
  rejectRoomApi,
  type AdminRoom,
} from '../../models/api/listing/adminRoomApi'

export function useAdminDashboardController() {
  const { token } = useAuth()

  const [rooms, setRooms] = useState<AdminRoom[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [processingId, setProcessingId] = useState<number | null>(null)

  useEffect(() => {
    let cancelled = false

    async function loadRooms() {
      if (!token) {
        if (!cancelled) {
          setLoading(false)
          setError('Bạn chưa đăng nhập.')
        }
        return
      }

      try {
        const result = await getPendingRoomsApi(token)

        if (!cancelled) {
          setRooms(result)
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : 'Không thể tải danh sách.'
          )
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    void loadRooms()

    return () => {
      cancelled = true
    }
  }, [token])

  async function handleModeration(
    roomId: number,
    action: 'approve' | 'reject'
  ) {
    if (!token || processingId !== null) return

    const confirmed = window.confirm(
      action === 'approve'
        ? 'Bạn muốn duyệt tin đăng này?'
        : 'Bạn muốn từ chối tin đăng này?'
    )

    if (!confirmed) return

    setProcessingId(roomId)
    setError('')

    try {
      if (action === 'approve') {
        await approveRoomApi(roomId, token)
      } else {
        await rejectRoomApi(roomId, token)
      }

      setRooms((previous) =>
        previous.filter((room) => room.id !== roomId)
      )
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Không thể xử lý tin đăng.'
      )
    } finally {
      setProcessingId(null)
    }
  }

  return { rooms, loading, error, processingId, handleModeration }
}
