package com.vego.backend.home;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Nhà xe. */
@Entity
@Table(name = "operators")
public class Operator {

    @Id
    private Integer id;
    private String code;
    private String name;
    private String hotline;

    /** Điểm trung bình (1 chữ số thập phân) và số đánh giá, tính từ bảng reviews (OperatorService.refreshRating). */
    private BigDecimal rating;
    @Column(name = "review_count")
    private int reviewCount;

    public Integer getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getHotline() { return hotline; }
    public BigDecimal getRating() { return rating; }
    public int getReviewCount() { return reviewCount; }
}
