// API hoa don FR-28..FR-37 cua Nguyen Huu Truong, tien to /api/v1/billing.

export interface TenancySummary {
  tenancyId: number; contractId: number; roomId: number
  roomTitle: string; roomAddress: string
  tenantName: string; tenantEmail: string; landlordId: number; landlordName: string
  monthlyRent: number; depositAmount: number
  contractStartDate: string; contractEndDate: string | null
  contractStatus: string; moveInDate: string; moveOutDate: string | null
  tenancyStatus: string; waterMode: string; occupantCount: number
  initialElectricReading: number; initialWaterReading: number
  handoverStatus: string; handoverReadyAt: string | null
  handoverConfirmedAt: string | null; handoverNote: string | null
  manager: boolean
}
export interface MeterReading {
  id: number; tenancyId: number; period: string
  electricStart: number; electricEnd: number; electricUsage: number
  waterStart: number | null; waterEnd: number | null; waterUsage: number | null
  electricPhotoUrl: string | null; waterPhotoUrl: string | null
  status: string; locked: boolean; tenantFeedback: string | null
  tenantRespondedAt: string | null; lockedAt: string | null
  lockedInvoiceId: number | null
}
export interface InvoiceItem {
  id: number; description: string; quantity: number
  unitPrice: number; amount: number
}
export interface Invoice {
  id: number; tenancyId: number; type: string; period: string | null
  originalInvoiceId: number | null; dueDate: string | null
  totalAmount: number; paidAmount: number; outstanding: number
  overdue: boolean; status: string; note: string | null
  issuedAt: string | null; items: InvoiceItem[]
}
export interface Payment {
  id: number; invoiceId: number; type: string; amount: number
  appliedAmount: number; overpaidAmount: number; paidAt: string
  referenceNo: string | null; note: string | null; status: string
}
export interface DebtSummary {
  tenancyId: number; totalBilled: number; totalPaid: number
  totalOutstanding: number; overdueOutstanding: number
  creditBalance: number; openInvoices: Invoice[]
}
export interface InvoiceDispute {
  id: number; invoiceId: number; content: string
  evidenceUrl: string | null; status: string
  resolutionNote: string | null; adjustmentInvoiceId: number | null
  createdAt: string; resolvedAt: string | null
}
export interface DepositTx {
  id: number; type: string; effect: string; amount: number
  invoiceId: number | null; paymentId: number | null
  referenceNo: string | null; note: string | null; status: string
  createdAt: string
}
export interface DepositLedger {
  contractId: number; agreedDeposit: number; totalReceived: number
  balance: number; transactions: DepositTx[]
}
export interface Settlement {
  id: number; tenancyId: number; settlementInvoiceId: number
  moveOutDate: string; totalDue: number; depositBalanceBefore: number
  offsetAmount: number; result: string; refundAmount: number
  collectAmount: number; refundRecorded: boolean; status: string
  depositBalanceNow: number; creditBalance: number
  completedAt: string | null
}

export interface OnlinePaymentSimulation {
  id: number; invoiceId: number; amount: number
  status: string; providerRef: string; simulation: boolean
}

export interface Reservation {
  id: number; roomId: number; roomTitle: string
  tenantId: number; tenantName: string
  landlordId: number; landlordName: string
  depositAmount: number; preferredMoveIn: string | null
  expiresAt: string; status: string; depositStatus: string
  contractId: number | null; note: string | null; createdAt: string
}

export interface Contract {
  id: number; roomId: number; roomTitle: string
  tenantId: number; tenantName: string
  monthlyRent: number; depositAmount: number
  signedDate: string | null; startDate: string; endDate: string | null
  status: string
}

export interface RoomOption { id: number; title: string; address: string }
export interface RoomChangeRequest {
  id: number; tenancyId: number; fromRoomId: number; fromRoomTitle: string
  targetRoomId: number; targetRoomTitle: string; requestedBy: string
  previousMonthlyRent: number | null; newMonthlyRent: number | null
  reason: string | null; status: string; resolutionNote: string | null
  createdAt: string; resolvedAt: string | null
}
export interface TenancyResident {
  id: number; tenancyId: number; fullName: string; phone: string | null
  email: string | null; note: string | null; active: boolean; createdAt: string
}
export interface MoveOutAsset {
  id: number; assetName: string; condition: string; note: string | null
  estimatedCharge: number; checkedBy: string; checkedAt: string
}
export interface MoveOutRequest {
  id: number; tenancyId: number; requestedDate: string; scheduledDate: string | null
  requestedBy: string; note: string | null; status: string
  inspectionNote: string | null; inspectedAt: string | null
  assets: MoveOutAsset[]; createdAt: string
}
export interface TenancyVehicle {
  id: number; tenancyId: number; licensePlate: string; vehicleType: string
  description: string | null; monthlyParkingFee: number; status: string
  decisionNote: string | null; registeredBy: string; createdAt: string
}
export interface TemporaryStay {
  id: number; tenancyId: number; guestName: string; guestPhone: string | null
  startDate: string; endDate: string; purpose: string | null; status: string
  decisionNote: string | null; registeredBy: string; createdAt: string
}
export interface IncidentUpdate {
  id: number; actorName: string; previousStatus: string | null
  status: string; message: string; createdAt: string
}
export interface TenancyIncident {
  id: number; tenancyId: number; roomTitle: string; reporterName: string
  title: string; description: string; priority: string; status: string
  assigneeId: number | null; assigneeName: string | null
  createdAt: string; updates: IncidentUpdate[]
}

async function request<T>(
  path: string, token: string,
  method: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE' = 'GET',
  body?: unknown,
): Promise<T> {
  const response = await fetch(path, {
    method,
    headers: {
      Authorization: `Bearer ${token}`,
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })
  if (!response.ok) {
    let message = `Lỗi HTTP ${response.status}`
    try {
      const data = (await response.json()) as {
        message?: string; detail?: string; error?: string
      }
      message = data.message || data.detail || data.error || message
    } catch { /* giu thong bao mac dinh */ }
    if (response.status === 401) message = 'Phiên đăng nhập hết hạn hoặc tài khoản đã bị khóa.'
    if (response.status === 403) message = 'Tài khoản không có quyền thực hiện thao tác này.'
    if (response.status === 404) message = 'Không tìm thấy lượt thuê hoặc hóa đơn, hoặc tài khoản không có quyền xem.'
    throw new Error(message)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

const base = '/api/v1/billing'

export const billingApi = {
  reservationsMine: (token: string) =>
    request<Reservation[]>(`${base.replace('/billing', '/reservations')}/mine`, token),
  reservationsLandlord: (token: string) =>
    request<Reservation[]>(`${base.replace('/billing', '/reservations')}/landlord`, token),
  createReservation: (token: string, roomId: number, body: unknown) =>
    request<Reservation>(
      `${base.replace('/billing', '/reservations')}/rooms/${roomId}`,
      token, 'POST', body),
  confirmReservation: (token: string, id: number) =>
    request<Reservation>(`${base.replace('/billing', '/reservations')}/${id}/confirm`,
      token, 'PATCH'),
  rejectReservation: (token: string, id: number) =>
    request<Reservation>(`${base.replace('/billing', '/reservations')}/${id}/reject`,
      token, 'PATCH'),
  confirmReservationDeposit: (token: string, id: number) =>
    request<Reservation>(`${base.replace('/billing', '/reservations')}/${id}/confirm-deposit`,
      token, 'PATCH'),
  cancelReservation: (token: string, id: number) =>
    request<Reservation>(`${base.replace('/billing', '/reservations')}/${id}/cancel`,
      token, 'PATCH'),
  contracts: (token: string) =>
    request<Contract[]>(`${base}/contracts`, token),
  createContractFromReservation: (
    token: string, reservationId: number, body: unknown,
  ) => request<Contract>(
    `${base}/contracts/from-reservation/${reservationId}`,
    token, 'POST', body),
  extendContract: (token: string, contractId: number, endDate: string) =>
    request<Contract>(`${base}/contracts/${contractId}/extend`,
      token, 'PATCH', { endDate }),
  tenancies: (token: string) =>
    request<TenancySummary[]>(`${base}/tenancies`, token),
  markHandoverReady: (token: string, tenancyId: number, note: string) =>
    request<void>(`${base}/tenancies/${tenancyId}/handover/ready`,
      token, 'PATCH', { note }),
  confirmRoomReceipt: (
    token: string, tenancyId: number, received: boolean, note: string,
  ) => request<void>(`${base}/tenancies/${tenancyId}/handover/receipt`,
    token, 'POST', { received, note }),
  roomChangeOptions: (token: string, tenancyId: number) =>
    request<RoomOption[]>(`${base}/tenancies/${tenancyId}/room-change-options`, token),
  roomChanges: (token: string) =>
    request<RoomChangeRequest[]>(`${base}/room-changes/mine`, token),
  createRoomChange: (token: string, tenancyId: number, body: unknown) =>
    request<RoomChangeRequest>(`${base}/tenancies/${tenancyId}/room-changes`,
      token, 'POST', body),
  decideRoomChange: (token: string, id: number, approve: boolean, note: string) =>
    request<RoomChangeRequest>(`${base}/room-changes/${id}`,
      token, 'PATCH', { approve, note }),
  residents: (token: string, tenancyId: number) =>
    request<TenancyResident[]>(`${base}/tenancies/${tenancyId}/residents`, token),
  addResident: (token: string, tenancyId: number, body: unknown) =>
    request<TenancyResident>(`${base}/tenancies/${tenancyId}/residents`,
      token, 'POST', body),
  removeResident: (token: string, id: number) =>
    request<void>(`${base}/residents/${id}`, token, 'DELETE'),
  moveOutRequests: (token: string, tenancyId: number) =>
    request<MoveOutRequest[]>(`${base}/tenancies/${tenancyId}/move-outs`, token),
  createMoveOutRequest: (token: string, tenancyId: number, body: unknown) =>
    request<MoveOutRequest>(`${base}/tenancies/${tenancyId}/move-outs`,
      token, 'POST', body),
  scheduleMoveOut: (token: string, id: number, scheduledDate: string, note: string) =>
    request<MoveOutRequest>(`${base}/move-outs/${id}/schedule`,
      token, 'PATCH', { scheduledDate, note }),
  addMoveOutAsset: (token: string, id: number, body: unknown) =>
    request<MoveOutRequest>(`${base}/move-outs/${id}/assets`, token, 'POST', body),
  completeMoveOutInspection: (token: string, id: number, note: string) =>
    request<MoveOutRequest>(`${base}/move-outs/${id}/inspect`,
      token, 'PATCH', { note }),
  cancelMoveOut: (token: string, id: number) =>
    request<MoveOutRequest>(`${base}/move-outs/${id}/cancel`, token, 'PATCH'),
  vehicles: (token: string, tenancyId: number) =>
    request<TenancyVehicle[]>(`${base}/tenancies/${tenancyId}/vehicles`, token),
  registerVehicle: (token: string, tenancyId: number, body: unknown) =>
    request<TenancyVehicle>(`${base}/tenancies/${tenancyId}/vehicles`,
      token, 'POST', body),
  decideVehicle: (token: string, id: number, approve: boolean,
    monthlyParkingFee: number, note: string) =>
    request<TenancyVehicle>(`${base}/vehicles/${id}/decision`,
      token, 'PATCH', { approve, monthlyParkingFee, note }),
  removeVehicle: (token: string, id: number) =>
    request<TenancyVehicle>(`${base}/vehicles/${id}/remove`, token, 'PATCH'),
  temporaryStays: (token: string, tenancyId: number) =>
    request<TemporaryStay[]>(`${base}/tenancies/${tenancyId}/temporary-stays`, token),
  registerTemporaryStay: (token: string, tenancyId: number, body: unknown) =>
    request<TemporaryStay>(`${base}/tenancies/${tenancyId}/temporary-stays`,
      token, 'POST', body),
  decideTemporaryStay: (token: string, id: number, approve: boolean, note: string) =>
    request<TemporaryStay>(`${base}/temporary-stays/${id}/decision`,
      token, 'PATCH', { approve, note }),
  completeTemporaryStay: (token: string, id: number) =>
    request<TemporaryStay>(`${base}/temporary-stays/${id}/complete`,
      token, 'PATCH'),
  incidents: (token: string, tenancyId: number) =>
    request<TenancyIncident[]>(`${base}/tenancies/${tenancyId}/incidents`, token),
  createIncident: (token: string, tenancyId: number, body: unknown) =>
    request<TenancyIncident>(`${base}/tenancies/${tenancyId}/incidents`,
      token, 'POST', body),
  assignIncident: (token: string, id: number, assigneeId: number, message: string) =>
    request<TenancyIncident>(`${base}/incidents/${id}/assign`,
      token, 'PATCH', { assigneeId, message }),
  updateIncident: (token: string, id: number, status: string, message: string) =>
    request<TenancyIncident>(`${base}/incidents/${id}/progress`,
      token, 'PATCH', { status, message }),
  readings: (token: string, tenancyId: number) =>
    request<MeterReading[]>(`${base}/tenancies/${tenancyId}/meter-readings`, token),
  createReading: (token: string, tenancyId: number, body: unknown) =>
    request<MeterReading>(`${base}/tenancies/${tenancyId}/meter-readings`, token, 'POST', body),
  updateReading: (token: string, id: number, body: unknown) =>
    request<MeterReading>(`${base}/meter-readings/${id}`, token, 'PUT', body),
  confirmReading: (token: string, id: number) =>
    request<MeterReading>(`${base}/meter-readings/${id}/confirm`, token, 'POST', {}),
  disputeReading: (token: string, id: number, feedback: string) =>
    request<MeterReading>(`${base}/meter-readings/${id}/dispute`, token, 'POST', { feedback }),

  invoices: (token: string, tenancyId: number) =>
    request<Invoice[]>(`${base}/tenancies/${tenancyId}/invoices`, token),
  createMonthlyInvoice: (token: string, tenancyId: number, period: string) =>
    request<Invoice>(`${base}/tenancies/${tenancyId}/invoices/monthly`, token, 'POST', { period }),
  issueInvoice: (token: string, id: number) =>
    request<Invoice>(`${base}/invoices/${id}/issue`, token, 'POST', {}),
  cancelInvoice: (token: string, id: number) =>
    request<Invoice>(`${base}/invoices/${id}/cancel`, token, 'POST', {}),

  debt: (token: string, tenancyId: number) =>
    request<DebtSummary>(`${base}/tenancies/${tenancyId}/debt`, token),
  payments: (token: string, invoiceId: number) =>
    request<Payment[]>(`${base}/invoices/${invoiceId}/payments`, token),
  recordPayment: (token: string, invoiceId: number, body: unknown) =>
    request<unknown>(`${base}/invoices/${invoiceId}/payments`, token, 'POST', body),
  allocateCredit: (token: string, invoiceId: number, amount: number) =>
    request<unknown>(`${base}/invoices/${invoiceId}/credit-allocations`, token, 'POST', { amount }),

  disputes: (token: string, tenancyId: number) =>
    request<InvoiceDispute[]>(`${base}/tenancies/${tenancyId}/disputes`, token),
  raiseDispute: (token: string, invoiceId: number, content: string, evidenceUrl: string) =>
    request<InvoiceDispute>(`${base}/invoices/${invoiceId}/disputes`, token, 'POST',
      { content, evidenceUrl: evidenceUrl || null }),
  resolveDispute: (token: string, id: number, body: unknown) =>
    request<InvoiceDispute>(`${base}/disputes/${id}/resolve`, token, 'POST', body),

  deposit: (token: string, contractId: number) =>
    request<DepositLedger>(`${base}/contracts/${contractId}/deposit`, token),
  recordDeposit: (token: string, contractId: number, body: unknown) =>
    request<DepositTx>(`${base}/contracts/${contractId}/deposit/transactions`, token, 'POST', body),

  settlement: async (token: string, tenancyId: number): Promise<Settlement | null> => {
    try {
      return await request<Settlement>(`${base}/tenancies/${tenancyId}/settlement`, token)
    } catch (e) {
      if (e instanceof Error && e.message.startsWith('Không tìm thấy')) return null
      throw e
    }
  },
  createSettlement: (token: string, tenancyId: number, body: unknown) =>
    request<Settlement>(`${base}/tenancies/${tenancyId}/settlement`, token, 'POST', body),
  refundSettlement: (token: string, tenancyId: number) =>
    request<Settlement>(`${base}/tenancies/${tenancyId}/settlement/refund`, token, 'POST', {}),
  completeSettlement: (token: string, tenancyId: number) =>
    request<Settlement>(`${base}/tenancies/${tenancyId}/settlement/complete`, token, 'POST', {}),

  simulateOnlinePayment: (token: string, invoiceId: number, amount: number) =>
    request<OnlinePaymentSimulation>('/api/v1/online-payments/simulate', token, 'POST', { invoiceId, amount }),
  confirmOnlinePayment: (token: string, id: number) =>
    request<OnlinePaymentSimulation>(`/api/v1/online-payments/${id}/confirm`, token, 'PATCH'),
  cancelOnlinePayment: (token: string, id: number) =>
    request<OnlinePaymentSimulation>(`/api/v1/online-payments/${id}/cancel`, token, 'PATCH'),
}
