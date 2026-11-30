package com.vego.backend.home.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Dữ liệu màn "Đánh giá nhà xe". */
public final class OperatorDtos {

    private OperatorDtos() { }

    /** Một nhà xe trong danh sách. rating = điểm trung bình (1 chữ số thập phân), cùng con số ở danh sách chuyến. */
    public record OperatorSummary(int id, String code, String name, String hotline, double rating, int reviewCount) { }

    /** Nhà xe kèm phân bố số sao. distribution[0] = số đánh giá 5 sao ... distribution[4] = số đánh giá 1 sao. */
    public record OperatorDetail(int id, String code, String name, String hotline, double rating, int reviewCount,
                                 int[] distribution) { }

    /** Một đánh giá của khách đã đi chuyến. author đã rút gọn tên (vd "Nguyễn V.D."). */
    public record ReviewItem(long id, String author, int rating, List<String> tags, String comment, String route,
                             LocalDate travelDate, Instant createdAt) { }

    /** Một trang đánh giá, mới nhất trước. stars = 0: tất cả; 1..5: chỉ lọc theo số sao đó. */
    public record OperatorReviews(OperatorDetail operator, int stars, int page, int size, long total, boolean hasMore,
                                  List<ReviewItem> items) { }
}
