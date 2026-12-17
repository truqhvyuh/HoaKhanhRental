import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { getRooms } from '../../models/api/listing/roomApi'
import type { RoomFilters, RoomPage } from '../../models/types/listing/room'

const initialFilters: RoomFilters = {
  keyword: '',
  area: '',
  minPrice: '',
  maxPrice: '',
  minArea: '',
  maxArea: '',
  maxDistanceKm: '',
  sort: 'newest',
}

export function useHomeController() {
  const [draft, setDraft] = useState<RoomFilters>(initialFilters)
  const [filters, setFilters] = useState<RoomFilters>(initialFilters)
  const [page, setPage] = useState(0)

  const [result, setResult] = useState<RoomPage | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()

    getRooms(filters, page, 6, controller.signal)
      .then((data) => {
        setResult(data)
        setError('')
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) return

        setError(
          err instanceof Error
            ? err.message
            : 'Có lỗi khi tải danh sách phòng'
        )
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false)
        }
      })

    return () => controller.abort()
  }, [filters, page])

  function updateDraft(
    key: keyof RoomFilters,
    value: string
  ) {
    setDraft((prev) => ({ ...prev, [key]: value }))
  }

  function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const minPrice = draft.minPrice
      ? Number(draft.minPrice)
      : null

    const maxPrice = draft.maxPrice
      ? Number(draft.maxPrice)
      : null

    const minArea = draft.minArea
      ? Number(draft.minArea)
      : null

    const maxArea = draft.maxArea
      ? Number(draft.maxArea)
      : null

    const maxDistanceKm = draft.maxDistanceKm
      ? Number(draft.maxDistanceKm)
      : null

    const values = [minPrice, maxPrice, minArea, maxArea, maxDistanceKm]

    if (
      values.some(
        (value) =>
          value !== null &&
          (!Number.isFinite(value) || value < 0)
      )
    ) {
      window.alert('Giá, diện tích và khoảng cách phải là số không âm.')
      return
    }

    if (
      minPrice !== null &&
      maxPrice !== null &&
      minPrice > maxPrice
    ) {
      window.alert('Giá tối thiểu không được lớn hơn giá tối đa.')
      return
    }

    if (
      minArea !== null &&
      maxArea !== null &&
      minArea > maxArea
    ) {
      window.alert(
        'Diện tích tối thiểu không được lớn hơn diện tích tối đa.'
      )
      return
    }

    // Keep the previous list on screen while loading so the page
    // height does not collapse and jump when filtering.
    setLoading(true)
    setPage(0)
    setFilters({ ...draft })
  }

  function handleReset() {
    setDraft({ ...initialFilters })
    setFilters({ ...initialFilters })
    setPage(0)
    setLoading(true)
  }

  function changePage(nextPage: number) {
    setPage(nextPage)
    setLoading(true)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  function changeSort(value: string) {
    setDraft((prev) => ({ ...prev, sort: value }))
    setFilters((prev) => ({ ...prev, sort: value }))
    setPage(0)
    setLoading(true)
  }

  const formatPrice = (price: number) =>
    new Intl.NumberFormat('vi-VN', {
      style: 'currency',
      currency: 'VND',
      maximumFractionDigits: 0,
    }).format(price)

  return {
    draft,
    filters,
    page,
    result,
    loading,
    error,
    updateDraft,
    handleSearch,
    handleReset,
    changePage,
    changeSort,
    formatPrice,
  }
}
