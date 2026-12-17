import { useCallback, useEffect, useState, type FormEvent } from 'react'
import WorkspaceShell from '../../components/layout/WorkspaceShell'
import Icon from '../../components/Icon'
import { useAuth } from '../../../controllers/account/useAuth'
import {
  engagementApi, type ChatMessage, type Conversation,
} from '../../../models/api/listing/engagementApi'

function partnerName(c: Conversation) {
  return c.otherUserName || c.participantName || c.landlordName
    || c.studentName || 'Người dùng'
}
function timeLabel(value?: string | null) {
  if (!value) return ''
  return new Intl.DateTimeFormat('vi-VN', {
    dateStyle: 'medium', timeStyle: 'short',
  }).format(new Date(value))
}

function MessagesPage() {
  const { user, token } = useAuth()
  const [conversations, setConversations] = useState<Conversation[]>([])
  const [selected, setSelected] = useState<Conversation | null>(null)
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [draft, setDraft] = useState('')
  const [loading, setLoading] = useState(true)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')

  const loadConversations = useCallback(async () => {
    if (!token) return
    const list = await engagementApi.conversations(token)
    setConversations(list)
    return list
  }, [token])

  useEffect(() => {
    if (!token) return
    let cancelled = false
    engagementApi.conversations(token)
      .then((list) => { if (!cancelled) setConversations(list) })
      .catch((err: unknown) => {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Không thể tải tin nhắn.')
        }
      })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [token])

  async function openConversation(conversation: Conversation) {
    if (!token) return
    setSelected(conversation)
    setError('')
    try {
      setMessages(await engagementApi.conversationMessages(token, conversation.id))
      setConversations((prev) => prev.map((c) => (
        c.id === conversation.id ? { ...c, unreadCount: 0, unread: false } : c
      )))
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể tải cuộc trò chuyện.')
    }
  }

  async function send(event: FormEvent) {
    event.preventDefault()
    if (!token || !selected || !draft.trim()) return
    setSending(true)
    setError('')
    try {
      const sent = await engagementApi.sendMessage(token, selected.id, draft.trim())
      setMessages((prev) => [...prev, sent])
      setDraft('')
      await loadConversations()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể gửi tin nhắn.')
    } finally {
      setSending(false)
    }
  }

  const totalUnread = conversations.reduce(
    (sum, c) => sum + (c.unreadCount ?? (c.unread ? 1 : 0)), 0)

  return (
    <WorkspaceShell>
      <div className="work-heading">
        <div>
          <h1>Tin nhắn</h1>
          <p>
            Trao đổi trực tiếp về phòng trọ.
            {totalUnread > 0 ? ` Bạn có ${totalUnread} tin chưa đọc.` : ''}
          </p>
        </div>
      </div>
      {error && <div className="alert error" role="alert">{error}</div>}
      {loading && <p className="loading-note">Đang tải tin nhắn...</p>}
      {!loading && conversations.length === 0 && (
        <div className="empty-state">
          <Icon name="mail" />
          <h3>Chưa có cuộc trò chuyện nào</h3>
          <p>Mở trang chi tiết một phòng và bấm Nhắn tin chủ trọ để bắt đầu.</p>
        </div>
      )}
      {conversations.length > 0 && (
        <div className="messages-layout">
          <section className="surface work-panel messages-list" aria-label="Danh sách cuộc trò chuyện">
            {conversations.map((conversation) => {
              const unread = conversation.unreadCount
                ?? (conversation.unread ? 1 : 0)
              return (
                <button
                  key={conversation.id}
                  type="button"
                  className={'conversation-item'
                    + (selected?.id === conversation.id ? ' active' : '')
                    + (unread > 0 ? ' unread' : '')}
                  onClick={() => void openConversation(conversation)}
                >
                  <span className="avatar small">
                    {partnerName(conversation).trim().charAt(0).toUpperCase()}
                  </span>
                  <span className="conversation-main">
                    <span className="conversation-name">{partnerName(conversation)}</span>
                    {conversation.roomTitle && (
                      <span className="tiny muted">{conversation.roomTitle}</span>
                    )}
                    {conversation.lastMessage && (
                      <span className="tiny conversation-last">{conversation.lastMessage}</span>
                    )}
                  </span>
                  <span className="conversation-meta">
                    <span className="tiny muted">
                      {timeLabel(conversation.lastMessageAt ?? conversation.updatedAt)}
                    </span>
                    {unread > 0 && (
                      <span className="status pending">{unread} chưa đọc</span>
                    )}
                  </span>
                </button>
              )
            })}
          </section>
          <section className="surface work-panel messages-thread" aria-label="Nội dung trò chuyện">
            {!selected && (
              <div className="empty-state">
                <Icon name="mail" />
                <h3>Chọn một cuộc trò chuyện</h3>
                <p>Nội dung tin nhắn sẽ hiện tại đây.</p>
              </div>
            )}
            {selected && (
              <>
                <div className="list-head">
                  <h2>{partnerName(selected)}</h2>
                  {selected.roomTitle && (
                    <span className="tiny muted">{selected.roomTitle}</span>
                  )}
                </div>
                <div className="message-thread">
                  {messages.length === 0 && (
                    <p className="muted">Chưa có tin nhắn nào trong cuộc trò chuyện này.</p>
                  )}
                  {messages.map((message) => {
                    const mine = message.mine
                      ?? (message.senderId != null && user != null
                        && message.senderId === user.id)
                    return (
                      <div
                        key={message.id}
                        className={'message-bubble' + (mine ? ' mine' : '')}
                      >
                        {!mine && message.senderName && (
                          <span className="tiny muted">{message.senderName}</span>
                        )}
                        <p>{message.body ?? message.content ?? ''}</p>
                        <span className="tiny muted">{timeLabel(message.createdAt)}</span>
                      </div>
                    )
                  })}
                </div>
                <form className="message-form" onSubmit={send}>
                  <div className="field">
                    <label htmlFor="message-draft">Nội dung tin nhắn</label>
                    <textarea
                      id="message-draft"
                      value={draft}
                      required
                      maxLength={2000}
                      placeholder="Nhập tin nhắn..."
                      onChange={(e) => setDraft(e.target.value)}
                    />
                  </div>
                  <button type="submit" className="btn" disabled={sending}>
                    <Icon name="mail" /> {sending ? 'Đang gửi...' : 'Gửi tin nhắn'}
                  </button>
                </form>
              </>
            )}
          </section>
        </div>
      )}
    </WorkspaceShell>
  )
}
export default MessagesPage
