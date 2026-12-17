import { useCallback, useEffect, useState } from 'react'
import { useAuth } from '../account/useAuth'
import {
  billingApi,
  type Reservation,
} from '../../models/api/billing/billingApi'

export function useReservationsPage() {
  const { user, token } = useAuth()
  const [items, setItems] = useState<Reservation[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)

  const fetchReservations = useCallback(async () => {
    if (!token) return []
    return user?.role === 'LANDLORD'
      ? billingApi.reservationsLandlord(token)
      : billingApi.reservationsMine(token)
  }, [token, user])

  useEffect(() => {
    let active = true
    async function load() {
      try {
        const result = await fetchReservations()
        if (active) {
          setItems(result)
          setError('')
        }
      } catch (e) {
        if (active) {
          setError(e instanceof Error
            ? e.message
            : 'Không thể tải yêu cầu giữ phòng.')
        }
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [fetchReservations])

  const reload = useCallback(async () => {
    try {
      const result = await fetchReservations()
      setItems(result)
      setError('')
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không thể tải yêu cầu giữ phòng.')
    } finally {
      setLoading(false)
    }
  }, [fetchReservations])

  async function act(message: string, action: () => Promise<unknown>) {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await action()
      await reload()
      setNotice(message)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Thao tác thất bại.')
    } finally {
      setBusy(false)
    }
  }

  return {
    user, token, items, loading, error, notice, busy,
    reload, act,
  }
}
