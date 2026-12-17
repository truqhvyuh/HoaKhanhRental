import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { useAuth } from '../account/useAuth'
import {
  getMyRoomByIdApi,
  updateRoomStatusApi,
  deleteMyRoomApi,
  renewRoomApi,
  type LandlordRoom,
} from '../../models/api/room/landlordRoomApi'

export function useLandlordRoomDetailController() {
  const { id } = useParams<{ id: string }>()
  const { token } = useAuth()
  const navigate = useNavigate()

  const [room, setRoom] = useState<LandlordRoom | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [processing, setProcessing] = useState(false)
  const [actionError, setActionError] = useState('')
  const [actionNotice, setActionNotice] = useState('')

  useEffect(() => {
    const roomId = Number(id)
    let cancelled = false

    async function loadRoom() {
      if (
        !token ||
        !id ||
        !Number.isSafeInteger(roomId) ||
        roomId <= 0
      ) {
        if (!cancelled) {
          setRoom(null)
          setError('Mã phòng không hợp lệ hoặc bạn chưa đăng nhập.')
          setLoading(false)
        }
        return
      }

      if (!cancelled) {
        setLoading(true)
        setError('')
        setRoom(null)
      }

      try {
        const result = await getMyRoomByIdApi(roomId, token)

        if (!cancelled) {
          setRoom(result)
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : 'Không thể tải thông tin phòng.'
          )
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    }

    void loadRoom()

    return () => {
      cancelled = true
    }
  }, [id, token])

  async function changeStatus(
    visibilityStatus: 'VISIBLE' | 'HIDDEN',
    occupancyStatus: 'AVAILABLE' | 'RENTED' | 'MAINTENANCE'
  ) {
    if (!room || !token || processing) return

    setProcessing(true)
    setActionError('')

    try {
      const updated = await updateRoomStatusApi(
        room.id,
        { visibilityStatus, occupancyStatus },
        token
      )

      setRoom(updated)
    } catch (err) {
      setActionError(
        err instanceof Error
          ? err.message
          : 'Không thể cập nhật trạng thái phòng.'
      )
    } finally {
      setProcessing(false)
    }
  }

  async function renew() {
    if (!room || !token || processing) return
    setProcessing(true)
    setActionError('')
    setActionNotice('')
    try {
      setRoom(await renewRoomApi(room.id, token))
      setActionNotice('Đã gia hạn tin đăng.')
    } catch (err) {
      setActionError(err instanceof Error ? err.message : 'Không thể gia hạn tin đăng.')
    } finally {
      setProcessing(false)
    }
  }

  async function handleDelete() {
    if (!room || !token || processing) return

    const confirmed = window.confirm(
      'Bạn chắc chắn muốn xóa phòng này?'
    )

    if (!confirmed) return

    setProcessing(true)
    setActionError('')

    try {
      await deleteMyRoomApi(room.id, token)
      navigate('/landlord', { replace: true })
    } catch (err) {
      setActionError(
        err instanceof Error
          ? err.message
          : 'Không thể xóa phòng.'
      )
    } finally {
      setProcessing(false)
    }
  }

  return {
    token,
    room,
    loading,
    error,
    processing,
    actionError,
    actionNotice,
    changeStatus,
    renew,
    handleDelete,
  }
}
