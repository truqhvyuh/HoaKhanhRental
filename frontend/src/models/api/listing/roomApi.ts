
import type { Room, RoomFilters, RoomPage } from '../../types/listing/room'

export async function getRooms(
  filters: RoomFilters,
  page: number,
  size: number = 6,
  signal?: AbortSignal
): Promise<RoomPage> {
  const params = new URLSearchParams()

  params.set('page', String(page))
  params.set('size', String(size))
  params.set('sort', filters.sort)

  if (filters.keyword.trim()) {
    params.set('keyword', filters.keyword.trim())
  }

  if (filters.area.trim()) {
    params.set('area', filters.area.trim())
  }

  if (filters.minPrice !== '') {
    params.set('minPrice', filters.minPrice)
  }

  if (filters.maxPrice !== '') {
    params.set('maxPrice', filters.maxPrice)
  }

  if (filters.minArea !== '') {
    params.set('minArea', filters.minArea)
  }

  if (filters.maxArea !== '') {
    params.set('maxArea', filters.maxArea)
  }

  if (filters.maxDistanceKm !== '') {
    params.set('maxDistanceKm', filters.maxDistanceKm)
  }

  const response = await fetch(
    `/api/v1/rooms?${params.toString()}`,
    { signal }
  )

  if (!response.ok) {
    throw new Error(
      `Không thể tải phòng trọ (HTTP ${response.status})`
    )
  }

  return (await response.json()) as RoomPage
}


export async function getRoomById(
  id: number,
  signal?: AbortSignal
): Promise<Room> {
  const response = await fetch(
    `/api/v1/rooms/${id}`,
    { signal }
  )

  if (response.status === 404) {
    throw new Error('Không tìm thấy phòng trọ')
  }

  if (!response.ok) {
    throw new Error(
      `Không thể tải chi tiết phòng (HTTP ${response.status})`
    )
  }

  return (await response.json()) as Room
}

export interface RoomReview {
  id: number
  reviewerName?: string | null
  fullName?: string | null
  studentName?: string | null
  rating: number
  comment: string | null
  createdAt?: string | null
}
export interface RoomReviews {
  averageRating: number | null
  reviewCount: number
  reviews: RoomReview[]
}
export interface RoomEstimate {
  roomId: number
  monthlyRent: number
  deposit: number
  estimatedElectric: number
  estimatedWater: number
  serviceFees: number | { name?: string; amount: number }[]
  firstMonthTotal: number
  note: string | null
}

export async function getRoomReviews(id: number): Promise<RoomReviews> {
  const response = await fetch(`/api/v1/rooms/${id}/reviews`)
  if (!response.ok) throw new Error(`Không thể tải đánh giá (HTTP ${response.status})`)
  const data = (await response.json()) as RoomReview[] | {
    averageRating?: number | null; reviewCount?: number
    reviews?: RoomReview[]; items?: RoomReview[]; content?: RoomReview[]
  }
  if (Array.isArray(data)) {
    const avg = data.length
      ? data.reduce((sum, r) => sum + r.rating, 0) / data.length : null
    return { averageRating: avg, reviewCount: data.length, reviews: data }
  }
  const reviews = data.reviews ?? data.items ?? data.content ?? []
  return {
    averageRating: data.averageRating ?? null,
    reviewCount: data.reviewCount ?? reviews.length,
    reviews,
  }
}

export async function getRoomEstimate(id: number): Promise<RoomEstimate> {
  const response = await fetch(`/api/v1/rooms/${id}/estimate`)
  if (!response.ok) throw new Error(`Không thể tải ước tính chi phí (HTTP ${response.status})`)
  return (await response.json()) as RoomEstimate
}
