import { useEffect, useState, type FormEvent } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import { useAuth } from '../../../controllers/account/useAuth'
import {
  engagementApi, type EligibleReview,
} from '../../../models/api/listing/engagementApi'

function ReviewsPage() {
  const { token } = useAuth()
  const [items, setItems] = useState<EligibleReview[]>([])
  const [ratings, setRatings] = useState<Record<number, number>>({})
  const [comments, setComments] = useState<Record<number, string>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  useEffect(() => {
    if (!token) return
    let cancelled = false
    engagementApi.eligibleReviews(token)
      .then((list) => { if (!cancelled) setItems(list) })
      .catch((err: unknown) => {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Không thể tải lượt thuê.')
        }
      })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [token])

  async function submit(event: FormEvent, item: EligibleReview) {
    event.preventDefault()
    if (!token) return
    setError('')
    setNotice('')
    try {
      await engagementApi.createReview(
        token, item.tenancyId,
        ratings[item.tenancyId] ?? 5,
        (comments[item.tenancyId] ?? '').trim(),
      )
      setItems((prev) => prev.filter((x) => x.tenancyId !== item.tenancyId))
      setNotice('Đã gửi đánh giá. Cảm ơn bạn đã chia sẻ trải nghiệm thuê phòng.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể gửi đánh giá.')
    }
  }

  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Đánh giá sau lượt thuê</h1>
          <p>Chia sẻ trải nghiệm ở phòng để sinh viên khác tham khảo trước khi thuê.</p>
        </div>
      </div>
      {error && <div className="alert error" role="alert">{error}</div>}
      {notice && <div className="alert success" role="status">{notice}</div>}
      {loading && <p className="loading-note">Đang tải lượt thuê có thể đánh giá...</p>}
      {!loading && items.length === 0 && (
        <div className="empty-state">
          <Icon name="check" />
          <h3>Chưa có lượt thuê nào chờ đánh giá</h3>
          <p>Sau khi kết thúc một lượt thuê, phòng sẽ xuất hiện tại đây để bạn đánh giá.</p>
        </div>
      )}
      <div className="stack">
        {items.map((item) => {
          const rating = ratings[item.tenancyId] ?? 5
          return (
            <section key={item.tenancyId} className="surface work-panel">
              <div className="row between">
                <div>
                  <h2>{item.roomTitle || `Lượt thuê #${item.tenancyId}`}</h2>
                  <p className="tiny muted">
                    {item.roomAddress || ''}
                    {item.landlordName ? ` · Chủ trọ: ${item.landlordName}` : ''}
                    {(item.moveOutDate ?? item.endDate)
                      ? ` · Kết thúc: ${item.moveOutDate ?? item.endDate}` : ''}
                  </p>
                </div>
                <span className="status pending">Chờ đánh giá</span>
              </div>
              <form className="gutter" onSubmit={(e) => void submit(e, item)}>
                <div className="field">
                  <span className="field-label">Điểm đánh giá</span>
                  <div className="rating-picker" role="radiogroup" aria-label="Điểm đánh giá">
                    {[1, 2, 3, 4, 5].map((value) => (
                      <button
                        key={value}
                        type="button"
                        role="radio"
                        aria-checked={rating === value}
                        className={'rating-option' + (rating >= value ? ' active' : '')}
                        onClick={() => setRatings({ ...ratings, [item.tenancyId]: value })}
                      >
                        {value} sao
                      </button>
                    ))}
                  </div>
                </div>
                <div className="field gutter">
                  <label htmlFor={`review-comment-${item.tenancyId}`}>Nhận xét của bạn</label>
                  <textarea
                    id={`review-comment-${item.tenancyId}`}
                    value={comments[item.tenancyId] ?? ''}
                    maxLength={1000}
                    placeholder="Phòng ở thực tế thế nào, chủ trọ hỗ trợ ra sao..."
                    onChange={(e) => setComments({
                      ...comments, [item.tenancyId]: e.target.value,
                    })}
                  />
                </div>
                <div className="form-actions gutter">
                  <button type="submit" className="btn">Gửi đánh giá</button>
                </div>
              </form>
            </section>
          )
        })}
      </div>
    </WorkspaceShell>
  )
}
export default ReviewsPage
