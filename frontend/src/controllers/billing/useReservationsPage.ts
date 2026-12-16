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

  const reload = useCallback(async () => {
    if (!token) return
    setLoading(true)
    try {
      const result = user?.role === 'LANDLORD'
        ? await billingApi.reservationsLandlord(token)
        : await billingApi.reservationsMine(token)
      setItems(result)
      setError('')
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không thể tải yêu cầu giữ phòng.')
    } finally {
      setLoading(false)
    }
  }, [token, user?.role])

  useEffect(() => { void reload() }, [reload])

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
