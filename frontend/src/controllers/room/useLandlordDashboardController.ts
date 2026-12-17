import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../account/useAuth'
import {
  getMyRoomsApi,
  renewRoomApi,
  type LandlordRoom,
} from '../../models/api/room/landlordRoomApi'

export function useLandlordDashboardController() {
  const { user, token, logout } = useAuth()
  const navigate = useNavigate()

  const [rooms, setRooms] = useState<LandlordRoom[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [renewingId, setRenewingId] = useState<number | null>(null)

  useEffect(() => {
    let cancelled = false

    async function loadRooms() {
      if (!token) {
        if (!cancelled) {
          setLoading(false)
        }
        return
      }

      if (!cancelled) {
        setLoading(true)
        setError('')
      }

      try {
        const result = await getMyRoomsApi(token)

        if (!cancelled) {
          setRooms(result)
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : 'Không thể tải danh sách phòng.'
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

  async function renew(roomId: number) {
    if (!token || renewingId !== null) return
    setRenewingId(roomId)
    setError('')
    setNotice('')
    try {
      const updated = await renewRoomApi(roomId, token)
      setRooms((prev) => prev.map((room) => (room.id === roomId ? updated : room)))
      setNotice('Đã gia hạn tin đăng.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể gia hạn tin đăng.')
    } finally {
      setRenewingId(null)
    }
  }

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return { user, rooms, loading, error, notice, renewingId, renew, handleLogout }
}
