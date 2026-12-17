import { useCallback, useEffect, useState } from 'react'
import { useAuth } from '../account/useAuth'
import {
  engagementApi,
  type AppNotification, type ContactRequest, type FavoriteRoom,
} from '../../models/api/listing/engagementApi'

// Trang thai yeu thich dung chung cho the phong va trang chi tiet.
export function useFavoriteState() {
  const { user, token } = useAuth()
  const [ids, setIds] = useState<number[]>([])
  const [error, setError] = useState('')

  useEffect(() => {
    if (!token) { setIds([]); return }
    let cancelled = false
    engagementApi.favoriteRoomIds(token)
      .then((list) => { if (!cancelled) setIds(list) })
      .catch(() => { if (!cancelled) setIds([]) })
    return () => { cancelled = true }
  }, [token])

  const toggle = useCallback(async (roomId: number) => {
    if (!token) return false
    setError('')
    const saved = ids.includes(roomId)
    try {
      if (saved) {
        await engagementApi.removeFavorite(token, roomId)
        setIds((prev) => prev.filter((id) => id !== roomId))
      } else {
        await engagementApi.addFavorite(token, roomId)
        setIds((prev) => [roomId, ...prev])
      }
      return true
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Thao tác thất bại.')
      return false
    }
  }, [token, ids])

  return { user, ids, error, toggle }
}

function useList<T>(load: (token: string) => Promise<T[]>) {
  const { token } = useAuth()
  const [items, setItems] = useState<T[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const reload = useCallback(async () => {
    if (!token) { setLoading(false); return }
    setLoading(true)
    try {
      setItems(await load(token))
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
  return { token, items, loading, error, notice, reload, act }
}

export function useFavoritesPage() {
  const base = useList<FavoriteRoom>((t) => engagementApi.favorites(t))
  return {
    ...base,
    remove: (roomId: number) => base.act(
      (t) => engagementApi.removeFavorite(t, roomId),
      'Đã bỏ phòng khỏi danh sách đã lưu.'),
  }
}

export function useContactForm() {
  const { user, token } = useAuth()
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [sending, setSending] = useState(false)
  async function send(roomId: number, message: string, preferredTime: string) {
    if (!token) return false
    setError(''); setNotice(''); setSending(true)
    try {
      await engagementApi.createContactRequest(
        token, roomId, message,
        preferredTime ? new Date(preferredTime).toISOString() : null)
      setNotice('Đã gửi yêu cầu liên hệ. Chủ trọ sẽ phản hồi trong mục Yêu cầu liên hệ.')
      return true
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gửi yêu cầu thất bại.')
      return false
    } finally {
      setSending(false)
    }
  }
  return { user, error, notice, sending, send }
}

export function useMyContactRequestsPage() {
  const base = useList<ContactRequest>((t) => engagementApi.myContactRequests(t))
  return {
    ...base,
    reschedule: (id: number, preferredTime: string) => base.act(
      (t) => engagementApi.rescheduleContactRequest(
        t, id, new Date(preferredTime).toISOString()),
      'Đã đề xuất thời gian xem phòng mới.',
    ),
    cancel: (id: number) => base.act(
      (t) => engagementApi.cancelContactRequest(t, id),
      'Đã hủy yêu cầu xem phòng.',
    ),
    accept: (id: number) => base.act(
      (t) => engagementApi.acceptContactRequest(t, id),
      'Đã xác nhận lịch xem phòng.',
    ),
  }
}

export function useLandlordContactRequestsPage() {
  const base = useList<ContactRequest>(
    (t) => engagementApi.landlordContactRequests(t))
  return {
    ...base,
    handle: (id: number, status: string, preferredTime: string | null = null) =>
      base.act(
        (t) => engagementApi.handleContactRequest(
          t, id, status,
          preferredTime ? new Date(preferredTime).toISOString() : null),
        status === 'ACCEPTED'
          ? 'Đã xác nhận lịch xem phòng.'
          : status === 'RESCHEDULED'
            ? 'Đã đề xuất thời gian xem phòng mới.'
            : status === 'CANCELLED'
              ? 'Đã hủy lịch xem phòng.'
              : status === 'CONTACTED'
                ? 'Đã đánh dấu đã liên hệ với người thuê.'
                : 'Đã đánh dấu yêu cầu đã xử lý xong.',
      ),
  }
}

export function useUnreadNotificationCount() {
  const { token } = useAuth()
  const [count, setCount] = useState(0)
  useEffect(() => {
    if (!token) { setCount(0); return }
    let cancelled = false
    const load = () => {
      engagementApi.unreadCount(token)
        .then((r) => { if (!cancelled) setCount(r.unreadCount) })
        .catch(() => { if (!cancelled) setCount(0) })
    }
    load()
    const timer = window.setInterval(load, 30000)
    return () => { cancelled = true; window.clearInterval(timer) }
  }, [token])
  return count
}

export function useNotificationsPage() {
  const { token } = useAuth()
  const [items, setItems] = useState<AppNotification[]>([])
  const [unreadCount, setUnreadCount] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const reload = useCallback(async () => {
    if (!token) { setLoading(false); return }
    setLoading(true)
    try {
      const inbox = await engagementApi.notifications(token)
      setItems(inbox.items)
      setUnreadCount(inbox.unreadCount)
      setError('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể tải thông báo.')
    } finally {
      setLoading(false)
    }
  }, [token])
  useEffect(() => { void reload() }, [reload])
  async function markRead(id: number) {
    if (!token) return
    try {
      await engagementApi.markNotificationRead(token, id)
      setItems((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)))
      setUnreadCount((prev) => Math.max(0, prev - 1))
    } catch { /* giu nguyen trang thai hien thi */ }
  }
  async function markAllRead() {
    if (!token) return
    try {
      const result = await engagementApi.markAllNotificationsRead(token)
      setItems((prev) => prev.map((n) => ({ ...n, read: true })))
      setUnreadCount(result.unreadCount)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Thao tác thất bại.')
    }
  }
  return { items, unreadCount, loading, error, markRead, markAllRead }
}

export function formatPrice(price: number) {
  return `${new Intl.NumberFormat('vi-VN').format(price)} đ`
}

export function formatDateTime(value: string | null) {
  if (!value) return 'Chưa hẹn thời gian'
  return new Intl.DateTimeFormat('vi-VN', {
    dateStyle: 'medium', timeStyle: 'short',
  }).format(new Date(value))
}

export function contactStatusLabel(status: string) {
  if (status === 'CONTACTED') return 'Đã liên hệ'
  if (status === 'ACCEPTED') return 'Lịch xem đã được xác nhận'
  if (status === 'RESCHEDULED') return 'Đề xuất đổi lịch xem'
  if (status === 'CANCELLED') return 'Đã hủy'
  if (status === 'RESOLVED') return 'Đã xử lý'
  return 'Đang chờ phản hồi'
}

export function roomStatusLabel(item: FavoriteRoom) {
  if (item.moderationStatus === 'PENDING') return 'Chờ duyệt'
  if (item.moderationStatus === 'REJECTED') return 'Tin bị từ chối'
  if (item.moderationStatus === 'DRAFT') return 'Tin nháp'
  if (item.visibilityStatus === 'HIDDEN') return 'Tin đang ẩn'
  if (item.occupancyStatus === 'RENTED') return 'Đã có người thuê'
  if (item.occupancyStatus === 'MAINTENANCE') return 'Đang bảo trì'
  return 'Còn phòng'
}
