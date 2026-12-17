// API yeu thich phong, lien he chu tro, thong bao trong ung dung.

export interface FavoriteRoom {
  roomId: number; title: string; address: string; areaName: string | null
  price: number; areaSqm: number; maxOccupants: number
  moderationStatus: string; occupancyStatus: string; visibilityStatus: string
  photoUrl: string | null; savedAt: string
  distanceKm?: number | null; listingExpiresAt?: string | null
  averageRating?: number | null; reviewCount?: number | null
  latitude?: number | null; longitude?: number | null
}
export interface Conversation {
  id: number; roomId?: number | null; roomTitle?: string | null
  otherUserName?: string | null; participantName?: string | null
  landlordName?: string | null; studentName?: string | null
  lastMessage?: string | null; lastMessageAt?: string | null
  updatedAt?: string | null; unreadCount?: number | null; unread?: boolean | null
}
export interface ChatMessage {
  id: number; conversationId?: number; senderId?: number | null
  senderName?: string | null; body?: string | null; content?: string | null
  read?: boolean | null; mine?: boolean | null; createdAt?: string | null
}
export interface EligibleReview {
  tenancyId: number; roomId?: number | null; roomTitle?: string | null
  roomAddress?: string | null; landlordName?: string | null
  moveOutDate?: string | null; endDate?: string | null
  tenancyStatus?: string | null
}
export interface ContactRequest {
  id: number; roomId: number; roomTitle: string
  senderId: number; senderName: string; senderEmail: string
  landlordId: number; landlordName: string
  message: string; preferredTime: string | null
  status: string; handledAt: string | null; createdAt: string
}
export interface AppNotification {
  id: number; type: string; title: string; body: string | null
  link: string | null; read: boolean; createdAt: string
}
export interface NotificationInbox {
  items: AppNotification[]; unreadCount: number
}

async function request<T>(
  path: string,
  token?: string | null,
  method: 'GET' | 'POST' | 'PATCH' | 'DELETE' = 'GET',
  body?: unknown,
): Promise<T> {
  const response = await fetch(path, {
    method,
    headers: {
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })
  if (!response.ok) {
    let message = `Lỗi HTTP ${response.status}`
    try {
      const data = (await response.json()) as { message?: string }
      if (data.message) message = data.message
    } catch { /* giu thong bao mac dinh */ }
    if (response.status === 401) message = 'Vui lòng đăng nhập để thực hiện thao tác này.'
    if (response.status === 403) message = 'Tài khoản không có quyền thực hiện thao tác này.'
    throw new Error(message)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

export const engagementApi = {
  favorites: (token: string) => request<FavoriteRoom[]>('/api/v1/favorites', token),
  favoriteRoomIds: (token: string) =>
    request<number[]>('/api/v1/favorites/room-ids', token),
  addFavorite: (token: string, roomId: number) =>
    request<{ roomId: number; favorite: boolean }>(
      `/api/v1/favorites/${roomId}`, token, 'POST'),
  removeFavorite: (token: string, roomId: number) =>
    request<{ roomId: number; favorite: boolean }>(
      `/api/v1/favorites/${roomId}`, token, 'DELETE'),

  createContactRequest: (
    token: string, roomId: number, message: string, preferredTime: string | null,
  ) => request<ContactRequest>(
    `/api/v1/rooms/${roomId}/contact-requests`, token, 'POST',
    { message, preferredTime }),
  myContactRequests: (token: string) =>
    request<ContactRequest[]>('/api/v1/contact-requests/mine', token),
  landlordContactRequests: (token: string) =>
    request<ContactRequest[]>('/api/v1/landlord/contact-requests', token),
  handleContactRequest: (
    token: string, id: number, status: string, preferredTime: string | null = null,
  ) =>
    request<ContactRequest>(`/api/v1/landlord/contact-requests/${id}`,
      token, 'PATCH', { status, preferredTime }),
  rescheduleContactRequest: (
    token: string, id: number, preferredTime: string,
  ) => request<ContactRequest>(`/api/v1/contact-requests/${id}/reschedule`,
      token, 'PATCH', { preferredTime }),
  cancelContactRequest: (token: string, id: number) =>
    request<ContactRequest>(`/api/v1/contact-requests/${id}/cancel`,
      token, 'PATCH'),
  acceptContactRequest: (token: string, id: number) =>
    request<ContactRequest>(`/api/v1/contact-requests/${id}/accept`,
      token, 'PATCH'),

  notifications: (token: string) =>
    request<NotificationInbox>('/api/v1/notifications', token),
  unreadCount: (token: string) =>
    request<{ unreadCount: number }>('/api/v1/notifications/unread-count', token),
  markNotificationRead: (token: string, id: number) =>
    request<AppNotification>(`/api/v1/notifications/${id}/read`, token, 'PATCH'),
  markAllNotificationsRead: (token: string) =>
    request<{ unreadCount: number }>('/api/v1/notifications/read-all', token, 'PATCH'),

  conversations: (token: string) =>
    request<Conversation[]>('/api/v1/conversations', token),
  createConversation: (token: string, roomId: number, message: string) =>
    request<Conversation>('/api/v1/conversations', token, 'POST', { roomId, message }),
  conversationMessages: (token: string, id: number) =>
    request<ChatMessage[]>(`/api/v1/conversations/${id}/messages`, token),
  sendMessage: (token: string, id: number, body: string) =>
    request<ChatMessage>(`/api/v1/conversations/${id}/messages`, token, 'POST', { body }),

  eligibleReviews: (token: string) =>
    request<EligibleReview[]>('/api/v1/reviews/eligible', token),
  createReview: (token: string, tenancyId: number, rating: number, comment: string) =>
    request<unknown>('/api/v1/reviews', token, 'POST', { tenancyId, rating, comment }),
}
