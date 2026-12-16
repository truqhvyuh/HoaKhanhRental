import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'

import { registerApi } from '../../models/api/account/authApi'

export function useRegisterController() {
  const navigate = useNavigate()

  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [role, setRole] = useState<'STUDENT' | 'LANDLORD'>('STUDENT')

  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>
  ) {
    event.preventDefault()

    if (loading) return

    setError('')

    if (!fullName.trim()) {
      setError('Vui lòng nhập họ và tên')
      return
    }

    if (password.length < 12 || password.length > 72) {
      setError('Mật khẩu phải có từ 12 đến 72 ký tự')
      return
    }

    if (password !== confirmPassword) {
      setError('Mật khẩu xác nhận không khớp')
      return
    }

    setLoading(true)

    try {
      await registerApi({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
        role,
      })

      navigate('/login', {
        replace: true,
        state: {
          message: role === 'LANDLORD'
            ? 'Đăng ký chủ trọ thành công! Hãy đăng nhập rồi nộp hồ sơ xác minh để được đăng tin.'
            : 'Đăng ký thành công! Hãy đăng nhập.',
        },
      })
    } catch (err: unknown) {
      setError(
        err instanceof Error
          ? err.message
          : 'Không thể đăng ký tài khoản'
      )
    } finally {
      setLoading(false)
    }
  }

  return {
    fullName,
    setFullName,
    email,
    setEmail,
    password,
    setPassword,
    confirmPassword,
    setConfirmPassword,
    role,
    setRole,
    loading,
    error,
    handleSubmit,
  }
}
