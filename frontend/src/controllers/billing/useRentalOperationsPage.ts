import { useCallback, useEffect, useState } from 'react'
import { useAuth } from '../account/useAuth'
import {
  billingApi, type MoveOutRequest,
  type RoomChangeRequest, type RoomOption, type TenancyIncident,
  type TenancyResident, type TenancySummary, type TenancyVehicle,
  type TemporaryStay,
} from '../../models/api/billing/billingApi'

export function useRentalOperationsPage() {
  const { user, token } = useAuth()
  const [tenancies, setTenancies] = useState<TenancySummary[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [roomOptions, setRoomOptions] = useState<RoomOption[]>([])
  const [roomChanges, setRoomChanges] = useState<RoomChangeRequest[]>([])
  const [residents, setResidents] = useState<TenancyResident[]>([])
  const [moveOuts, setMoveOuts] = useState<MoveOutRequest[]>([])
  const [vehicles, setVehicles] = useState<TenancyVehicle[]>([])
  const [temporaryStays, setTemporaryStays] = useState<TemporaryStay[]>([])
  const [incidents, setIncidents] = useState<TenancyIncident[]>([])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const selected = tenancies.find((item) => item.tenancyId === selectedId) ?? null

  const load = useCallback(async (keepId?: number) => {
    if (!token) return
    const [list, changes] = await Promise.all([
      billingApi.tenancies(token), billingApi.roomChanges(token),
    ])
    setTenancies(list)
    setRoomChanges(changes)
    const next = list.find((item) =>
      item.tenancyId === (keepId ?? selectedId)) ?? list[0] ?? null
    setSelectedId(next?.tenancyId ?? null)
    if (!next) {
      setRoomOptions([]); setResidents([]); setMoveOuts([])
      setVehicles([]); setTemporaryStays([]); setIncidents([])
      return
    }
    const [options, roster, moveOutList, vehicleList, stays, reports] =
      await Promise.all([
        billingApi.roomChangeOptions(token, next.tenancyId),
        billingApi.residents(token, next.tenancyId),
        billingApi.moveOutRequests(token, next.tenancyId),
        billingApi.vehicles(token, next.tenancyId),
        billingApi.temporaryStays(token, next.tenancyId),
        billingApi.incidents(token, next.tenancyId),
      ])
    setRoomOptions(options); setResidents(roster); setMoveOuts(moveOutList)
    setVehicles(vehicleList); setTemporaryStays(stays); setIncidents(reports)
  }, [token, selectedId])

  useEffect(() => {
    let alive = true
    ;(async () => {
      try {
        await load()
      } catch (e) {
        if (alive) setError(e instanceof Error
          ? e.message : 'Không tải được dữ liệu quản lý lượt thuê.')
      } finally {
        if (alive) setLoading(false)
      }
    })()
    return () => { alive = false }
    // Load once per authenticated session; selection changes are explicit.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token])

  async function act(success: string, operation: () => Promise<unknown>) {
    setBusy(true); setError(''); setNotice('')
    try {
      await operation()
      await load(selectedId ?? undefined)
      setNotice(success)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Thao tác không thành công.')
    } finally {
      setBusy(false)
    }
  }

  async function choose(id: number) {
    setSelectedId(id); setError(''); setNotice(''); setLoading(true)
    try {
      await load(id)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không tải được lượt thuê.')
    } finally {
      setLoading(false)
    }
  }

  return {
    user, token, tenancies, selected, selectedId, choose, roomOptions,
    roomChanges, residents, moveOuts, vehicles, temporaryStays, incidents,
    loading, busy, error, notice, act,
  }
}
