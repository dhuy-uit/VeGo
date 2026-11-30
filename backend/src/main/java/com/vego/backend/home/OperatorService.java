package com.vego.backend.home;

import com.vego.backend.common.ApiException;
import com.vego.backend.home.dto.OperatorDtos.OperatorDetail;
import com.vego.backend.home.dto.OperatorDtos.OperatorReviews;
import com.vego.backend.home.dto.OperatorDtos.OperatorSummary;
import com.vego.backend.home.dto.OperatorDtos.ReviewItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Đánh giá nhà xe: danh sách nhà xe + điểm, các đánh giá của khách đã đi.
 * Điểm và số đánh giá lưu sẵn ở operators.rating / review_count và được tính lại mỗi khi có đánh giá mới, nên
 * danh sách chuyến, vé điện tử và màn Đánh giá nhà xe luôn hiện cùng một con số.
 */
@Service
public class OperatorService {

    /** Tính lại điểm / số đánh giá của mọi nhà xe (nhà xe chưa có đánh giá giữ nguyên điểm cũ). */
    public static final String REFRESH_ALL_SQL = """
            UPDATE operators o
            SET review_count = (SELECT count(*) FROM reviews r WHERE r.operator_id = o.id),
                rating       = COALESCE((SELECT round(avg(r.rating)::numeric, 1) FROM reviews r
                                         WHERE r.operator_id = o.id), o.rating)
            """;

    static final int MAX_PAGE_SIZE = 50;
    static final int DEFAULT_PAGE_SIZE = 20;

    private final NamedParameterJdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager entityManager;

    public OperatorService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<OperatorSummary> list() {
        return jdbc.query("""
                SELECT id, code, name, hotline, rating, review_count FROM operators
                ORDER BY rating DESC, review_count DESC, name
                """, (rs, i) -> new OperatorSummary(rs.getInt("id"), rs.getString("code"), rs.getString("name"),
                rs.getString("hotline"), rs.getBigDecimal("rating").doubleValue(), rs.getInt("review_count")));
    }

    @Transactional(readOnly = true)
    public OperatorReviews reviews(int operatorId, int stars, int page, int size) {
        OperatorDetail operator = detail(operatorId);
        int s = stars >= 1 && stars <= 5 ? stars : 0;
        int p = Math.max(0, page);
        int n = size < 1 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", operatorId).addValue("stars", s).addValue("limit", n).addValue("offset", (long) p * n);
        Long total = jdbc.queryForObject("""
                SELECT count(*) FROM reviews r WHERE r.operator_id = :id AND (:stars = 0 OR r.rating = :stars)
                """, params, Long.class);
        List<ReviewItem> items = jdbc.query("""
                SELECT r.id, r.author_name, u.full_name, r.rating, r.tags, r.comment, r.created_at,
                       COALESCE(r.travel_date, b.travel_date) AS travel_date,
                       ro.origin_city, ro.destination_city
                FROM reviews r
                LEFT JOIN users u ON u.id = r.user_id
                LEFT JOIN bookings b ON b.id = r.booking_id
                JOIN trips t ON t.id = r.trip_id
                JOIN routes ro ON ro.id = t.route_id
                WHERE r.operator_id = :id AND (:stars = 0 OR r.rating = :stars)
                ORDER BY r.created_at DESC, r.id DESC
                LIMIT :limit OFFSET :offset
                """, params, (rs, i) -> {
            Date travel = rs.getDate("travel_date");
            String prefilled = rs.getString("author_name");
            String author = prefilled != null && !prefilled.isBlank() ? prefilled : maskName(rs.getString("full_name"));
            return new ReviewItem(rs.getLong("id"), author, rs.getInt("rating"), splitTags(rs.getString("tags")),
                    blankToNull(rs.getString("comment")), rs.getString("origin_city") + " → " + rs.getString("destination_city"),
                    travel == null ? null : travel.toLocalDate(), rs.getTimestamp("created_at").toInstant());
        });
        long count = total == null ? 0 : total;
        return new OperatorReviews(operator, s, p, n, count, (long) (p + 1) * n < count, items);
    }

    /** Tính lại điểm và số đánh giá của một nhà xe sau khi khách chấm hoặc sửa đánh giá. */
    @Transactional
    public void refreshRating(int operatorId) {
        jdbc.update(REFRESH_ALL_SQL + " WHERE o.id = :id", new MapSqlParameterSource("id", operatorId));
        // Bản Operator đang nằm trong phiên làm việc hiện tại phải đọc lại, kẻo phản hồi vẫn mang điểm cũ
        Operator cached = entityManager.find(Operator.class, operatorId);
        if (cached != null) entityManager.refresh(cached);
    }

    private OperatorDetail detail(int operatorId) {
        List<OperatorSummary> found = jdbc.query("""
                SELECT id, code, name, hotline, rating, review_count FROM operators WHERE id = :id
                """, new MapSqlParameterSource("id", operatorId), (rs, i) -> new OperatorSummary(rs.getInt("id"),
                rs.getString("code"), rs.getString("name"), rs.getString("hotline"),
                rs.getBigDecimal("rating").doubleValue(), rs.getInt("review_count")));
        if (found.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "OPERATOR_NOT_FOUND", "Không tìm thấy nhà xe");
        }
        OperatorSummary o = found.get(0);
        int[] distribution = new int[5];
        jdbc.query("SELECT rating, count(*) AS c FROM reviews WHERE operator_id = :id GROUP BY rating",
                new MapSqlParameterSource("id", operatorId), rs -> {
                    int stars = rs.getInt("rating");
                    if (stars >= 1 && stars <= 5) distribution[5 - stars] = rs.getInt("c");
                });
        return new OperatorDetail(o.id(), o.code(), o.name(), o.hotline(), o.rating(), o.reviewCount(), distribution);
    }

    /** "Nguyễn Văn Demo" -> "Nguyễn V.D." (không hiện tên đầy đủ của khách). */
    static String maskName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "Khách VéGo";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) return parts[0];
        StringBuilder sb = new StringBuilder(parts[0]).append(' ');
        for (int i = 1; i < parts.length; i++) {
            sb.append(parts[i].substring(0, parts[i].offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT)).append('.');
        }
        return sb.toString();
    }

    private static List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) return List.of();
        List<String> out = new ArrayList<>();
        Arrays.stream(tags.split(",")).map(String::trim).filter(t -> !t.isEmpty()).forEach(out::add);
        return out;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
