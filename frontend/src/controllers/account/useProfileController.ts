import { useNavigate } from 'react-router-dom'
import { useAuth } from './useAuth'

export function useProfileController() {
  const navigate = useNavigate()

  const { user, logout } = useAuth()

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return { user, handleLogout }
}
