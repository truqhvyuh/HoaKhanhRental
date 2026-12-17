
export type UserRole = 'STUDENT' | 'LANDLORD' | 'ADMIN' | 'MANAGER'

export function roleLabel(role: string) {
  if (role === 'LANDLORD') return 'Chủ trọ'
  if (role === 'ADMIN') return 'Quản trị viên'
  if (role === 'MANAGER') return 'Quản lý'
  return 'Sinh viên'
}

export interface LoginRequest {
  email: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  userId: number
  fullName: string
  email: string
  role: string
}

export interface CurrentUser {
  id: number
  fullName: string
  email: string
  role: string
}


export interface RegisterRequest {
  fullName: string
  email: string
  password: string
  role?: 'STUDENT' | 'LANDLORD'
}
