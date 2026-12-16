import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { useAuth } from '../account/useAuth'
import {
  getMyRoomByIdApi,
  updateMyRoomApi,
  type UpdateRoomRequest,
} from '../../models/api/room/landlordRoomApi'

const emptyForm: UpdateRoomRequest = {
  title: '',
  address: '',
  areaName: '',
  price: 0,
  areaSqm: 0,
  maxOccupants: 1,
  description: '',
  rentalAreaId: null,
}

export function useEditRoomController() {
  const { id } = useParams<{ id: string }>()
  const roomId = Number(id)
  const { token } = useAuth()
  const navigate = useNavigate()

  const [form, setForm] = useState<UpdateRoomRequest>(emptyForm)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    let cancelled = false

    async function loadRoom() {
      if (
        !token ||
        !id ||
        !Number.isSafeInteger(roomId) ||
        roomId <= 0
      ) {
        setError('Mã phòng không hợp lệ.')
        setLoading(false)
        return
      }

      setLoading(true)
      setError('')

      try {
        const room = await getMyRoomByIdApi(roomId, token!)

        if (!cancelled) {
          setForm({
            title: room.title,
            address: room.address,
            areaName: room.areaName ?? '',
            price: Number(room.price),
            areaSqm: Number(room.areaSqm),
            maxOccupants: room.maxOccupants,
            description: room.description ?? '',
            rentalAreaId: room.rentalAreaId ?? null,
          })
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : 'Không thể tải phòng.'
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }

    loadRoom()

    return () => {
      cancelled = true
    }
  }, [id, roomId, token])

  function updateField<K extends keyof UpdateRoomRequest>(
    field: K,
    value: UpdateRoomRequest[K]
  ) {
    setForm((prev) => ({ ...prev, [field]: value }))
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (!token || saving) return

    if (
      !form.title.trim() ||
      !form.address.trim() ||
      !Number.isFinite(form.price) ||
      form.price <= 0 ||
      !Number.isFinite(form.areaSqm) ||
      form.areaSqm <= 0 ||
      !Number.isSafeInteger(form.maxOccupants) ||
      form.maxOccupants < 1
    ) {
      setError('Vui lòng nhập đầy đủ thông tin hợp lệ.')
      return
    }

    setSaving(true)
    setError('')

    try {
      await updateMyRoomApi(
        roomId,
        {
          ...form,
          title: form.title.trim(),
          address: form.address.trim(),
        },
        token
      )

      navigate(`/landlord/rooms/${roomId}`, {
        replace: true,
      })
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Không thể cập nhật phòng.'
      )
    } finally {
      setSaving(false)
    }
  }

  return {
    roomId,
    form,
    loading,
    saving,
    error,
    updateField,
    handleSubmit,
  }
}
