
package com.hoakhanh.rental.model.repository.listing;

import com.hoakhanh.rental.model.entity.room.ModerationStatus;
import com.hoakhanh.rental.model.entity.room.OccupancyStatus;
import com.hoakhanh.rental.model.entity.room.VisibilityStatus;
import com.hoakhanh.rental.model.entity.room.Room;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;

public class RoomSpecification {

    private RoomSpecification() {
    }

    // Bang bo dau tieng Viet dung cho ham translate cua PostgreSQL,
    // de tim kiem khong phan biet dau: go co dau hay khong dau deu khop.
    private static final String ACCENTED =
            "àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđ";
    private static final String UNACCENTED =
            "aaaaaaaaaaaaaaaaaeeeeeeeeeeeiiiiiooooooooooooooooouuuuuuuuuuuyyyyyd";

    private static String stripAccents(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        return normalized.toLowerCase(Locale.ROOT).trim();
    }

    private static String likePattern(String value) {
        String escaped = stripAccents(value)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private static jakarta.persistence.criteria.Expression<String> unaccentedLower(
            jakarta.persistence.criteria.CriteriaBuilder cb,
            jakarta.persistence.criteria.Path<String> field) {
        return cb.function("translate", String.class,
                cb.lower(field), cb.literal(ACCENTED), cb.literal(UNACCENTED));
    }

    public static Specification<Room> search(
            String keyword,
            String area,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            BigDecimal minArea,
            BigDecimal maxArea
    ) {
        return (root, query, cb) -> {

            var conditions = cb.conjunction();

            // Chi hien thi phong cong khai
            conditions = cb.and(conditions,
                    cb.equal(root.get("moderationStatus"),
                            ModerationStatus.APPROVED));

            conditions = cb.and(conditions,
                    cb.equal(root.get("occupancyStatus"),
                            OccupancyStatus.AVAILABLE));

            conditions = cb.and(conditions,
                    cb.equal(root.get("visibilityStatus"),
                            VisibilityStatus.VISIBLE));

            conditions = cb.and(conditions,
                    cb.isNull(root.get("deletedAt")));

            // Tim theo tu khoa
            if (keyword != null && !keyword.isBlank()) {
                String pattern = likePattern(keyword);

                var keywordCondition = cb.or(
                        cb.like(unaccentedLower(cb, root.get("title")), pattern, '\\'),
                        cb.like(unaccentedLower(cb, root.get("description")), pattern, '\\'),
                        cb.like(unaccentedLower(cb, root.get("address")), pattern, '\\'),
                        cb.like(unaccentedLower(cb, root.get("areaName")), pattern, '\\')
                );

                conditions = cb.and(
                        conditions, keywordCondition);
            }

            // Loc theo khu vuc
            if (area != null && !area.isBlank()) {
                String pattern = likePattern(area);

                conditions = cb.and(conditions,
                        cb.like(unaccentedLower(cb, root.get("areaName")),
                                pattern, '\\'));
            }

            // Loc gia
            if (minPrice != null) {
                conditions = cb.and(conditions,
                        cb.greaterThanOrEqualTo(
                                root.get("price"), minPrice));
            }

            if (maxPrice != null) {
                conditions = cb.and(conditions,
                        cb.lessThanOrEqualTo(
                                root.get("price"), maxPrice));
            }

            // Loc dien tich
            if (minArea != null) {
                conditions = cb.and(conditions,
                        cb.greaterThanOrEqualTo(
                                root.get("areaSqm"), minArea));
            }

            if (maxArea != null) {
                conditions = cb.and(conditions,
                        cb.lessThanOrEqualTo(
                                root.get("areaSqm"), maxArea));
            }

            return conditions;
        };
    }
}
