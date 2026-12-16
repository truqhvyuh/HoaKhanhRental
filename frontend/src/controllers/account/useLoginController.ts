import { useState, type FormEvent } from 'react'
import { useNavigate, useLocation } from 'react-router-dom'
import { useAuth } from './useAuth'

export function useLoginController() {
  const navigate = useNavigate()
  const location = useLocation()

  const locationState = location.state as {
    message?: string
    from?: string
  } | null

  const successMessage = locationState?.message

  const from =
    locationState?.from?.startsWith('/') &&
    !locationState.from.startsWith('//') &&
    !locationState.from.startsWith('/\\')
      ? locationState.from
      : '/profile'

  const { login, user, loading: authLoading } = useAuth()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>
  ) {
    event.preventDefault()

    if (loading) return

    setError('')
    setLoading(true)

    try {
      await login(email.trim(), password)

      navigate(from, { replace: true })
    } catch (err: unknown) {
      setError(
        err instanceof Error
          ? err.message
          : 'Đăng nhập thất bại. Vui lòng thử lại.'
      )
    } finally {
      setLoading(false)
    }
  }

  return {
    user,
    authLoading,
    from,
    successMessage,
    email,
    setEmail,
    password,
    setPassword,
    loading,
    error,
    handleSubmit,
  }
}
