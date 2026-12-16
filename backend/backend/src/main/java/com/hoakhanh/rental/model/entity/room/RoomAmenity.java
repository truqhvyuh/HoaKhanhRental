package com.hoakhanh.rental.model.entity.room;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "room_amenities")
@IdClass(RoomAmenity.Key.class)
public class RoomAmenity {

    @Id
    @Column(name = "room_id")
    private Long roomId;

    @Id
    @Column(name = "amenity_id")
    private Long amenityId;

    public RoomAmenity() {}
    public RoomAmenity(Long roomId, Long amenityId) {
        this.roomId = roomId;
        this.amenityId = amenityId;
    }
    public Long getRoomId() { return roomId; }
    public Long getAmenityId() { return amenityId; }

    public static class Key implements Serializable {
        private Long roomId;
        private Long amenityId;
        public Key() {}
        public Key(Long roomId, Long amenityId) { this.roomId = roomId; this.amenityId = amenityId; }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Key k)) return false;
            return Objects.equals(roomId, k.roomId) && Objects.equals(amenityId, k.amenityId);
        }
        @Override public int hashCode() { return Objects.hash(roomId, amenityId); }
    }
}
