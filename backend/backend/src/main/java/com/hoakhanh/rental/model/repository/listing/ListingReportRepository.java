package com.hoakhanh.rental.model.repository.listing;

import com.hoakhanh.rental.model.entity.listing.ListingReport;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ListingReportRepository extends JpaRepository<ListingReport, Long> {

    List<ListingReport> findByStatusOrderByCreatedAtAsc(String status);
    List<ListingReport> findByRoom_IdOrderByCreatedAtDesc(Long roomId);
    boolean existsByRoom_IdAndReporter_Id(Long roomId, Long reporterId);
    long countByRoom_IdAndStatus(Long roomId, String status);

}
