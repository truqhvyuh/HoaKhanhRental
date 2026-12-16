import { Link } from 'react-router-dom'
import Icon from '../Icon'

interface Props {
  saved: boolean
  loggedIn: boolean
  onToggle: () => void
  variant?: 'overlay' | 'block'
}

function FavoriteButton({ saved, loggedIn, onToggle, variant = 'overlay' }: Props) {
  if (!loggedIn) {
    return variant === 'overlay' ? (
      <Link to="/login" className="fav-btn" aria-label="Đăng nhập để lưu phòng"
        title="Đăng nhập để lưu phòng">
        <Icon name="heart" />
      </Link>
    ) : (
      <Link to="/login" className="btn secondary block">
        <Icon name="heart" /> Đăng nhập để lưu phòng
      </Link>
    )
  }
  if (variant === 'block') {
    return (
      <button type="button" className={'btn block ' + (saved ? '' : 'secondary')}
        onClick={onToggle} aria-pressed={saved}>
        <Icon name="heart" filled={saved} />
        {saved ? 'Đã lưu phòng này' : 'Lưu phòng yêu thích'}
      </button>
    )
  }
  return (
    <button type="button" className={'fav-btn' + (saved ? ' saved' : '')}
      onClick={onToggle} aria-pressed={saved}
      aria-label={saved ? 'Bỏ lưu phòng' : 'Lưu phòng yêu thích'}
      title={saved ? 'Bỏ lưu phòng' : 'Lưu phòng yêu thích'}>
      <Icon name="heart" filled={saved} />
    </button>
  )
}
export default FavoriteButton
