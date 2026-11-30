package com.vego.backend.home;

import com.vego.backend.home.dto.OperatorDtos.OperatorReviews;
import com.vego.backend.home.dto.OperatorDtos.OperatorSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/operators")
@Tag(name = "Nhà xe & đánh giá")
public class OperatorController {

    private final OperatorService operators;

    public OperatorController(OperatorService operators) {
        this.operators = operators;
    }

    @Operation(summary = "Danh sách nhà xe kèm điểm đánh giá (công khai)")
    @GetMapping
    public List<OperatorSummary> list() {
        return operators.list();
    }

    @Operation(summary = "Đánh giá của khách đã đi chuyến của một nhà xe, mới nhất trước (công khai). "
            + "stars = 0 (tất cả) hoặc 1..5 để lọc theo số sao; page bắt đầu từ 0, size tối đa 50")
    @GetMapping("/{id}/reviews")
    public OperatorReviews reviews(@PathVariable int id,
                                   @RequestParam(defaultValue = "0") int stars,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "20") int size) {
        return operators.reviews(id, stars, page, size);
    }
}
