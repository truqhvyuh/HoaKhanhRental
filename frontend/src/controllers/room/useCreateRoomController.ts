import { useState, type FormEvent } from 'react'
import { useAuth } from '../account/useAuth'
import { createRoomApi } from '../../models/api/room/landlordRoomApi'
import { uploadRoomPhotos } from '../../models/api/listing/roomPhotoApi'
import { useNavigate } from 'react-router-dom'

export interface RoomForm {
  title: string
  address: string
  areaName: string
  price: string
  areaSqm: string
  maxOccupants: string
  description: string
  rentalAreaId: string
}

const initialForm: RoomForm = {
  title: '',
  address: '',
  areaName: '',
  price: '',
  areaSqm: '',
  maxOccupants: '2',
  description: '',
  rentalAreaId: '',
}

export function useCreateRoomController() {
  const { user, token } = useAuth()
  const navigate = useNavigate()
  const [photos, setPhotos] = useState<File[]>([])
  const [form, setForm] = useState<RoomForm>(initialForm)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [submitting, setSubmitting] = useState(false)

  function updateField(
    field: keyof RoomForm,
    value: string
  ) {
    setForm((prev) => ({
      ...prev,
      [field]: value,
    }))
  }

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>
  ) {
    event.preventDefault()

    if (submitting) return

    setError('')
    setSuccess('')

    if (!token) {
      setError('Bạn cần đăng nhập để đăng tin.')
      return
    }

    if (
      !form.title.trim() ||
      !form.address.trim() ||
      !form.areaName.trim()
    ) {
      setError('Vui lòng nhập đầy đủ thông tin phòng.')
      return
    }

    const price = Number(form.price)
    const areaSqm = Number(form.areaSqm)
    const maxOccupants = Number(form.maxOccupants)

    if (!Number.isFinite(price) || price <= 0) {
      setError('Giá thuê phải lớn hơn 0.')
      return
    }

    if (!Number.isFinite(areaSqm) || areaSqm <= 0) {
      setError('Diện tích phải lớn hơn 0.')
      return
    }

    if (
      !Number.isInteger(maxOccupants) ||
      maxOccupants < 1
    ) {
      setError('Số người tối đa phải là số nguyên từ 1 trở lên.')
      return
    }

    setSubmitting(true)

    try {
      const result = await createRoomApi(
        {
          title: form.title.trim(),
          address: form.address.trim(),
          areaName: form.areaName.trim(),
          price,
          areaSqm,
          maxOccupants,
          description: form.description.trim(),
          rentalAreaId: form.rentalAreaId ? Number(form.rentalAreaId) : null,
        },
        token
      )

      if (photos.length > 0) {
        await uploadRoomPhotos(result.id, photos, token)
      }

      navigate(`/landlord/rooms/${result.id}`, {
        state: {
          message: result.moderationStatus === 'DRAFT'
            ? 'Đăng tin thành công. Hồ sơ chủ trọ chưa xác minh nên tin đang ở dạng nháp.'
            : 'Đăng tin thành công. Tin đang chờ kiểm duyệt.',
        },
      })
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Không thể đăng tin phòng trọ.'
      )
    } finally {
      setSubmitting(false)
    }
  }

  return {
    user,
    form,
    photos,
    setPhotos,
    error,
    success,
    submitting,
    updateField,
    handleSubmit,
  }
}
