package com.hoakhanh.rental.model.repository.account;

import com.hoakhanh.rental.model.entity.account.VerificationRequest;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VerificationRequestRepository extends JpaRepository<VerificationRequest, Long> {

    List<VerificationRequest> findByLandlord_IdOrderByCreatedAtDesc(Long landlordId);
    List<VerificationRequest> findByStatusOrderByCreatedAtAsc(String status);
    boolean existsByLandlord_IdAndStatus(Long landlordId, String status);
    Optional<VerificationRequest> findFirstByLandlord_IdOrderByCreatedAtDesc(Long landlordId);

}
