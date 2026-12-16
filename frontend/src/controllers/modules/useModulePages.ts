import { useCallback, useEffect, useState } from 'react'
import { useAuth } from '../account/useAuth'
import {
  moduleApi,
  type AdminUser, type Amenity, type AreaService, type AuditLog,
  type ListingReport, type Operations, type RentalArea, type Statistics,
  type VerificationItem, type VerificationStatus,
} from '../../models/api/modules/moduleApi'

function useLoader<T>(load: (token: string) => Promise<T>) {
  const { token } = useAuth()
  const [data, setData] = useState<T | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const reload = useCallback(async () => {
    if (!token) { setLoading(false); return }
    setLoading(true)
    try {
      setData(await load(token))
      setError('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể tải dữ liệu.')
    } finally {
      setLoading(false)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token])
  useEffect(() => { void reload() }, [reload])
  async function act(action: (token: string) => Promise<unknown>, success: string) {
    if (!token) return false
    setError(''); setNotice('')
    try {
      await action(token)
      setNotice(success)
      await reload()
      return true
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Thao tác thất bại.')
      return false
    }
  }
  return { token, data, setData, loading, error, notice, reload, act, setError, setNotice }
}

export function useVerificationPage() {
  const base = useLoader<VerificationStatus>((t) => moduleApi.myVerification(t))
  return {
    ...base,
    submit: (body: unknown) =>
      base.act((t) => moduleApi.submitVerification(t, body),
        'Đã gửi hồ sơ xác minh. Quản trị viên sẽ xem xét và phản hồi.'),
  }
}

export function useAdminVerificationsPage() {
  const base = useLoader<VerificationItem[]>((t) => moduleApi.pendingVerifications(t))
  return {
    ...base,
    review: (id: number, approve: boolean, reason: string) =>
      base.act((t) => moduleApi.reviewVerification(t, id, approve, reason),
        approve ? 'Đã duyệt hồ sơ chủ trọ.' : 'Đã từ chối hồ sơ kèm lý do.'),
  }
}

export function useAdminUsersPage() {
  const { token } = useAuth()
  const [keyword, setKeyword] = useState('')
  const base = useLoader<{ users: AdminUser[]; logs: AuditLog[] }>(async (t) => ({
    users: await moduleApi.adminUsers(t, ''),
    logs: await moduleApi.auditLogs(t),
  }))
  async function search() {
    if (!token) return
    try {
      const users = await moduleApi.adminUsers(token, keyword)
      const logs = await moduleApi.auditLogs(token)
      base.setError('')
      base.setData({ users, logs })
    } catch (err) {
      base.setError(err instanceof Error ? err.message : 'Không thể tìm tài khoản.')
    }
  }
  return {
    ...base, keyword, setKeyword, search,
    setActive: (id: number, active: boolean) =>
      base.act((t) => moduleApi.setUserActive(t, id, active),
        active ? 'Đã mở khóa tài khoản.' : 'Đã khóa tài khoản.'),
    resetPassword: (id: number, newPassword: string) =>
      base.act((t) => moduleApi.resetPassword(t, id, newPassword),
        'Đã đặt lại mật khẩu cho tài khoản.'),
  }
}

export function useAreasPage() {
  const base = useLoader<RentalArea[]>((t) => moduleApi.myAreas(t))
  const [services, setServices] = useState<Record<number, AreaService[]>>({})
  const loadServices = useCallback(async (areaId: number) => {
    if (!base.token) return
    try {
      const list = await moduleApi.areaServices(base.token, areaId)
      setServices((prev) => ({ ...prev, [areaId]: list }))
    } catch (err) {
      base.setError(err instanceof Error ? err.message : 'Không thể tải dịch vụ.')
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [base.token])
  useEffect(() => {
    base.data?.forEach((area) => { void loadServices(area.id) })
  }, [base.data, loadServices])
  return {
    ...base, services, loadServices,
    create: (body: unknown) =>
      base.act((t) => moduleApi.createArea(t, body), 'Đã thêm khu trọ.'),
    update: (id: number, body: unknown) =>
      base.act((t) => moduleApi.updateArea(t, id, body), 'Đã cập nhật khu trọ.'),
    setActive: (id: number, active: boolean) =>
      base.act((t) => moduleApi.setAreaActive(t, id, active),
        active ? 'Đã kích hoạt lại khu trọ.' : 'Đã chuyển khu trọ sang ngừng hoạt động.'),
    remove: (id: number) =>
      base.act((t) => moduleApi.deleteArea(t, id), 'Đã xóa khu trọ.'),
    createService: async (areaId: number, body: unknown) => {
      const ok = await base.act(
        (t) => moduleApi.createService(t, areaId, body), 'Đã thêm dịch vụ cho khu trọ.')
      if (ok) await loadServices(areaId)
      return ok
    },
    changePrice: async (areaId: number, serviceId: number, price: number, from: string) => {
      const ok = await base.act(
        (t) => moduleApi.changePrice(t, serviceId, price, from),
        'Đã thêm mức giá mới, giá cũ đã kết thúc hiệu lực.')
      if (ok) await loadServices(areaId)
      return ok
    },
    setServiceActive: async (areaId: number, serviceId: number, active: boolean) => {
      const ok = await base.act(
        (t) => moduleApi.setServiceActive(t, serviceId, active),
        active ? 'Đã kích hoạt dịch vụ.' : 'Đã ngừng dịch vụ.')
      if (ok) await loadServices(areaId)
      return ok
    },
  }
}

export function useAdminAmenitiesPage() {
  const base = useLoader<Amenity[]>((t) => moduleApi.adminAmenities(t))
  return {
    ...base,
    create: (body: unknown) =>
      base.act((t) => moduleApi.createAmenity(t, body), 'Đã thêm tiện nghi vào danh mục.'),
    update: (id: number, body: unknown) =>
      base.act((t) => moduleApi.updateAmenity(t, id, body), 'Đã cập nhật tiện nghi.'),
    setActive: (id: number, active: boolean) =>
      base.act((t) => moduleApi.setAmenityActive(t, id, active),
        active ? 'Đã kích hoạt tiện nghi.' : 'Đã ngừng dùng tiện nghi.'),
    remove: (id: number) =>
      base.act((t) => moduleApi.deleteAmenity(t, id), 'Đã xóa tiện nghi.'),
  }
}

export function useAdminReportsPage() {
  const base = useLoader<ListingReport[]>((t) => moduleApi.pendingReports(t))
  return {
    ...base,
    resolve: (id: number, action: string, note: string) =>
      base.act((t) => moduleApi.resolveReport(t, id, action, note),
        'Đã ghi kết quả xử lý báo cáo.'),
  }
}

export function useStatisticsPage() {
  return useLoader<{ statistics: Statistics; operations: Operations }>(async (t) => ({
    statistics: await moduleApi.statistics(t),
    operations: await moduleApi.operations(t),
  }))
}

export function useRoomAmenities(roomId: number | null) {
  const [amenities, setAmenities] = useState<Amenity[]>([])
  useEffect(() => {
    if (!roomId) return
    moduleApi.roomAmenities(roomId).then(setAmenities).catch(() => setAmenities([]))
  }, [roomId])
  return amenities
}

export function useReportRoom() {
  const { token, user } = useAuth()
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  async function report(roomId: number, reason: string, detail: string) {
    if (!token) { setError('Vui lòng đăng nhập để báo cáo tin đăng.'); return false }
    setError(''); setNotice('')
    try {
      await moduleApi.reportRoom(token, roomId, reason, detail)
      setNotice('Đã ghi nhận báo cáo. Quản trị viên sẽ xem xét tin đăng này.')
      return true
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể gửi báo cáo.')
      return false
    }
  }
  return { user, error, notice, report }
}

export function useAssignAmenities(roomId: number | null) {
  const { token } = useAuth()
  const [catalog, setCatalog] = useState<Amenity[]>([])
  const [selected, setSelected] = useState<number[]>([])
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const reload = useCallback(async () => {
    if (!roomId) return
    try {
      const [all, mine] = await Promise.all([
        moduleApi.amenities(), moduleApi.roomAmenities(roomId),
      ])
      setCatalog(all)
      setSelected(mine.map((a) => a.id))
    } catch {
      setCatalog([])
    }
  }, [roomId])
  useEffect(() => { void reload() }, [reload])
  function toggle(id: number) {
    setSelected((prev) =>
      prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id])
  }
  async function save() {
    if (!token || !roomId) return
    setError(''); setNotice('')
    try {
      await moduleApi.assignAmenities(token, roomId, selected)
      setNotice('Đã lưu tiện nghi của phòng. Nếu tin đang hiển thị, tin sẽ được duyệt lại.')
      await reload()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể lưu tiện nghi.')
    }
  }
  return { catalog, selected, toggle, save, error, notice }
}

export function useMyAreasList() {
  const { token, user } = useAuth()
  const [areas, setAreas] = useState<RentalArea[]>([])
  useEffect(() => {
    if (!token || user?.role !== 'LANDLORD') return
    moduleApi.myAreas(token)
      .then((list) => setAreas(list.filter((a) => a.status === 'ACTIVE')))
      .catch(() => setAreas([]))
  }, [token, user])
  return areas
}
