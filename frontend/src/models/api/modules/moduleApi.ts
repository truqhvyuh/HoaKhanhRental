// API cho cac module FR-03, FR-04, FR-05, FR-07, FR-08, FR-14, FR-38, FR-39.

export interface VerificationItem {
  id: number; landlordId: number; landlordName: string; landlordEmail: string
  fullName: string; phone: string; idCardNumber: string | null; address: string
  documentNote: string | null; status: string; reviewReason: string | null
  reviewedAt: string | null; createdAt: string
}
export interface VerificationStatus {
  verified: boolean; latestStatus: string; history: VerificationItem[]
}
export interface AdminUser {
  id: number; fullName: string; email: string; phone: string | null
  role: string; active: boolean; createdAt: string
}
export interface AuditLog {
  id: number; actorName: string; targetName: string; action: string
  detail: string | null; createdAt: string
}
export interface RentalArea {
  id: number; landlordId: number; name: string; address: string
  rules: string | null; viewingHours: string | null; status: string; roomCount: number
  latitude?: number | null; longitude?: number | null
}
export interface AreaManager {
  id: number; managerId?: number | null; userId?: number | null
  fullName?: string | null; managerName?: string | null; email?: string | null
  areaId?: number | null
}
export interface OperatingExpense {
  id: number; areaId: number | null; areaName?: string | null
  category: string; amount: number; expenseMonth: string
  note: string | null; createdAt?: string | null
}
export interface OperatingExpenseSummary {
  totalAmount?: number | null; totalExpenses?: number | null; total?: number | null
  byCategory?: { category: string; amount?: number; totalAmount?: number }[]
    | Record<string, number> | null
  byMonth?: { expenseMonth?: string; month?: string; amount?: number; totalAmount?: number }[] | null
  items?: OperatingExpense[] | null
}
export interface LoginLog {
  id: number; userId?: number | null; fullName?: string | null
  userName?: string | null; email?: string | null; role?: string | null
  success?: boolean | null; status?: string | null
  ipAddress?: string | null; userAgent?: string | null
  createdAt?: string | null; loginAt?: string | null
}
export interface Amenity {
  id: number; name: string; description: string | null; active: boolean; inUse: boolean
}
export interface ServicePrice {
  id: number; price: number; effectiveFrom: string; effectiveTo: string | null
}
export interface AreaService {
  id: number; rentalAreaId: number; name: string; unit: string
  billingMethod: string; active: boolean; currentPrice: number | null
  priceHistory: ServicePrice[]
}
export interface ListingReport {
  id: number; roomId: number; roomTitle: string; reporterName: string
  reason: string; detail: string | null; status: string
  resolutionNote: string | null; createdAt: string; pendingReportCount: number
}
export interface Statistics {
  scope: string; totalRooms: number; availableRooms: number; rentedRooms: number
  pendingRooms: number; draftRooms: number; hiddenRooms: number
  occupancyRatePercent: number; expectedMonthlyRent: number
  availableMonthlyRent: number; moneyBasisNote: string
  operatingExpenses?: number | null; estimatedProfit?: number | null
}
export interface Operations {
  scope: string; pendingListings: number; pendingReports: number
  unverifiedLandlords: number; hiddenRooms: number; rentedRooms: number
  debtAmount: number; debtNote: string
  reminders: { type: string; title: string; detail: string; roomId: number | null }[]
  operatingExpenses?: number | null; estimatedProfit?: number | null
}

async function request<T>(
  path: string,
  token?: string | null,
  method: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE' = 'GET',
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
      const data = (await response.json()) as { message?: string; error?: string }
      if (data.message) message = data.message
    } catch { /* giu thong bao mac dinh */ }
    if (response.status === 401) message = 'Phiên đăng nhập hết hạn hoặc tài khoản đã bị khóa.'
    if (response.status === 403) message = 'Tài khoản không có quyền thực hiện thao tác này.'
    throw new Error(message)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

export const moduleApi = {
  myVerification: (token: string) =>
    request<VerificationStatus>('/api/v1/landlord/verification', token),
  submitVerification: (token: string, body: unknown) =>
    request<VerificationItem>('/api/v1/landlord/verification', token, 'POST', body),
  pendingVerifications: (token: string) =>
    request<VerificationItem[]>('/api/v1/admin/verifications/pending', token),
  reviewVerification: (token: string, id: number, approve: boolean, reason: string) =>
    request<VerificationItem>(
      `/api/v1/admin/verifications/${id}/${approve ? 'approve' : 'reject'}`,
      token, 'PATCH', { reason }),

  adminUsers: (token: string, keyword: string) =>
    request<AdminUser[]>(
      `/api/v1/admin/users${keyword ? `?keyword=${encodeURIComponent(keyword)}` : ''}`, token),
  setUserActive: (token: string, id: number, active: boolean) =>
    request<AdminUser>(`/api/v1/admin/users/${id}/${active ? 'unlock' : 'lock'}`, token, 'PATCH'),
  resetPassword: (token: string, id: number, newPassword: string) =>
    request<AdminUser>(`/api/v1/admin/users/${id}/reset-password`, token, 'PATCH', { newPassword }),
  auditLogs: (token: string) =>
    request<AuditLog[]>('/api/v1/admin/users/audit-logs', token),

  myAreas: (token: string) => request<RentalArea[]>('/api/v1/landlord/areas', token),
  createArea: (token: string, body: unknown) =>
    request<RentalArea>('/api/v1/landlord/areas', token, 'POST', body),
  updateArea: (token: string, id: number, body: unknown) =>
    request<RentalArea>(`/api/v1/landlord/areas/${id}`, token, 'PUT', body),
  setAreaActive: (token: string, id: number, active: boolean) =>
    request<RentalArea>(`/api/v1/landlord/areas/${id}/${active ? 'activate' : 'deactivate'}`, token, 'PATCH'),
  deleteArea: (token: string, id: number) =>
    request<void>(`/api/v1/landlord/areas/${id}`, token, 'DELETE'),

  amenities: () => request<Amenity[]>('/api/v1/amenities'),
  adminAmenities: (token: string) => request<Amenity[]>('/api/v1/admin/amenities', token),
  createAmenity: (token: string, body: unknown) =>
    request<Amenity>('/api/v1/admin/amenities', token, 'POST', body),
  updateAmenity: (token: string, id: number, body: unknown) =>
    request<Amenity>(`/api/v1/admin/amenities/${id}`, token, 'PUT', body),
  setAmenityActive: (token: string, id: number, active: boolean) =>
    request<Amenity>(`/api/v1/admin/amenities/${id}/${active ? 'activate' : 'deactivate'}`, token, 'PATCH'),
  deleteAmenity: (token: string, id: number) =>
    request<void>(`/api/v1/admin/amenities/${id}`, token, 'DELETE'),
  roomAmenities: (roomId: number) =>
    request<Amenity[]>(`/api/v1/rooms/${roomId}/amenities`),
  assignAmenities: (token: string, roomId: number, amenityIds: number[]) =>
    request<Amenity[]>(`/api/v1/landlord/rooms/${roomId}/amenities`, token, 'PUT', { amenityIds }),

  areaServices: (token: string, areaId: number) =>
    request<AreaService[]>(`/api/v1/landlord/areas/${areaId}/services`, token),
  createService: (token: string, areaId: number, body: unknown) =>
    request<AreaService>(`/api/v1/landlord/areas/${areaId}/services`, token, 'POST', body),
  changePrice: (token: string, serviceId: number, price: number, effectiveFrom: string) =>
    request<AreaService>(`/api/v1/landlord/services/${serviceId}/prices`, token, 'POST',
      { price, effectiveFrom }),
  setServiceActive: (token: string, serviceId: number, active: boolean) =>
    request<AreaService>(
      `/api/v1/landlord/services/${serviceId}/${active ? 'activate' : 'deactivate'}`,
      token, 'PATCH'),

  reportRoom: (token: string, roomId: number, reason: string, detail: string) =>
    request<ListingReport>(`/api/v1/rooms/${roomId}/reports`, token, 'POST', { reason, detail }),
  pendingReports: (token: string) =>
    request<ListingReport[]>('/api/v1/admin/reports/pending', token),
  resolveReport: (token: string, id: number, action: string, resolutionNote: string) =>
    request<ListingReport>(`/api/v1/admin/reports/${id}/resolve`, token, 'PATCH',
      { action, resolutionNote }),

  statistics: (token: string) => request<Statistics>('/api/v1/statistics', token),
  operations: (token: string) => request<Operations>('/api/v1/operations', token),

  areaManagers: (token: string, areaId: number) =>
    request<AreaManager[]>(`/api/v1/landlord/areas/${areaId}/managers`, token),
  assignAreaManager: (token: string, areaId: number, email: string) =>
    request<AreaManager>(`/api/v1/landlord/areas/${areaId}/managers`, token, 'POST', { email }),
  removeAreaManager: (token: string, areaId: number, managerId: number) =>
    request<void>(`/api/v1/landlord/areas/${areaId}/managers/${managerId}`, token, 'DELETE'),

  operatingExpenses: (token: string) =>
    request<OperatingExpense[]>('/api/v1/operating-expenses', token),
  createOperatingExpense: (token: string, body: unknown) =>
    request<OperatingExpense>('/api/v1/operating-expenses', token, 'POST', body),
  operatingExpenseSummary: (token: string) =>
    request<OperatingExpenseSummary>('/api/v1/operating-expenses/summary', token),

  loginLogs: (token: string) =>
    request<LoginLog[]>('/api/v1/admin/login-logs', token),
}
