package com.hoakhanh.rental.model.repository.listing;

import com.hoakhanh.rental.model.entity.listing.ContactRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactRequestRepository
        extends JpaRepository<ContactRequest, Long> {

    List<ContactRequest> findBySender_IdOrderByCreatedAtDesc(Long senderId);

    List<ContactRequest> findByRoom_Landlord_IdOrderByCreatedAtDesc(Long landlordId);

    boolean existsBySender_IdAndRoom_IdAndStatus(
            Long senderId, Long roomId, String status);
}
