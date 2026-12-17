import type { ReactNode } from 'react'

interface CoverProps {
  children: ReactNode
  title: string
  price: string
}

export default function RoomCover({ children, title, price }: CoverProps) {
  return (
    <div className="hk-cover">
      {children}
      <div className="photo-caption">
        <h3 title={title}>{title}</h3>
        <p className="hk-price">{price} <span>/tháng</span></p>
      </div>
    </div>
  )
}
