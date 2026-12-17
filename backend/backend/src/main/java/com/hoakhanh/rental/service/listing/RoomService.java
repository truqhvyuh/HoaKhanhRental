
package com.hoakhanh.rental.service.listing;

import com.hoakhanh.rental.model.dto.listing.RoomResponse;
import com.hoakhanh.rental.model.entity.room.ModerationStatus;
import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import com.hoakhanh.rental.model.entity.room.VisibilityStatus;
import com.hoakhanh.rental.model.repository.listing.RoomSpecification;
import com.hoakhanh.rental.model.dto.listing.RoomPageResponse;
import com.hoakhanh.rental.model.repository.room.RoomRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.*;
import java.time.OffsetDateTime;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class RoomService {

    private final RoomRepository roomRepository;
    private final JdbcTemplate jdbc;
    static final double UNI_LAT = 16.0738;
    static final double UNI_LNG = 108.1499;

    public RoomService(RoomRepository roomRepository, JdbcTemplate jdbc) {
        this.roomRepository = roomRepository;
        this.jdbc = jdbc;
    }

    public RoomResponse toResponse(Room room) {
        Double lat = null, lng = null, dist = null;
        {
            var rows = room.getRentalAreaId() != null
                ? jdbc.queryForList("SELECT latitude, longitude FROM rental_areas WHERE id=?", room.getRentalAreaId())
                : jdbc.queryForList("SELECT latitude, longitude FROM rooms WHERE id=?", room.getId());
            if (!rows.isEmpty() && rows.get(0).get("latitude") != null) {
                lat = ((Number) rows.get(0).get("latitude")).doubleValue();
                lng = ((Number) rows.get(0).get("longitude")).doubleValue();
                double dLat = Math.toRadians(lat - UNI_LAT);
                double dLng = Math.toRadians(lng - UNI_LNG);
                double a = Math.sin(dLat/2)*Math.sin(dLat/2) + Math.cos(Math.toRadians(UNI_LAT))*Math.cos(Math.toRadians(lat))*Math.sin(dLng/2)*Math.sin(dLng/2);
                dist = Math.round(6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a)) * 10.0) / 10.0;
            }
        }
        var rating = jdbc.queryForMap("SELECT COALESCE(AVG(rating),0) avg_rating, count(*) cnt FROM room_reviews WHERE room_id=?", room.getId());
        double avg = ((Number) rating.get("avg_rating")).doubleValue();
        long cnt = ((Number) rating.get("cnt")).longValue();
        return new RoomResponse(room.getId(), room.getTitle(), room.getDescription(), room.getAddress(), room.getAreaName(), room.getPrice(), room.getAreaSqm(), room.getMaxOccupants(), dist, room.getListingExpiresAt(), cnt == 0 ? null : Math.round(avg*10.0)/10.0, cnt, lat, lng);
    }

    @Transactional(readOnly = true)
    public RoomPageResponse searchRooms(
            String keyword,
            String area,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            BigDecimal minArea,
            BigDecimal maxArea,
            int page,
            int size,
            String sort
    ) { return searchRooms(keyword, area, minPrice, maxPrice, minArea, maxArea, page, size, sort, null); }

    @Transactional(readOnly = true)
    public RoomPageResponse searchRooms(
            String keyword, String area, BigDecimal minPrice, BigDecimal maxPrice,
            BigDecimal minArea, BigDecimal maxArea, int page, int size, String sort,
            Double maxDistanceKm
    ) {

        // 1. Kiem tra phan trang
        if (page < 0) {
            throw new ResponseStatusException(
                    BAD_REQUEST, "page must be >= 0"
            );
        }

        if (size < 1 || size > 100) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    "size must be between 1 and 100"
            );
        }

        // 2. Kiem tra gia va dien tich
        validateRange(minPrice, maxPrice, "price");
        validateRange(minArea, maxArea, "area");

        // 3. Sap xep
        Sort sorting = buildSort(sort);

        boolean byRating = "rating".equals(sort);
        boolean byDistance = "distance".equals(sort) || maxDistanceKm != null;
        boolean inMemory = byDistance || byRating;
        Pageable pageable = inMemory ? PageRequest.of(0, 1000, Sort.by(Sort.Direction.DESC, "createdAt"))
                : PageRequest.of(page, size, sorting);

        // 4. Giu nguyen bo loc tim kiem cu
        var specification = RoomSpecification.search(
                keyword,
                area,
                minPrice,
                maxPrice,
                minArea,
                maxArea
        );

        // 5. BO SUNG BO LOC PHONG CONG KHAI
        specification = specification.and(
                (root, query, cb) -> cb.and(

                        // Phong phai duoc ADMIN duyet
                        cb.equal(
                                root.get("moderationStatus"),
                                ModerationStatus.APPROVED
                        ),

                        // Phong phai dang hien thi
                        cb.equal(
                                root.get("visibilityStatus"),
                                VisibilityStatus.VISIBLE
                        ),

                        // Phong phai con trong
                        cb.equal(
                                root.get("occupancyStatus"),
                                OccupancyStatus.AVAILABLE
                        ),

                        cb.isNull(root.get("deletedAt")),
                        cb.or(cb.isNull(root.get("listingExpiresAt")),
                              cb.greaterThan(root.get("listingExpiresAt"), OffsetDateTime.now())),
                        cb.isNull(root.get("removedAt"))
                )
        );

        // 6. Lay danh sach phong da loc
        Page<Room> roomPage = roomRepository.findAll(
                specification,
                pageable
        );

        List<RoomResponse> all = roomPage.getContent().stream().map(this::toResponse).toList();
        if (maxDistanceKm != null) all = all.stream().filter(r -> r.distanceKm() != null && r.distanceKm() <= maxDistanceKm).toList();
        if ("distance".equals(sort)) all = all.stream().sorted(Comparator.comparing(RoomResponse::distanceKm, Comparator.nullsLast(Double::compareTo))).toList();
        if (byRating) all = all.stream().sorted(
                Comparator.comparing(RoomResponse::averageRating, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Comparator.comparingLong(RoomResponse::reviewCount).reversed())
                        .thenComparing(Comparator.comparingLong(RoomResponse::id).reversed())
        ).toList();
        if (inMemory) {
            int from = Math.min(page * size, all.size());
            int to = Math.min(from + size, all.size());
            int totalPages = all.isEmpty() ? 0 : (int) Math.ceil((double) all.size() / size);
            return new RoomPageResponse(all.subList(from, to), page, size, all.size(), totalPages, page == 0, page + 1 >= totalPages);
        }
        return new RoomPageResponse(all, roomPage.getNumber(), roomPage.getSize(), roomPage.getTotalElements(), roomPage.getTotalPages(), roomPage.isFirst(), roomPage.isLast());
    }

    private Sort buildSort(String sort) {

        Sort primarySort = switch (sort) {

            case "newest" ->
                    Sort.by(
                            Sort.Direction.DESC,
                            "createdAt"
                    );

            case "oldest" ->
                    Sort.by(
                            Sort.Direction.ASC,
                            "createdAt"
                    );

            case "price_asc" ->
                    Sort.by(
                            Sort.Direction.ASC,
                            "price"
                    );

            case "price_desc" ->
                    Sort.by(
                            Sort.Direction.DESC,
                            "price"
                    );

            case "area_asc" ->
                    Sort.by(
                            Sort.Direction.ASC,
                            "areaSqm"
                    );

            case "distance", "rating" -> Sort.by(Sort.Direction.DESC, "createdAt");

            case "area_desc" ->
                    Sort.by(
                            Sort.Direction.DESC,
                            "areaSqm"
                    );

            default -> throw new ResponseStatusException(
                    BAD_REQUEST,
                    "Invalid sort value"
            );
        };

        return primarySort.and(
                Sort.by(
                        Sort.Direction.DESC,
                        "id"
                )
        );
    }

    private void validateRange(
            BigDecimal min,
            BigDecimal max,
            String field
    ) {

        if (min != null && min.signum() < 0) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    field + " minimum cannot be negative"
            );
        }

        if (max != null && max.signum() < 0) {
            throw new ResponseStatusException(
                    BAD_REQUEST,
                    field + " maximum cannot be negative"
            );
        }

        if (min != null && max != null
                && min.compareTo(max) > 0) {

            throw new ResponseStatusException(
                    BAD_REQUEST,
                    field + " minimum exceeds maximum"
            );
        }
    }

    // XEM CHI TIET PHONG CONG KHAI
    @Transactional(readOnly = true)
    public RoomResponse getRoomById(Long id) {

        Room room = roomRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                NOT_FOUND,
                                "Room not found"
                        )
                );

        // Chi cho xem phong hop le
        if (
                room.getModerationStatus()
                        != ModerationStatus.APPROVED
                        ||
                        room.getOccupancyStatus()
                                != OccupancyStatus.AVAILABLE
                        ||
                        room.getVisibilityStatus()
                                != VisibilityStatus.VISIBLE
                        ||
                        room.getDeletedAt() != null
        ) {
            throw new ResponseStatusException(
                    NOT_FOUND,
                    "Room not found"
            );
        }

        return toResponse(room);
    }
}
