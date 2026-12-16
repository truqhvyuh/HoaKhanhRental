import { useCallback, useEffect, useState } from 'react'
import { useAuth } from '../account/useAuth'
import {
  billingApi, type DebtSummary, type DepositLedger, type Invoice,
  type InvoiceDispute, type MeterReading, type Payment,
  type Settlement, type TenancySummary,
} from '../../models/api/billing/billingApi'

export function useBillingPage() {
  const { user, token } = useAuth()
  const [tenancies, setTenancies] = useState<TenancySummary[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [readings, setReadings] = useState<MeterReading[]>([])
  const [invoices, setInvoices] = useState<Invoice[]>([])
  const [debt, setDebt] = useState<DebtSummary | null>(null)
  const [disputes, setDisputes] = useState<InvoiceDispute[]>([])
  const [deposit, setDeposit] = useState<DepositLedger | null>(null)
  const [settlement, setSettlement] = useState<Settlement | null>(null)
  const [payments, setPayments] = useState<Record<number, Payment[]>>({})
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const selected = tenancies.find((t) => t.tenancyId === selectedId) ?? null

  const loadDetail = useCallback(async (tenancy: TenancySummary) => {
    if (!token) return
    const [r, inv, d, dis, dep, set] = await Promise.all([
      billingApi.readings(token, tenancy.tenancyId),
      billingApi.invoices(token, tenancy.tenancyId),
      billingApi.debt(token, tenancy.tenancyId),
      billingApi.disputes(token, tenancy.tenancyId),
      billingApi.deposit(token, tenancy.contractId),
      billingApi.settlement(token, tenancy.tenancyId),
    ])
    setReadings(r); setInvoices(inv); setDebt(d); setDisputes(dis)
    setDeposit(dep); setSettlement(set)
    const entries = await Promise.all(inv.map(async (invoice) => [
      invoice.id, await billingApi.payments(token, invoice.id),
    ] as const))
    setPayments(Object.fromEntries(entries))
  }, [token])

  const reload = useCallback(async (keepId?: number) => {
    if (!token) return
    const list = await billingApi.tenancies(token)
    setTenancies(list)
    const next = list.find((t) => t.tenancyId === (keepId ?? selectedId))
      ?? list[0] ?? null
    setSelectedId(next?.tenancyId ?? null)
    if (next) await loadDetail(next)
    else {
      setReadings([]); setInvoices([]); setDebt(null); setDisputes([])
      setDeposit(null); setSettlement(null); setPayments({})
    }
  }, [token, selectedId, loadDetail])

  useEffect(() => {
    let alive = true
    ;(async () => {
      try {
        if (token) await reload()
      } catch (e) {
        if (alive) setError(e instanceof Error ? e.message : 'Không tải được dữ liệu hóa đơn.')
      } finally {
        if (alive) setLoading(false)
      }
    })()
    return () => { alive = false }
    // Chi tai lan dau khi co token.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token])

  async function act(success: string, fn: () => Promise<unknown>) {
    setBusy(true); setError(''); setNotice('')
    try {
      await fn()
      await reload(selectedId ?? undefined)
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
      const tenancy = tenancies.find((t) => t.tenancyId === id)
      if (tenancy) await loadDetail(tenancy)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không tải được lượt thuê.')
    } finally {
      setLoading(false)
    }
  }

  return {
    user, token, tenancies, selected, selectedId, choose,
    readings, invoices, debt, disputes, deposit, settlement, payments,
    loading, busy, error, notice, act, reload,
  }
}
