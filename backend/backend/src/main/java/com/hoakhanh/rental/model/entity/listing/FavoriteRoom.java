package com.hoakhanh.rental.model.entity.listing;

import com.hoakhanh.rental.model.entity.account.User;
import com.hoakhanh.rental.model.entity.room.Room;
import jakarta.persistence.*;
import java.time.OffsetDateTime;

// Bang favorites da co tu migration V1, cot nguoi dung ten student_id
// nhung dung cho moi vai tro dang nhap.
@Entity
@Table(name = "favorites")
public class FavoriteRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public FavoriteRoom() {}
    public FavoriteRoom(User user, Room room) { this.user = user; this.room = room; }

    @PrePersist void onCreate() { if (createdAt == null) createdAt = OffsetDateTime.now(); }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Room getRoom() { return room; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
